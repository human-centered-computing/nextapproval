package org.hcc.nextapproval;

import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.security.GeneralSecurityException;
import java.security.cert.*;
import java.util.*;

final class SignerPolicy {
    private SignerPolicy(){}
    private static Path configured(String name){
        var path=System.getenv(name);
        return path==null||path.isBlank()?null:Path.of(path);
    }
    static String binding(String actor)throws Exception{
        var path=configured("NEXTAPPROVAL_SIGNER_BINDINGS_FILE");
        if(path==null || !Files.isRegularFile(path))return null;
        var bindings=new Properties();
        try(var in=Files.newInputStream(path)){bindings.load(in);}
        var value=bindings.getProperty(actor);
        return value!=null && value.matches("[a-f0-9]{64}") ? value : null;
    }
    static X509Certificate bindingCertificate(String actor)throws Exception{
        var dir=configured("NEXTAPPROVAL_SIGNER_CERT_DIR");
        var digest=binding(actor);
        if(dir==null||digest==null)return null;
        var path=dir.resolve(digest+".pem");
        if(!Files.isRegularFile(path) || Files.size(path)>20000)return null;
        try(var in=Files.newInputStream(path)){
            var cert=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(in);
            cert.checkValidity();
            return digest.equals(Approvals.digest(cert.getEncoded()))?cert:null;
        }
    }
    static boolean configured(){
        var roots=configured("NEXTAPPROVAL_SIGNER_TRUST_FILE");
        var responder=System.getenv("NEXTAPPROVAL_SIGNER_OCSP_URL");
        if(roots==null || !Files.isRegularFile(roots) || responder==null)return false;
        try{
            var uri=URI.create(responder);
            return uri.getHost()!=null && uri.getUserInfo()==null && (uri.getScheme().equals("https")||uri.getScheme().equals("http"));
        }catch(IllegalArgumentException e){return false;}
    }
    static void verify(String actor,ApprovalSignature.Verified signed)throws Exception{
        if(!configured())throw new GeneralSecurityException("Signer trust verification is not configured");
        var leaf=signed.signer();
        var expected=binding(actor);
        if(expected==null || !expected.equals(Approvals.digest(leaf.getEncoded())))
            throw new GeneralSecurityException("Signing certificate is not registered to this NextID subject");
        leaf.checkValidity();
        var usage=leaf.getKeyUsage();
        if(leaf.getBasicConstraints()!=-1 || usage==null || usage.length<2 || !usage[1])
            throw new GeneralSecurityException("Expected a non-CA document signing certificate");
        var roots=new HashSet<TrustAnchor>();
        try(var in=Files.newInputStream(configured("NEXTAPPROVAL_SIGNER_TRUST_FILE"))){
            for(var root:CertificateFactory.getInstance("X.509").generateCertificates(in)){
                if(root instanceof X509Certificate cert && cert.getBasicConstraints()>=0) roots.add(new TrustAnchor(cert,null));
            }
        }
        var signer=new X509CertSelector();signer.setCertificate(leaf);
        var build=new PKIXBuilderParameters(roots,signer);
        build.setRevocationEnabled(false);build.setMaxPathLength(4);
        build.addCertStore(CertStore.getInstance("Collection",new CollectionCertStoreParameters(signed.certificates())));
        var path=(PKIXCertPathBuilderResult)CertPathBuilder.getInstance("PKIX").build(build);
        var validator=CertPathValidator.getInstance("PKIX");
        var checker=(PKIXRevocationChecker)validator.getRevocationChecker();
        checker.setOcspResponder(URI.create(System.getenv("NEXTAPPROVAL_SIGNER_OCSP_URL")));
        checker.setOptions(Set.of(PKIXRevocationChecker.Option.NO_FALLBACK));
        var params=new PKIXParameters(Set.of(path.getTrustAnchor()));
        params.setRevocationEnabled(false);
        params.addCertPathChecker(checker);
        validator.validate(path.getCertPath(),params);
    }
}
