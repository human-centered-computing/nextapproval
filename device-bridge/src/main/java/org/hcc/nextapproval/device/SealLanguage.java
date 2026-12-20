package org.hcc.nextapproval.device;

import java.util.Locale;
record SealLanguage(String title,String signer,String pilot){
    static SealLanguage of(String tag){
        return switch(Locale.forLanguageTag(tag==null?"tr":tag).getLanguage()){
            case "en" -> new SealLanguage("Electronic signature","Signed by","NextApprove · Test");
            case "de" -> new SealLanguage("Elektronische Signatur","Unterschrieben von","NextApprove · Test");
            case "ar" -> new SealLanguage("توقيع إلكتروني","الموقّع","NextApprove · اختبار");
            case "ku" -> new SealLanguage("Îmzeya elektronî","Îmzeker","NextApprove · Ceribandin");
            case "es" -> new SealLanguage("Firma electrónica","Firmado por","NextApprove · Prueba");
            case "ja" -> new SealLanguage("電子署名","署名者","NextApprove · テスト");
            case "zh" -> new SealLanguage("电子签名","签名人","NextApprove · 测试");
            case "fr" -> new SealLanguage("Signature électronique","Signataire","NextApprove · Test");
            case "ru" -> new SealLanguage("Электронная подпись","Подписант","NextApprove · Тест");
            default -> new SealLanguage("Elektronik imza","İmzalayan","NextApprove · Test");
        };
    }
}
