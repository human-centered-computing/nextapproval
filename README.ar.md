[English](README.md) · [Türkçe](README.tr.md) · [Deutsch](README.de.md) · [العربية](README.ar.md) · [Kurmancî](README.ku.md) · [Español](README.es.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md)

# NextApproval

[سير العمل والخوارزمية (بالإنجليزية)](docs/WORKFLOW.md)

**وحدة NextLife.**

![NextApproval · وحدة NextLife](assets/module-cover.webp)

## الدور في NextLife

يسجل قرار الشخص المخوّل بشأن نسخة المشروع التي خضعت للمراجعة.

### النطاق وتدابير الحماية

ترتبط الموافقة بالإصدار الذي خضع للمراجعة. ولا يجوز المضي استنادًا إلى موافقة أُبطلت أو عند غيابها.

![NextApproval · مخطط علاقات الوحدة](assets/module-relationships.shared.svg)

*يعرض المخطط علاقات التصميم، ولا يثبت وجود تكامل تشغيلي.*

## الوحدات ذات الصلة

- [NextResult](https://github.com/human-centered-computing/nextresult/blob/main/README.ar.md) · يقيّم المنافع والأضرار التي تلحق بالناس استنادًا إلى الملاحظات والأدلة الأخرى.
- [NextAI](https://github.com/human-centered-computing/nextai/blob/main/README.ar.md) · بنية تحتية مشتركة للنماذج والأدوات تتحقق من الصلاحيات والموافقات المطلوبة قبل تنفيذ الإجراءات.
- [NextCouncil](https://github.com/human-centered-computing/nextcouncil/blob/main/README.ar.md) · يضع أشخاص مخوّلون القواعد الأخلاقية ويبتّون في الموافقة على المشاريع ضمن نطاق صلاحياتهم، ويسجل NextApproval قراراتهم.
- [NextRole](https://github.com/human-centered-computing/nextrole/blob/main/README.ar.md) · يحدد من يحق له تنفيذ كل إجراء، وضمن أي نطاق.

## الوثائق الحالية

> تم إعداد هذا المستودع الخاص استنادًا إلى مواصفات إطار العمل. يتطلب التنفيذ والإصدار والجاهزية التشغيلية مراجعة مستقلة. وتُحفظ المواد الأصلية وسجلها في إطار العمل.
>
> [المواصفات المصدرية](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextApproval/README.ar.md) · [التخطيط والتحليل](https://github.com/human-centered-computing/nextroadmap/tree/main/NextApproval)

> **معيار التوطين:** الإنجليزية هي اللغة المرجعية والافتراضية والاحتياطية؛ والألمانية والتركية والعربية ترجمات إلزامية قابلة للاختيار. يجوز الاحتفاظ باللغات الإضافية الموجودة. راجع [سياسة HCC](https://github.com/human-centered-computing/.github/blob/main/POLICIES.md#10-multilingual-and-universal-design).

## المستودع واعتماديات الوحدات

- **مستودع المنتج المستقل:** [NextApproval](https://github.com/human-centered-computing/nextapproval)
- [دليل مستودعات إطار العمل](https://github.com/human-centered-computing/nextlife-framework/blob/main/README.ar.md)

**الوحدات والمستودعات المرتبطة (مراجع تصميمية وليست دليلًا على تكامل عامل):**

- [NextID](https://github.com/human-centered-computing/nextid) · [مواصفات إطار العمل](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextID/README.ar.md)
- [NextRole](https://github.com/human-centered-computing/nextrole) · [مواصفات إطار العمل](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextRole/README.ar.md)
- [NextFlow](https://github.com/human-centered-computing/nextflow) · [مواصفات إطار العمل](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextFlow/README.ar.md)
- [NextLog](https://github.com/human-centered-computing/nextlog) · [مواصفات إطار العمل](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextLog/README.ar.md)

## الغرض

NextApproval هو مساحة عمل تطبيق ضمن NextLife مخصصة لـطلبات الموافقة وخطوات اتخاذ القرار والتفويض وسجل الموافقات.

## معايير التصميم والقبول (مقترحة)

يجب أن تكون صلاحية الموافقة ومبررات القرار ونطاقه وطوابعه الزمنية قابلة للتتبع. لا تحل الموافقة محل التحقق المستقل أو المساءلة البشرية.

## الهندسة المعمارية

تندرج هنا الإعدادات والواجهات والتكاملات الخاصة بالتطبيق. يجب أن تبقى مكونات Core المشتركة مفتوحة المصدر ذات إصدارات مستقلة، وأن تتم الإشارة إليها عبر [دليل Core المركزي](https://github.com/human-centered-computing/nextlife-framework/blob/main/Core/README.md) بدلًا من نسخها إلى هذه الوحدة.

## العمل الحالي

يحتوي مستودع NextLife الشخصي على [مساحة عمل تطبيق NextApproval القائمة](https://github.com/muratdelen/NextLife/tree/main/apps/NextApproval). وهي مرجع للتقييم والترحيل لاحقًا؛ **لم يُنسخ كودها المصدري أو إعداداتها إلى هنا بعد**. راجع التبعيات والتراخيص والخصوصية والأسرار قبل أي ترحيل.

**الحالة:** هيكل توثيقي فقط؛ لا يحتوي هذا المستودع بعد على تنفيذ التطبيق المُرحّل.
