# NextApprove · Güvenli e-imza ve zincir kanıtı

**Durum:** Tasarım ve sentetik deneme. Gerçek e-imza, sağlayıcı bağlantısı, zincir işlemi, veri yayını veya canlı dağıtım yoktur. Mevcut ürün deposunun adı **NextApproval**; bu çalışma için ayrı ürün deposu açılmaz.

## Üç ayrı işlem

| İşlem | Ne gösterir? | Ne göstermez? |
| --- | --- | --- |
| GitHub hesabıyla iç onay | Yetkili kişinin belirli sürüme verdiği karar | Güvenli elektronik imza |
| Sağlayıcı üzerinden güvenli e-imza | İmzalayan kişinin nitelikli elektronik sertifikası kullanılarak imzaladığı belge ve doğrulama sonucu | Her işlem için yetki veya blockchain kaydı |
| İsteğe bağlı zincir kanıtı | Denetimi yapılmış belge paketine bağlı bir taahhüdün belirli bir kayıtta yer alması | Gerçek dünyada kimin imzaladığı, sertifikanın geçerliliği, yasal zaman damgası veya onay |

## Hedef iş akışı

1. NextID oturumu açar; NextRole, gereken karar veya imza yetkisini ayrı doğrular. NextApproval kullanıcıya değişmeyecek belgeyi, sürümü, amacı ve işlem türünü gösterir. Kullanıcı açıkça karar verir. Belge değişirse eski onay veya imza talebi yeni belgeye taşınmaz.
2. Yalnız kurum içi onay gerekiyorsa yetkili kişinin kararı kaydedilir. Güvenli e-imza gerekiyorsa kullanıcıyı yetkili sağlayıcının doğrulanmış imzalama çözümüne yönlendir. Sertifika PIN’i veya özel anahtar NextApproval’a gelmez.
3. İmzalı belgeyi, beklenen dosya, imzalayan kimliği ve çalışmanın yetki kapsamıyla sunucuda eşleştir. Yetkili entegrasyonun ve yerleşik doğrulama kütüphanesinin doğrulama çıktısını kaydet. Sertifika veya iptal durumu belirlenemiyorsa, zaman kanıtı gerekliyken yoksa, belge değişmişse veya hizmet erişilemiyorsa işlemi “imzalandı” sayma. Hukuki şekil denetimi gerçek pilot öncesinde yapılır.
4. İsteğe bağlı blockchain kanıtı, ancak gerçek imza doğrulandıktan ve ilgili paylaşım/masraf yetkisi verildikten sonra hazırlanır. Özel kasada imzalı belge, sağlayıcı doğrulama raporu ve benzersiz, rastgele gizli değer saklanır. Zincire yalnız rastgele değerle güçlendirilmiş kriptografik taahhüt gider; belge, çıplak dosya özeti, kişisel veri, sertifika numarası veya kimlik bilgisi gitmez. Üretimde standart kitaplık ve belgelenmiş format kullanılır. Zincir kaydı gecikirse bunu ayrı bekleyen kanıt olarak göster; gerçek imzayı silmez ve eksik imzanın yerine geçmez.
5. Geçerli bir zincir kaydı, varsa defter işlemi kimliği, ağ kimliği ve doğrulanmış kesinlik bilgisiyle kaydedilir. Resmî zaman damgası gereken yerde ilgili sağlayıcı hizmeti ayrıca kullanılır. NextLog yalnız gerekli işlem ve sonuç bilgisini alır.

## Geleceğe uyum ve insanın imzası

- İmza sağlayıcılarını değiştirilebilir bağdaştırıcılarla bağla. İstek ve doğrulama kaydında yöntem, sağlayıcı, politika sürümü ve doğrulama zamanı ayrı alanlardır. Desteklenmeyen yeni bir yöntem eski veya daha zayıf yönteme sessizce dönmez.
- Kuantum sonrası algoritmaları (ör. [NIST FIPS 204 ML-DSA](https://csrc.nist.gov/pubs/fips/204/final)) ayrı bir teknik uyumluluk profili olarak değerlendir. Yalnız yerleşik uygulama ve uygunluk testiyle ilerle. Bir algoritma standardı, Türkiye’de güvenli e-imza statüsü sağladığı anlamına gelmez. Bu taslakta kuantum sonrası imza uygulanmadı veya denetlenmedi.
- Yapay zekâ belgeyi özetleyebilir, farkları ve riskleri işaretleyebilir. Gerçek imza yetkisini alamaz, insan adına imza atamaz. İmzalayan, yapay zekâ özetinin yanında bağlayıcı metnin tamamını ve incelemiş olduğu kesin sürümü görür.
- Belge, imza, doğrulama dayanağı ve gerekiyorsa zaman kanıtı, sağlayıcı değişse bile dışa aktarılabilir ve yeniden incelenebilir tutulur. Saklama süresi ve yeniden doğrulama koşulları kurum politikasıyla tanımlanır.

## Elektronik onay mührü

Arka planı şeffaf PNG, NextApprove’un görsel onay işaretidir. **İç onay kaydedildi** etiketinin yanında, yalnız yetkili insanın o belge sürümü için verdiği geçerli iç onay varsa gösterilir. İmza bekleyen, reddedilen veya sürümü değişen belgede bu işaret görünmez. Güvenli e-imza sonucunu ayrı durum ve açıklamayla göster; görsel mühür, hukuki elektronik mühür veya kriptografik imza kanıtı değildir.

Güvenli e-imza gereken bir PDF’de mühür belgenin parçası olacaksa, önce imzalanacak görünüme eklenir ve kullanıcı aynı dosyayı görüp imzalar. İmzalı PDF’ye sonradan görsel eklenmez. Sadece NextApprove arayüzündeki durum rozeti dosya baytlarını değiştirmez. [İmzalı PDF’lerde işlem sınırları](https://helpx.adobe.com/acrobat/desktop/e-sign-documents/learn-about-signatures/signed-pdf-limitations.html)

## Bu PR’daki sınır

Python denemesi yalnız yapay kullanıcı ve belge özetleriyle çalışır. GitHub iç onayı e-imza gereksinimini karşılamaz. Sağlayıcı yoksa güvenli e-imza adımı bekler. Zincir örneği sadece taahhüt üretimini gösterir; ağ seçmez, işlem göndermez, ücret doğurmaz ve imza üretmez.

İlk pilot için sağlayıcı/entegrasyon, test sertifikası, onaylı sentetik belge ve kurumun iş akışı sahibi belirlenmelidir. Defter teknolojisi bu karardan ayrıdır. Bu depoda anahtar, PIN, kurum belgesi veya kişisel veri saklanmaz.

[5070 sayılı Elektronik İmza Kanunu](https://www.mevzuat.gov.tr/mevzuatmetin/1.5.5070.pdf) · [BTK elektronik sertifika hizmet sağlayıcıları](https://www.btk.gov.tr/elektronik-sertifika-hizmet-saglayicilari) · [NextCouncil GitHub onayı taslağı](https://github.com/human-centered-computing/nextcouncil/pull/13)
