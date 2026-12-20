package org.hcc.nextapproval.device;

import java.util.Locale;
record SignerDialogLanguage(String review,String unlock,String pin,String continueButton,String signButton,String cancelButton){
    static SignerDialogLanguage of(String language){
        return switch(Locale.forLanguageTag(language).getLanguage()){
            case "en" -> new SignerDialogLanguage("Review the document and the signer on the last page.","Unlock the card to preview the signer.","Only the cardholder should enter the PIN.","Open card and preview","Sign PDF","Cancel");
            case "de" -> new SignerDialogLanguage("Dokument und unterzeichnende Person auf der letzten Seite prüfen.","Karte entsperren, um den Namen anzuzeigen.","Die PIN darf nur der Karteninhaber eingeben.","Karte öffnen und ansehen","PDF signieren","Abbrechen");
            case "ar" -> new SignerDialogLanguage("راجع المستند واسم الموقّع في الصفحة الأخيرة.","افتح البطاقة لعرض اسم الموقّع.","يُدخل حامل البطاقة فقط الرقم السري.","فتح البطاقة والمعاينة","توقيع PDF","إلغاء");
            case "ku" -> new SignerDialogLanguage("Belge û navê îmzeker li rûpela dawî kontrol bike.","Qertê veke da ku navê îmzeker bibînî.","Tenê xwediyê qertê PINê binivîse.","Qertê veke û binêre","PDFê îmze bike","Betal bike");
            case "es" -> new SignerDialogLanguage("Revisa el documento y el firmante en la última página.","Desbloquea la tarjeta para ver el nombre.","Solo el titular debe introducir el PIN.","Abrir tarjeta y revisar","Firmar PDF","Cancelar");
            case "ja" -> new SignerDialogLanguage("文書と最終ページの署名者名を確認してください。","カードのロックを解除して署名者名を表示します。","PINはカード所有者本人が入力してください。","カードを開いて確認","PDFに署名","キャンセル");
            case "zh" -> new SignerDialogLanguage("请核对文件和最后一页的签名人。","解锁卡片以预览签名人。","只有持卡人可以输入 PIN。","打开卡片并预览","签署 PDF","取消");
            case "fr" -> new SignerDialogLanguage("Vérifiez le document et le signataire sur la dernière page.","Déverrouillez la carte pour afficher le nom.","Seul le titulaire doit saisir le code PIN.","Ouvrir la carte et vérifier","Signer le PDF","Annuler");
            case "ru" -> new SignerDialogLanguage("Проверьте документ и имя подписанта на последней странице.","Разблокируйте карту для просмотра имени.","PIN вводит только владелец карты.","Открыть карту и просмотреть","Подписать PDF","Отмена");
            default -> new SignerDialogLanguage("Önizleme’de PDF’yi ve son sayfadaki imzacı adını kontrol edin.","Kart açılınca imzacı adı önizlemeye eklenecek.","PIN’i yalnız kart sahibi girmelidir.","Kartı aç ve önizle","PDF’yi imzala","Vazgeç");
        };
    }
}
