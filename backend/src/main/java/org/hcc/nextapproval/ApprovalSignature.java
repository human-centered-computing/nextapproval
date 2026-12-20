package org.hcc.nextapproval;

import java.io.*;
import java.security.GeneralSecurityException;
import java.security.cert.X509Certificate;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.*;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cms.*;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;

final class ApprovalSignature {
    private ApprovalSignature(){}
    static final int MAX=9_000_000;
    record Verified(X509Certificate signer,List<X509Certificate> certificates) {}

    static byte[] frame(byte[] sealed, UUID challenge) throws Exception {
        try(var pdf=Loader.loadPDF(sealed); var out=new ByteArrayOutputStream(); var options=new SignatureOptions()){
            if(pdf.isEncrypted() || !pdf.getSignatureDictionaries().isEmpty())throw new IOException("Expected unsigned PDF");
            var signature=new PDSignature();
            signature.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            signature.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
            signature.setReason("NextApprove: "+challenge);
            signature.setSignDate(GregorianCalendar.from(java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC)));
            options.setPreferredSignatureSize(32768);
            pdf.addSignature(signature,options);
            pdf.saveIncrementalForExternalSigning(out).setSignature(new byte[0]);
            byte[] frame=out.toByteArray();
            if(frame.length>MAX)throw new IOException("Signing frame is too large");
            return frame;
        }
    }

    @SuppressWarnings("unchecked")
    static Verified verify(byte[] frame,byte[] result) throws Exception {
        if(frame.length!=result.length || frame.length>MAX)throw new GeneralSecurityException("Size mismatch");
        try(var pdf=Loader.loadPDF(frame)){
            var all=pdf.getSignatureDictionaries();
            if(all.size()!=1)throw new GeneralSecurityException("Expected single signature");
            var signature=all.getFirst();
            int[] r=signature.getByteRange();
            if(r.length!=4 || r[0]!=0 || r[1]<=0 || r[2]<=r[1]+2 || (long)r[2]+r[3]!=frame.length
                || frame[r[1]]!='<' || frame[r[2]-1]!='>')throw new GeneralSecurityException("Unexpected framing");
            if(!Arrays.equals(frame,0,r[1]+1,result,0,r[1]+1) ||
               !Arrays.equals(frame,r[2]-1,frame.length,result,r[2]-1,result.length))
                throw new GeneralSecurityException("PDF changed outside the signature area");
            for(int i=r[1]+1;i<r[2]-1;i++){
                int c=result[i]&0xff;
                if(!((c>='0'&&c<='9')||(c>='A'&&c<='F')||(c>='a'&&c<='f')))
                    throw new GeneralSecurityException("Unexpected signature encoding");
            }
            var cms=new CMSSignedData(new CMSProcessableByteArray(signature.getSignedContent(frame)),signature.getContents(result));
            var signers=cms.getSignerInfos().getSigners();
            if(signers.size()!=1 || cms.getCertificates().getMatches(null).size()>8)
                throw new GeneralSecurityException("Unexpected signer count");
            var signer=signers.iterator().next();
            if(!Set.of("2.16.840.1.101.3.4.2.1","2.16.840.1.101.3.4.2.2","2.16.840.1.101.3.4.2.3").contains(signer.getDigestAlgOID()))
                throw new GeneralSecurityException("Unsupported digest");
            var identities=cms.getCertificates().getMatches(signer.getSID());
            if(identities.size()!=1)throw new GeneralSecurityException("Missing or ambiguous signer certificate");
            var converter=new JcaX509CertificateConverter();
            var leaf=converter.getCertificate((org.bouncycastle.cert.X509CertificateHolder)identities.iterator().next());
            if(!signer.verify(new JcaSimpleSignerInfoVerifierBuilder().build(leaf)))
                throw new GeneralSecurityException("Signature did not verify");
            var certs=new ArrayList<X509Certificate>();
            for(var certificate:cms.getCertificates().getMatches(null)) certs.add(converter.getCertificate(certificate));
            return new Verified(leaf,List.copyOf(certs));
        }
    }
}
