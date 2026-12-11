# NextApproval · İncelenen sürüme bağlı karar

[English](WORKFLOW.md) · [Türkçe](WORKFLOW.tr.md) · [Modül sayfası](../README.tr.md)

Önerilen iş akışı. Bu depo onay sözleşmesini belgeler; çalışan karar servisi ya da onay yetkisi sağlamaz.

![İş akışı ve durma koşulu](../assets/workflow.tr.svg)

## Algoritma

1. **Karar özetini hazırla.** Talebi, tam proje veya sürüm kimliğini, kanıtı, önemli riskleri ve istenen işlemi kaydet.
2. **Yetkili karar sahibini belirle.** Güncel yetkili rolü ve kapsamı belirle. Gerektiğinde hazırlayanı ve inceleyeni ayır; PR birleştirme yetkisi sürüm kararı değildir.
3. **Tam sürümü incele.** Doğrulanmış kanıtı, itirazları ve açık eksikleri sun. Yapay zekâ önerisini onaya dönüştürme.
4. **İnsan kararını kaydet.** Onay, ret veya düzeltme talebini karar sahibi, kapsam, gerekçe ve zamanla kaydet. Tam sürüme bağla.
5. **Kullanmadan önce kapsamı doğrula.** Yalnız aynı sürümü ve eylemi kapsayan geçerli karar kullanılabilir. Değişen çıktı tekrar incelenir.

## Durma koşulları

Eksik, eskimiş veya kapsam dışı onay yayına izin vermez. PR birleşmesi, sessizlik ya da başka bir görevden onay çıkarma.

## Önerilen kabul kontrolleri

- A sürümüne verilen karar B sürümünü kapsamamalı.
- Karar yetkisi olmayan inceleyen onay verememeli.
- Reddedilen veya düzeltme istenen sürüm engelli kalmalı.

Bu dokümantasyon değişikliği yeni bir çalışma zamanı testi veya dağıtım kanıtı değildir.

## Kaynak ve kapsam

- İncelenen `main` commit’i: `f34f18c755cd04f429fe52f7f139db154d58eeed`.
- [nextrole](https://github.com/human-centered-computing/nextrole)
- [nextcouncil](https://github.com/human-centered-computing/nextcouncil)
