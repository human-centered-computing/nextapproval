package org.hcc.nextapproval.device;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.*;
import java.util.Date;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.text.PDFTextStripper;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.jcajce.*;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.junit.jupiter.api.Test;

class SignerNameTest {
    @Test void extractsOnlyCertificateNameAndLocalizesLabel() throws Exception {
        var keys=KeyPairGenerator.getInstance("RSA");keys.initialize(2048);var kp=keys.generateKeyPair();
        var subject=new X500Name("CN=İmge Örnek,SERIALNUMBER=12345678901");
        var cert=new JcaX509CertificateConverter().getCertificate(new JcaX509v3CertificateBuilder(subject,BigInteger.ONE,
            new Date(1000),new Date(10000),subject,kp.getPublic())
            .build(new JcaContentSignerBuilder("SHA256withRSA").build(kp.getPrivate())));
        assertEquals("İmge Örnek",SignerName.from(cert));
        try(var pdf=new PDDocument();var bytes=new ByteArrayOutputStream()){
            pdf.addPage(new PDPage());pdf.save(bytes);
            var result=SealPage.append(bytes.toByteArray(),null,null,SignerName.from(cert),"de");
            try(var named=Loader.loadPDF(result)){
                var text=new PDFTextStripper().getText(named);
                assertTrue(text.contains("Elektronische Signatur"));
                assertTrue(text.contains("Unterschrieben von:"));
                assertTrue(text.contains("İmge Örnek"));
                assertFalse(text.contains("12345678901"));
            }
            if(System.getProperty("os.name").equals("Mac OS X")){
                for(String lang:new String[]{"ar","ja","zh-CN","ru"}){
                    var localized=SealPage.append(bytes.toByteArray(),null,null,SignerName.from(cert),lang);
                    try(var named=Loader.loadPDF(localized)){assertEquals(2,named.getNumberOfPages());}
                }
            }
        }
    }
}
