[English](README.md) · [Türkçe](README.tr.md) · [Deutsch](README.de.md) · [العربية](README.ar.md) · [Kurmancî](README.ku.md) · [Español](README.es.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md)

# NextApproval

[ワークフローとアルゴリズム（英語）](docs/WORKFLOW.md)

**NextLifeモジュール.**

![NextApproval · NextLifeモジュール](assets/module-cover.webp)

## NextLifeにおける役割

審査対象となったプロジェクトの改訂版について、権限を持つ人の決定を記録する。

### 適用範囲と保護措置

承認は審査済みのバージョンにひもづく。承認が差し替えられて無効になった場合や、承認が存在しない場合は、処理を進めてはならない。

![NextApproval · モジュール関連図](assets/module-relationships.shared.svg)

*図は設計上の関係を示すもので、連携の稼働を示すものではありません。*

## 関連モジュール

- [NextResult](https://github.com/human-centered-computing/nextresult/blob/main/README.ja.md) · 意見やその他の証拠を用いて、人にとっての利益と害を評価する。
- [NextAI](https://github.com/human-centered-computing/nextai/blob/main/README.ja.md) · モデルとツールを提供する共通基盤。処理の実行前に、権限と必要な承認を確認する。
- [NextCouncil](https://github.com/human-centered-computing/nextcouncil/blob/main/README.ja.md) · 権限を持つ人が倫理規則を定め、委任された範囲でプロジェクトの承認を決定する。その決定はNextApprovalが記録する。
- [NextRole](https://github.com/human-centered-computing/nextrole/blob/main/README.ja.md) · 誰が何を、どの範囲で行うことを許されているかを定める。

[英語の詳細な参照 README](README.md)
