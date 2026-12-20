# NextApprove / NextLife

Angular menü rotası: `/nextapproval`. API: `/api/nextapproval/`.
H2 veritabanı yerel pilot içindir. PDF boyutu 5 MB ile sınırlıdır; içerik
dondurulur ve her onayda sürüm özeti yeniden doğrulanır. Sıralı adımlar
öncekini bekler; paralel adımlar kendi yetkilisine açılır. Ret gerekçesi
zorunludur. Karara sadece atanmış NextID kimliği erişir.

- NextID JWT imzası, süre, issuer ve `nextapproval-api` audience doğrulanır.
- `nextapproval.view`, `nextapproval.create`, `nextapproval.update` ayrı
  roller olarak denetlenir. Yeni yetki bu kurulumla otomatik verilmez.
- `deploy/nextlife-local.compose.yaml` ağ içinde, dış port açmadan servisi başlatır.
  NextLife yerel gateway yapılandırmasına `gateway-location.nginx` bloğu eklenir.
  NextID, yalnız yetkili NextLife istemcisine `nextapproval-api` hedefini eklemelidir.
- Nitelikli e-imza adımı **açıkça kapalıdır**: sağlayıcı, güven zinciri,
  iptal kontrolü ve belge/kişiye bağlı imza dönüşü doğrulanmadan tamamlanmaz.
  Önceki sentetik test sertifikaları bu hizmete yerleştirilmemiştir.

## İmza hazırlığı
Yetkili ve sırası açık e-imza adımı, belge özetine bağlı 10 dakikalık hazırlık açabilir. PDF yeniden indirilirken kapsam ve bütünlük denetlenir. Ret ve iptal hazırlığı geçersiz kılar; imza veya onay üretilmez.

### Mevcut NextID oturumunda 401 ve 403

- Yerel gateway, JWKS için yalnız beklenen NextLife alan adını kabul eder.
  Docker ağında gateway adı yerine `http://nextlife.localhost/id/realms/nextlife/protocol/openid-connect/certs`
  kullanılır. Aksi durumda gateway 421 döndürebilir.
- Yerel Keycloak yönetiminde `nextlife-web` istemcisinin token eşlemelerine
  `deploy/nextid-nextapproval-audience.json` içindeki audience mapper'ı ekle.
  Yalnız erişim token'ına hedef eklenir; bu bir rol ataması değildir.
- `nextapproval.view`, `nextapproval.create`, `nextapproval.update` rollerini
  oluştur ve yalnız ilgili yetkili kullanıcıya, işine uygun olanları ata.
  Genel kullanıcı, varsayılan grup veya kurumun canlı ortamına yetki verme.
- Mevcut oturumda önce sayfayı yenile; yeni claim gelmezse çıkıp yeniden gir.
  401: kaynak, token veya audience. 403: roller. Yetkisiz istek olarak başarısız
  olma kuralı ve API'nin imza adımı kısıtları kaldırılmaz.

### Onaylayan seçimi

İlk adım varsayılan olarak “Ben”dir. Sunucu gönderen kişinin kimliğini
NextID token’ından alır; teknik kimlik kullanıcıya gösterilmez. Başka bir onaylayan için her adımda aynı arama açılır: üç karakter,
açık Ara komutu ve en fazla 15 sonuç. Tüm kullanıcılar baştan listelenmez.
Arama kullanıcının mevcut NextRole dizin izniyle çalışır. Atamada kullanıcı
adı NextID dizininde yeniden doğrulanır; karar yetkisi değişmeyen NextID
hesap kimliğine bağlanır. Ekranda teknik kimlik yerine kişi adı gösterilir.

### Sonraya bırakılan iş: E-imza kurulum asistanı

İlk gerçek kart denemesinden sonra geliştirilecek. Asistan işletim sistemi ve
mimarisine göre bileşeni seçer; okuyucuyu ve kartı ayrı kontrol eder; yalnız
resmî, yayıncı imzası doğrulanmış paketi sunar ve işletim sistemi gerekiyorsa
kullanıcıdan kurulum onayı alır. Kurulumdan sonra sertifika görünürlüğü ayrı
doğrulanır. Hazırlık aşamasında PIN istenmez; kartı yalnız sahibi imza için
kullanır. Avukat ve diğer kullanıcılar için ayrı uygulama yapılmaz.

Fiziksel pilot: ACR39U ve kart arasında PC/SC bağlantısı doğrulandı.
Bu sonuç, kart sertifikasının veya PDF imzasının doğrulandığı anlamına gelmez.

### Belgede doğrulanan imzayı onay kaydına bağlama

- Kart ve PIN cihazda kalır. İstemci sunucunun ürettiği, tek bir hazırlık kimliğine ait mühürlü PDF’yi inceler. İmza, PDF’nin ayrılmış alanına yazılır. Sunucu bu alan dışında bir baytın değiştiği dosyayı kabul etmez.
- Bu yol varsayılan olarak kapalıdır. Sunucuda yerel işletmeci, kart sahibinin kimliğini doğruladıktan sonra onun gerçek NextID `sub` değerini sertifikanın SHA-256 parmak izine kaydeder. Örnek ad/soyad karşılaştırması, istemcinin beyanı veya önceki pilot imza kimlik bağlamaz.
- `NEXTAPPROVAL_SIGNER_BINDINGS_FILE`: salt okunur dosyada NextID subject → küçük harfli 64 haneli sertifika parmak izi eşlemesi (Java properties). `NEXTAPPROVAL_SIGNER_TRUST_FILE`: güvenilen imza CA’larının PEM dosyası; `NEXTAPPROVAL_SIGNER_OCSP_URL`: doğrulanmış sağlayıcı durum servisi. İptal durumu doğrulanamazsa işlem kapanmaz. Üretimde zaman damgası, uzun süreli doğrulama, nitelikli sertifika politikası ve uzak istemci kurulumu ayrı doğrulanır.
- Pilot çıktıları sistemin kayıt bazlı imza hazırlığını taşımadığından var olan onaylara otomatik aktarılmaz. Doğrulanmış yeni imza, hazırlığı tüketir, PDF’yi imza kanıtı olarak kaydeder ve sadece ilgili adımı tamamlar.

Uzak pilot için `deploy/nextlife-remote.compose.yaml` kullanılır. Var olan HTTPS NextLife ve NextID adreslerini, NextApproval audience/rollerini ve mevcut gateway ağını doğruladıktan sonra eklenir. NextApproval API’nin portu internete açılmaz; mevcut NextLife HTTPS ağ geçidinde `/api/nextapproval/` yolu kullanılır. Uzak NextDesign paketinin aynı sürümde olması gerekir.

Kart yardımcısını başlatan yerel kullanıcı servisi `NEXTAPPROVE_HTTPS_ORIGIN` değerinde yalnız izinli NextLife HTTPS adresini alır (sonunda eğik çizgi yok). Yardımcı yalnız 127.0.0.1 üzerinde dinler, diğer siteleri reddeder ve uzak adres üzerinden yalnız kayıt bağlı imza yolunu kabul eder. Tarayıcı ilk kullanımda yerel bağlantı izni isteyebilir; tarayıcı güvenlik ayarlarını genel olarak kapatmayın. Önce yetkili bir test hesabı ve o kişinin fiziksel kartıyla uzak HTTPS → NextID → Mac önizleme/PIN → geçerli imza → onay sonucu birlikte sınanır.

### Yerel NextStorage sahipliği

Yeni isteklerde PDF, NextStorage’da taranmış ve hazır hâle gelmiş tek bir değişmez nesne olarak tutulur. NextApprove sadece NextStorage nesne/sürüm referansını, SHA-256 özetini ve onay durumunu tutar. İmzalı çıktı ayrı bir sürüm/kanıttır; onun da baytları NextStorage’da tutulur. Geçici imza belgesi yalnız kısa ömürlü işlem belleğinde kalır. Depo yazmayı reddederse yerel veritabanına kopya düşülmez.

Bu pilotun eskiden yüklenmiş PDF’leri salt okunur uyumluluk yoluyla açılır; aktarım ve silme yapmaz. Yerelde NextStorage özel Docker ağında çalışır. NextApprove’un denetimli kaynak hesabı sadece NextApprove PDF amaçlarını ve kendi NextID tenant kapsamını kullanır. Kullanıcının onay kaydına erişimi her indirme ve imzalama adımında ayrıca denetlenir.

İmza alanında gösterilen ad, NextID profilindeki görünen ad değildir: imza sertifikasının tek, doğrulanabilir ortak ad alanıdır. Kimlik/seri numarası alanları PDF sayfasına yazılmaz. Yerel testte kart önce okunur, sonra kart sahibi adın ve mührün bulunduğu son PDF’yi görür ve ayrıca imzalamayı seçer. Kayıt bağlı akışta işletmeci eşleştirmeye karşılık gelen sertifikayı salt okunur `NEXTAPPROVAL_SIGNER_CERT_DIR/<parmak-izi>.pem` altında sunar; parmak izi, geçerlilik ve imzadan sonra güven zinciri/iptal denetlenir. Başlık ve imzalayan etiketi arayüzdeki dile göre hazırlanır; ad çevrilmez. Yalnız yerel deneme dosyasında dile uygun test ibaresi bulunur.
