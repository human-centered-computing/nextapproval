# NextApprove kart testi, macOS

Bu yardımcı araç yalnız yerel, imzasız örnek PDF ve işletim sisteminin kabul
ettiği sağlayıcı PKCS#11 kütüphanesiyle kullanılır. Kart takılı ve
sertifika bileşeni kurulu olmalıdır. Ağ üzerinden PIN kabul etmez. Yardımcı
aracı yalnız kart sahibi kendi Terminal penceresinde çalıştırır. Yanlış PIN
ile tekrar denemeyi otomatikleştirmez. Yalnız tek imzacı sertifikası bulunan
kart ve tek örnek PDF içindir.

NextApprove’da **Nitelikli e-imza → PDF’yi e-imzaya hazırla** ile indirilen
örnek PDF giriş dosyasıdır. İmzadan sonra yeni PDF oluşur; eski dosya
değişmez. Bu yerel test, belge bütünlüğü ve kart imzası kontrolüdür.
Sertifika zinciri, iptal durumu, zaman ve kişi eşleştirmesi sunucu tarafında
doğrulanmadan NextApprove kaydı imzalandı sayılmaz.

```sh
mvn -f device-bridge/pom.xml package dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java -cp "device-bridge/target/nextapproval-device-0.1.0-SNAPSHOT.jar:$(cat device-bridge/target/classpath.txt)" \
  org.hcc.nextapproval.device.LocalCardSigner sign verified-akis.cfg downloaded-example.pdf signed-test.pdf
```

PKCS#11 yapılandırması yalnız eldekurulumu doğrulanmış resmî kütüphane
yolunu içerir (örneğin `name = NextApproveLocalCard` ve `library = /.../vendor.dylib`).
PIN veya kimlik bilgisi bu dosyaya yazılmaz.
