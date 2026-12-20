package org.hcc.nextapproval.device;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.time.ZoneOffset;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.*;
import org.bouncycastle.cms.jcajce.*;
import org.bouncycastle.operator.jcajce.*;

public final class LocalCardSigner {
    public static void main(String... args) throws Exception {
        if((args.length!=4 && !(args.length==5 || args.length==6 && !args[5].isBlank())) || !Set.of("sign","sign-window","sign-frame").contains(args[0]) || (!args[0].equals("sign-window") && args.length!=4))
            throw new IllegalArgumentException("Usage: sign <trusted PKCS#11 config> <reviewed input PDF> <new output PDF>");
        var config=Path.of(args[1]).toRealPath();
        var input=Path.of(args[2]).toRealPath();
        var output=Path.of(args[3]).toAbsolutePath().normalize();
        var language=System.getProperty("nextapprove.language","tr");
        var dialogText=SignerDialogLanguage.of(language);
        boolean frame=args[0].equals("sign-frame");
        if(Files.exists(output) || Files.size(input)>(frame?9_000_000:5_000_000) || !Files.isRegularFile(input))
            throw new IllegalArgumentException("Original must be a local sample PDF <=5 MB; output must not exist.");
        var terminal=System.console();
        boolean window=args[0].equals("sign-window") || frame;
        if(terminal==null && !window) throw new IllegalStateException("Kart sahibi kendi Terminal penceresinde çalıştırmalı.");
        final byte[] original=Files.readAllBytes(input);
        try(PDDocument inspect=Loader.loadPDF(original)){
            if(inspect.isEncrypted())throw new IllegalArgumentException("Expected unencrypted PDF");
            if(frame) frameRange(inspect,original);
            else if(!inspect.getSignatureDictionaries().isEmpty())throw new IllegalArgumentException("Expected unsigned PDF");
        }
        byte[] signingBytes=original;
        var provider=(AuthProvider) Objects.requireNonNull(Security.getProvider("SunPKCS11"),
            "Java runtime does not include SunPKCS11").configure(config.toString());
        var store=KeyStore.getInstance("PKCS11",provider);
        char[] pin;
        if(window){
            if(!java.awt.Desktop.isDesktopSupported())throw new IllegalStateException("macOS PDF önizlemesi açılamadı.");
            var review=input.resolveSibling(frame?"NextApprove-Imzalanacak-Muhurlu.pdf":"NextApprove-Belge-Onizleme.pdf");
            Files.write(review,signingBytes,StandardOpenOption.CREATE_NEW);
            java.awt.Desktop.getDesktop().open(review.toFile());
            var password=new javax.swing.JPasswordField(18);
            var panel=new javax.swing.JPanel(new java.awt.GridLayout(0,1));
            panel.add(new javax.swing.JLabel(frame?dialogText.review():dialogText.unlock()));
            panel.add(new javax.swing.JLabel(dialogText.pin()));
            panel.add(password);
            String action=frame?dialogText.signButton():dialogText.continueButton();
            var pane=new javax.swing.JOptionPane(panel,javax.swing.JOptionPane.QUESTION_MESSAGE,
                javax.swing.JOptionPane.OK_CANCEL_OPTION,null,new Object[]{action,dialogText.cancelButton()},dialogText.cancelButton());
            var dialog=pane.createDialog("NextApprove · "+dialogText.signButton());
            dialog.setAlwaysOnTop(true);
            dialog.setVisible(true);
            pin=password.getPassword();
            password.setText("");
            dialog.dispose();
            if(!action.equals(pane.getValue())){Arrays.fill(pin,'\0');return;}
        }else{
            terminal.printf("Yalnız ekranda incelemiş olduğunuz örnek PDF: %s%n",input.getFileName());
            if(!"EVET".equals(terminal.readLine("Kart sahibi sizseniz ve bu örneği imzalamak istiyorsanız EVET yazın: ")))return;
            pin=terminal.readPassword("Kart sahibi: kart PIN’i (ekranda görünmez): ");
        }
        if(pin==null || pin.length==0) return;
        var parent=output.getParent();
        Path temp=null;
        try {
            try{store.load(null,pin);}finally{Arrays.fill(pin,'\0');}
            var keys=Collections.list(store.aliases()).stream().filter(a->{
                try{return store.isKeyEntry(a)&&store.getCertificate(a) instanceof X509Certificate;}
                catch(KeyStoreException e){return false;}
            }).toList();
            if(keys.size()!=1)throw new IllegalStateException("Exactly one signing identity must be available in this pilot.");
            var alias=keys.getFirst();
            var signer=(X509Certificate)store.getCertificate(alias);
            signer.checkValidity();
            var usage=signer.getKeyUsage();
            if(usage!=null && !(usage.length>0 && usage[0]) && !(usage.length>1 && usage[1]))
                throw new IllegalStateException("Certificate is not enabled for digital signing.");
            if(window && !frame){
                var signerName=SignerName.from(signer);
                signingBytes=SealPage.append(original,args.length>=5?args[4]:null,
                    args.length==6?Files.readAllBytes(Path.of(args[5])):null,signerName,language);
                var finalReview=input.resolveSibling("NextApprove-Imzalanacak-Muhurlu.pdf");
                Files.write(finalReview,signingBytes,StandardOpenOption.CREATE_NEW);
                java.awt.Desktop.getDesktop().open(finalReview.toFile());
                var confirmation=new javax.swing.JOptionPane(SealLanguage.of(language).signer()+": "+signerName+" · "+dialogText.review(),
                    javax.swing.JOptionPane.QUESTION_MESSAGE,javax.swing.JOptionPane.OK_CANCEL_OPTION,
                    null,new Object[]{dialogText.signButton(),dialogText.cancelButton()},dialogText.cancelButton());
                var dialog=confirmation.createDialog("NextApprove · "+dialogText.signButton());
                dialog.setAlwaysOnTop(true);
                dialog.setVisible(true);
                dialog.dispose();
                if(!dialogText.signButton().equals(confirmation.getValue()))return;
            }
            var key=store.getKey(alias,null);
            if(!(key instanceof PrivateKey privateKey))throw new IllegalStateException("Token has no signing key.");
            var chain=store.getCertificateChain(alias);
            var certs=chain==null||chain.length==0?List.of(signer):Arrays.asList(chain);
            String algorithm=switch(privateKey.getAlgorithm().toUpperCase(Locale.ROOT)){
                case "RSA"->"SHA256withRSA";
                case "EC","ECDSA"->"SHA256withECDSA";
                default->throw new IllegalStateException("Unsupported card algorithm.");
            };
            temp=Files.createTempFile(parent,".nextapproval-test-",".pdf");
            SignatureInterface signing=content -> {
                try{
                    var gen=new CMSSignedDataGenerator();
                    var cmsSigner=new JcaContentSignerBuilder(algorithm).setProvider(provider).build(privateKey);
                    gen.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(new JcaDigestCalculatorProviderBuilder().build()).build(cmsSigner,signer));
                    gen.addCertificates(new JcaCertStore(certs));
                    return gen.generate(new CMSProcessableByteArray(content.readAllBytes()),false).getEncoded();
                }catch(Exception e){throw new IOException("Card signature failed",e);}
            };
            if(frame) {
                try(var pdf=Loader.loadPDF(signingBytes)){
                    var r=frameRange(pdf,signingBytes);
                    var sig=pdf.getSignatureDictionaries().getFirst();
                    var signed=signingBytes.clone();
                    var der=signing.sign(new ByteArrayInputStream(sig.getSignedContent(signed)));
                    byte[] hex=HexFormat.of().formatHex(der).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
                    if(hex.length>r[2]-r[1]-2)throw new GeneralSecurityException("Signature exceeds reserved space");
                    System.arraycopy(hex,0,signed,r[1]+1,hex.length);
                    Files.write(temp,signed);
                }
            }else{
                try(var out=Files.newOutputStream(temp);var pdf=Loader.loadPDF(signingBytes);var opts=new SignatureOptions()){
                    var sig=new PDSignature();
                    sig.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
                    sig.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
                    sig.setReason("NextApprove test PDF");
                    sig.setSignDate(GregorianCalendar.from(java.time.ZonedDateTime.now(ZoneOffset.UTC)));
                    opts.setPreferredSignatureSize(32*1024);
                    pdf.addSignature(sig,signing,opts);
                    pdf.saveIncremental(out);
                }
                check(temp,signingBytes,signer);
            }
            Files.move(temp,output);
            temp=null;
            if(!window) terminal.printf("Test PDF imzası ve belge bütünlüğü yerelde doğrulandı: %s%n",output.getFileName());
            if(!window) terminal.printf("Bu araç sağlayıcı güven zinciri/iptal doğrulaması veya NextApprove onayı vermez.%n");
        }finally{
            Arrays.fill(pin,'\0');
            if(temp!=null)Files.deleteIfExists(temp);
            try{provider.logout();}catch(javax.security.auth.login.LoginException ignored){}
        }
    }
    private static int[] frameRange(PDDocument pdf,byte[] bytes)throws Exception{
        var all=pdf.getSignatureDictionaries();
        if(all.size()!=1 || all.getFirst().getReason()==null || !all.getFirst().getReason().startsWith("NextApprove: "))
            throw new GeneralSecurityException("Missing server signing frame");
        var r=all.getFirst().getByteRange();
        if(r.length!=4 || r[0]!=0 || r[1]<=0 || r[2]<=r[1]+2 || (long)r[2]+r[3]!=bytes.length
                || bytes[r[1]]!='<' || bytes[r[2]-1]!='>')throw new GeneralSecurityException("Invalid reservation");
        for(int offset=r[1]+1;offset<r[2]-1;offset++)if(bytes[offset]!='0')
            throw new GeneralSecurityException("Frame is already signed");
        return r;
    }
    static void check(Path output,byte[] original,X509Certificate expected)throws Exception {
        byte[] signed=Files.readAllBytes(output);
        if(signed.length<=original.length || !Arrays.equals(original,0,original.length,signed,0,original.length))
            throw new GeneralSecurityException("Original PDF revision changed.");
        try(var pdf=Loader.loadPDF(signed)){
            var all=pdf.getSignatureDictionaries();
            if(all.size()!=1)throw new GeneralSecurityException("Expected exactly one signature.");
            var s=all.getFirst();
            var ranges=s.getByteRange();
            if(ranges.length!=4 || ranges[0]!=0 || ranges[1]<original.length || ranges[2]<=ranges[1]
                || (long)ranges[2]+ranges[3]!=signed.length)throw new GeneralSecurityException("Signature does not cover the final revision.");
            var cms=new CMSSignedData(new CMSProcessableByteArray(s.getSignedContent(signed)),s.getContents(signed));
            var matches=cms.getSignerInfos().getSigners();
            if(matches.size()!=1 || !matches.iterator().next().verify(new JcaSimpleSignerInfoVerifierBuilder().build(expected)))
                throw new GeneralSecurityException("Signature verification failed for the selected card certificate.");
        }
    }
}
