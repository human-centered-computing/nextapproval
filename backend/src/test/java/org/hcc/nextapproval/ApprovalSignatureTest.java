package org.hcc.nextapproval;
import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.math.BigInteger;
import java.security.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.jcajce.*;
import org.bouncycastle.cms.*;
import org.bouncycastle.cms.jcajce.*;
import org.bouncycastle.operator.jcajce.*;
import org.junit.jupiter.api.Test;

class ApprovalSignatureTest {
    @Test void verifiesExactServerFrameAndRejectsOtherRequestAndChangedBytes() throws Exception {
        byte[] original;
        try(var d=new PDDocument();var out=new ByteArrayOutputStream()){
            d.addPage(new PDPage());d.save(out);original=out.toByteArray();
        }
        var sealed=SealPage.append(original);
        var frame=ApprovalSignature.frame(sealed,UUID.randomUUID());
        var other=ApprovalSignature.frame(sealed,UUID.randomUUID());
        var keygen=KeyPairGenerator.getInstance("RSA");keygen.initialize(2048);var key=keygen.generateKeyPair();
        var name=new X500Name("CN=Synthetic Signing Test");
        var start=new Date(System.currentTimeMillis()-60000);var end=new Date(System.currentTimeMillis()+60000);
        var builder=new JcaX509v3CertificateBuilder(name,BigInteger.ONE,start,end,name,key.getPublic());
        var cert=new JcaX509CertificateConverter().getCertificate(builder.build(new JcaContentSignerBuilder("SHA256withRSA").build(key.getPrivate())));
        var result=frame.clone();
        try(var pdf=Loader.loadPDF(frame)){
            var sig=pdf.getSignatureDictionaries().getFirst();
            var r=sig.getByteRange();
            var gen=new CMSSignedDataGenerator();
            gen.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(new JcaDigestCalculatorProviderBuilder().build())
                .build(new JcaContentSignerBuilder("SHA256withRSA").build(key.getPrivate()),cert));
            gen.addCertificates(new JcaCertStore(List.of(cert)));
            byte[] hex=HexFormat.of().formatHex(gen.generate(new CMSProcessableByteArray(sig.getSignedContent(frame)),false).getEncoded()).getBytes();
            System.arraycopy(hex,0,result,r[1]+1,hex.length);
        }
        assertEquals(cert,ApprovalSignature.verify(frame,result).signer());
        assertThrows(GeneralSecurityException.class,()->ApprovalSignature.verify(other,result));
        var changed=result.clone();changed[4]='!';
        assertThrows(GeneralSecurityException.class,()->ApprovalSignature.verify(frame,changed));
        assertThrows(Exception.class,()->ApprovalSignature.verify(frame,frame));
        assertThrows(GeneralSecurityException.class,()->ApprovalSignature.verify(frame,Arrays.copyOf(result,result.length+1)));
    }
}
