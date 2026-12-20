[English](README.md) · [Türkçe](README.tr.md) · [Deutsch](README.de.md) · [العربية](README.ar.md) · [Kurmancî](README.ku.md) · [Español](README.es.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md)

# NextApproval

[NextApprove · Güvenli e-imza ve zincir kanıtı denemesi](docs/E-SIGNATURE.tr.md)

[İş akışı ve algoritma](docs/WORKFLOW.tr.md)

**NextLife modülü.**

![NextApproval: Yetkili insanın kararını kaydeder](assets/module-cover.webp)

## NextLife’taki görevi

Yetkili insanın kararını incelenen proje sürümüyle ilişkilendirerek kaydeder.

### Kapsam ve güvenceler

Onay, incelenen sürüme bağlıdır. Geçersiz kılınmış veya bulunmayan onayla ilerlenemez.

## İlgili modüller

- [NextResult](https://github.com/human-centered-computing/nextresult/blob/main/README.tr.md) · Geri bildirim ve diğer kanıtlarla insanlara sağlanan faydayı ve olası zararları değerlendirir.
- [NextAI](https://github.com/human-centered-computing/nextai/blob/main/README.tr.md) · Ortak model ve araç altyapısıdır. İşlem öncesinde yetkiyi ve gereken onayı denetler.
- [NextCouncil](https://github.com/human-centered-computing/nextcouncil/blob/main/README.tr.md) · Yetkili kurul üyeleri etik kuralları belirler ve yetkileri kapsamındaki projeler hakkında onay kararı verir. NextApproval bu kararları kaydeder.
- [NextRole](https://github.com/human-centered-computing/nextrole/blob/main/README.tr.md) · Kimin, hangi işlemi, hangi yetki sınırları içinde yapabileceğini tanımlar.

## Mevcut dokümantasyon

> Bu herkese açık belge deposu Framework tanımına dayanır. Geliştirme, sürüm ve işletim hazırlığı ayrı inceleme gerektirir. Asıl Framework malzemesi ve geçmişi korunur.
>
> [Kaynak tanım](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextApproval/README.tr.md) · [Planlama ve analiz](https://github.com/human-centered-computing/nextroadmap/tree/main/NextApproval)

> **Yerelleştirme standardı:** İngilizce esas, varsayılan ve yedek dildir; Almanca, Türkçe ve Arapça zorunlu seçilebilir çevirilerdir. Mevcut ek diller korunabilir. Bkz. [HCC politikası](https://github.com/human-centered-computing/.github/blob/main/POLICIES.md#10-multilingual-and-universal-design).

## NextLife içindeki konumu

![NextApproval: Yetkili insanın kararını kaydeder. Sürüme bağlı karar.](assets/module-relationships.tr.svg)

## Depo ve modül bağımlılıkları

- **Bağımsız ürün deposu:** [NextApproval](https://github.com/human-centered-computing/nextapproval)
- [Framework depo kataloğu](https://github.com/human-centered-computing/nextlife-framework/blob/main/README.tr.md)

**İlgili modüller ve depolar (tasarım bağlantılarıdır; çalışan entegrasyon kanıtı değildir):**

- [NextID](https://github.com/human-centered-computing/nextid) · [Framework tanımı](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextID/README.tr.md)
- [NextRole](https://github.com/human-centered-computing/nextrole) · [Framework tanımı](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextRole/README.tr.md)
- [NextFlow](https://github.com/human-centered-computing/nextflow) · [Framework tanımı](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextFlow/README.tr.md)
- [NextLog](https://github.com/human-centered-computing/nextlog) · [Framework tanımı](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextLog/README.tr.md)

## Amaç

NextApproval, NextLife platformunda onay talepleri, karar adımları, yetkilendirme ve onay geçmişi için planlanan uygulama çalışma alanıdır.

## Tasarım ve kabul ölçütleri (önerilen)

Onay yetkisi, karar gerekçesi, kapsam ve zaman damgaları izlenebilir olmalıdır. Onay, bağımsız doğrulamanın veya insan sorumluluğunun yerini tutmaz.

## Mimari

Uygulamaya özgü ayarlar, arayüzler ve entegrasyonlar burada bulunur. Ortak açık kaynak Core bileşenlerini buraya kopyalamak yerine [merkezî Core kataloğundan](https://github.com/human-centered-computing/nextlife-framework/blob/main/Core/README.tr.md) sürümleri belirlenerek kullanırız.

## Mevcut çalışma

Kişisel NextLife deposunda [mevcut NextApproval uygulama klasörü](https://github.com/muratdelen/NextLife/tree/main/apps/NextApproval) bulunuyor. Bu bağlantı ileride inceleme ve uyarlama için referanstır; **kaynak kodlar ve yapılandırmalar bu depoya henüz aktarılmadı**. Taşımadan önce bağımlılıklar, lisanslar, gizlilik ve sır niteliğindeki veriler gözden geçirilmelidir.

**Durum:** Yalnızca başlangıç dokümantasyonu; uygulama kodunun aktarımı yapılmadı.
