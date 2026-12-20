package org.hcc.nextapproval.device;
import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.nio.file.*;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.*;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.jcajce.*;
import org.bouncycastle.cms.*;
import org.bouncycastle.cms.jcajce.*;
import org.bouncycastle.operator.jcajce.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalCardSignerTest {
    @TempDir Path dir;
    record Synthetic(KeyPair pair,X509Certificate cert) {}
    Synthetic testIdentity() throws Exception{
        var keygen=KeyPairGenerator.getInstance("RSA"); keygen.initialize(2048); var pair=keygen.generateKeyPair();
        var name=new X500Name("CN=NextApprove Synthetic Test");
        var b=new JcaX509v3CertificateBuilder(name,new BigInteger(120,new SecureRandom()).add(BigInteger.ONE),
          Date.from(Instant.now().minusSeconds(60)),Date.from(Instant.now().plusSeconds(3600)),name,pair.getPublic());
        return new Synthetic(pair,new JcaX509CertificateConverter().getCertificate(
          b.build(new JcaContentSignerBuilder("SHA256withRSA").build(pair.getPrivate()))));
    }
    @Test void checkSamePdfAndIdentityAndRejectChangedPdfOrIdentity() throws Exception {
        var unsigned=dir.resolve("original.pdf"); var signed=dir.resolve("signed.pdf");
        try(var doc=new PDDocument()){doc.addPage(new PDPage());doc.save(unsigned.toFile());}
        var bytes=SealPage.append(Files.readAllBytes(unsigned));var synthetic=testIdentity();
        try(var pdf=Loader.loadPDF(bytes);var output=Files.newOutputStream(signed);var opts=new SignatureOptions()){
            var field=new PDSignature();
            field.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            field.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
            opts.setPreferredSignatureSize(16384);
            pdf.addSignature(field,content->{
                try{
                    var gen=new CMSSignedDataGenerator();
                    gen.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(new JcaDigestCalculatorProviderBuilder().build())
                      .build(new JcaContentSignerBuilder("SHA256withRSA").build(synthetic.pair.getPrivate()),synthetic.cert));
                    gen.addCertificates(new JcaCertStore(List.of(synthetic.cert)));
                    return gen.generate(new CMSProcessableByteArray(content.readAllBytes()),false).getEncoded();
                }catch(Exception e){throw new IOException(e);}
            },opts);
            pdf.saveIncremental(output);
        }
        assertDoesNotThrow(()->LocalCardSigner.check(signed,bytes,synthetic.cert));
        var wrong=testIdentity();
        assertThrows(Exception.class,()->LocalCardSigner.check(signed,bytes,wrong.cert));
        Files.writeString(signed,"\nignored extra bytes",StandardOpenOption.APPEND);
        assertThrows(GeneralSecurityException.class,()->LocalCardSigner.check(signed,bytes,synthetic.cert));
    }
}
