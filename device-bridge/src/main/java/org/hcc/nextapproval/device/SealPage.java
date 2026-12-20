package org.hcc.nextapproval.device;

import java.io.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

final class SealPage {
    private SealPage(){}
    static byte[] append(byte[] source) throws IOException {return append(source,"Elektronik imza",null);}
    static byte[] append(byte[] source,String label,byte[] customPng) throws IOException {return append(source,label,customPng,null);}
    static byte[] append(byte[] source,String label,byte[] customPng,String signerName) throws IOException {
        return append(source,label,customPng,signerName,"tr");
    }
    static byte[] append(byte[] source,String label,byte[] customPng,String signerName,String language) throws IOException {
        var copy=SealLanguage.of(language);
        if(label!=null && !label.isBlank() && (label.isBlank() || label.length()>48 ||
                !label.matches("[\\p{L}\\p{N} .,&()_\\-]+")))
            throw new IOException("Invalid signature label");
        if(customPng!=null) validatePng(customPng);
        try(var pdf=Loader.loadPDF(source);
            var image=SealPage.class.getResourceAsStream("/nextapprove-seal.png");
            var result=new ByteArrayOutputStream()){
            if(image==null)throw new IOException("NextApprove seal missing");
            var page=new PDPage(PDRectangle.A4);
            pdf.addPage(page);
            var logo=PDImageXObject.createFromByteArray(pdf,customPng==null?image.readAllBytes():customPng,"NextApprove");
            try(var fontData=PDDocument.class.getResourceAsStream("/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf");
                var cs=new PDPageContentStream(pdf,page)){
                var font=PDType0Font.load(pdf,fontData);
                float center=PDRectangle.A4.getWidth()/2;
                float scale=150f/Math.max(logo.getWidth(),logo.getHeight());
                float w=logo.getWidth()*scale,h=logo.getHeight()*scale;
                cs.drawImage(logo,center-w/2,568-h/2,w,h);
                line(pdf,cs,font,center,471,22,label==null||label.isBlank()?copy.title():label);
                if(signerName!=null)line(pdf,cs,font,center,440,13,copy.signer()+":  "+signerName);
                line(pdf,cs,font,center,signerName==null?444:411,10,copy.pilot());
            }
            pdf.saveIncremental(result);
            byte[] bytes=result.toByteArray();
            if(!java.util.Arrays.equals(source,0,source.length,bytes,0,Math.min(source.length,bytes.length)))
                throw new IOException("Source bytes changed");
            try(var staged=Loader.loadPDF(bytes)){
                if(staged.getNumberOfPages()!=pdf.getNumberOfPages()
                        || !staged.getPage(staged.getNumberOfPages()-1).hasContents())
                    throw new IOException("Seal page not saved");
            }
            return bytes;
        }
    }
    private static void validatePng(byte[] raw) throws IOException {
        if(raw.length<33 || raw.length>524288)throw new IOException("Invalid seal image size");
        byte[] prefix={(byte)137,80,78,71,13,10,26,10,0,0,0,13,73,72,68,82};
        if(!java.util.Arrays.equals(raw,0,16,prefix,0,16))throw new IOException("Expected PNG seal");
        var size=java.nio.ByteBuffer.wrap(raw,16,8);
        int w=size.getInt(),h=size.getInt();
        if(w<1||h<1||w>1600||h>1600)throw new IOException("Seal dimensions too large");
    }
    private static void line(PDDocument pdf,PDPageContentStream cs,PDFont font,float center,float baseline,float size,String text) throws IOException {
        boolean shape=java.text.Bidi.requiresBidi(text.toCharArray(),0,text.length());
        if(!shape){
            try{
                size=Math.min(size,490000f/font.getStringWidth(text));
                cs.beginText();cs.setFont(font,size);
                cs.newLineAtOffset(center-font.getStringWidth(text)*size/2000f,baseline);
                cs.showText(text);cs.endText();return;
            }catch(IllegalArgumentException ignored){ /* fallback for glyphs outside embedded Latin font */ }
        }
        var awt=new java.awt.Font("SansSerif",java.awt.Font.PLAIN,Math.round(size*4f));
        if(awt.canDisplayUpTo(text)>=0)throw new IOException("Missing PDF font for selected language");
        var ctx=new java.awt.font.FontRenderContext(null,true,true);
        var layout=new java.awt.font.TextLayout(text,awt,ctx);
        var b=layout.getBounds();
        int iw=Math.max(1,(int)Math.ceil(b.getWidth())+10),ih=Math.max(1,(int)Math.ceil(b.getHeight())+10);
        var img=new java.awt.image.BufferedImage(iw,ih,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var g=img.createGraphics();
        try{
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(java.awt.Color.BLACK);layout.draw(g,(float)(5-b.getX()),(float)(5-b.getY()));
        }finally{g.dispose();}
        float ratio=Math.min(.25f,490f/iw);
        var rendered=org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory.createFromImage(pdf,img);
        cs.drawImage(rendered,center-iw*ratio/2,baseline+((float)-b.getMaxY()-5)*ratio,iw*ratio,ih*ratio);
    }
}
