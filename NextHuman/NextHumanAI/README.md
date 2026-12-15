# NextHumanAI — İnsan onayı raporları / Human approval reports

NextHumanAI teknik kanıtı derler. NextHuman değerlendirmeyi düzenler; NextApproval, yetkili insanın kararını ve kapsamını kaydeder. Bir model çıktısı, test, GitHub birleştirmesi veya bu rapor insan onayı yerine geçmez.

Her onaylanan iş için ayrı bir kayıt oluşturulur: iş ve sürüm, onaylayan yetkili kişi ve tarih, onayın kapsamı ve türü, NextEvidence kimliği, ayrı doğrulama sonucu, kalan sınırlar ve işlemin durumu. Özel kanıtın yalnız kimliği verilir; gizli içerik, onay görüşmesi ve yetkisiz bağlantılar açık rapora taşınmaz. Bekleyen, reddedilen ve geri çekilen kararlar onaylanmış işler listesine girmez. Daha yeni bir karar önceki kaydı silmez; onu geçersiz kılan sürümü işaretler.

## Onaylanmış çalışmalar / Approved work

| Rapor | Kapsam | Durum | Kanıt |
| --- | --- | --- | --- |
| [NHA-APP-001](reports/NHA-APP-001.md) | İnsan ön onayı ve sonradan onay kuralı | Dokümantasyon ana dalda; dağıtım yok | ETH-E001 (özel); kamuya açık GitHub kontrolü raporda |

**English:** Record one reviewed revision and human decision per approved item. Each record cites evidence, verification, limitations and execution state. Private evidence is represented by its identifier only. Approval is not a production release.
