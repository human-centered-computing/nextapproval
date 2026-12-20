package org.hcc.nextapproval.device;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.Arrays;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SealPageTest {
    @Test void addsSealPageWithoutChangingSourceBytes() throws Exception {
        byte[] source;
        try(var input=new PDDocument(); var bytes=new ByteArrayOutputStream()){
            input.addPage(new PDPage());
            input.save(bytes);
            source=bytes.toByteArray();
        }
        var sealed=SealPage.append(source);
        assertArrayEquals(source,Arrays.copyOf(sealed,source.length));
        try(var out=Loader.loadPDF(sealed)){
            assertEquals(2,out.getNumberOfPages());
            assertTrue(new org.apache.pdfbox.text.PDFTextStripper().getText(out).contains("Elektronik imza"));
            var preview=new org.apache.pdfbox.rendering.PDFRenderer(out).renderImageWithDPI(1,72);
            assertTrue(preview.getWidth()>400);
            String path=System.getProperty("nextapprove.sealPreview");
            if(path!=null)javax.imageio.ImageIO.write(preview,"PNG",Path.of(path).toFile());
        }
    }
    @Test void acceptsTurkishLabelAndTransparentPng() throws Exception {
        byte[] source;
        try(var input=new PDDocument(); var bytes=new ByteArrayOutputStream()){
            input.addPage(new PDPage());
            input.save(bytes);
            source=bytes.toByteArray();
        }
        var image=new java.awt.image.BufferedImage(32,32,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        image.setRGB(16,16,0xff13524e);
        var png=new ByteArrayOutputStream();
        assertTrue(javax.imageio.ImageIO.write(image,"png",png));
        var staged=SealPage.append(source,"Süreç Onayı",png.toByteArray());
        try(var pdf=Loader.loadPDF(staged)){
            assertTrue(new org.apache.pdfbox.text.PDFTextStripper().getText(pdf).contains("Süreç Onayı"));
            var res=pdf.getPage(1).getResources();
            boolean hasTransparency=false;
            for(var key:res.getXObjectNames()){
                if(res.getXObject(key) instanceof org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject x){
                    hasTransparency=x.getSoftMask()!=null;
                }
            }
            assertTrue(hasTransparency);
        }
        assertThrows(java.io.IOException.class,()->SealPage.append(source,"Onay",new byte[50]));
    }
}
