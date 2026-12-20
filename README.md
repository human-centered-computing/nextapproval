[English](README.md) · [Türkçe](README.tr.md) · [Deutsch](README.de.md) · [العربية](README.ar.md) · [Kurmancî](README.ku.md) · [Español](README.es.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md)

# NextApproval

[NextApprove · Qualified e-signature and ledger evidence pilot](docs/E-SIGNATURE.md)

[Workflow and algorithm](docs/WORKFLOW.md)

**NextLife module.**

![NextApproval: Records the authorized human decision](assets/module-cover.webp)

## Role in NextLife

Records an authorized human decision for the reviewed project revision.

### Scope and safeguards

The approval is tied to the reviewed version. A superseded or missing approval does not authorize proceeding.

## Related modules

- [NextResult](https://github.com/human-centered-computing/nextresult/blob/main/README.md) · Assesses benefits and harms to people using feedback and other evidence.
- [NextAI](https://github.com/human-centered-computing/nextai/blob/main/README.md) · Shared infrastructure for models and tools; it checks authorization and required approval before actions.
- [NextCouncil](https://github.com/human-centered-computing/nextcouncil/blob/main/README.md) · Authorized people set ethical rules and decide project approvals within their mandate. NextApproval records their decisions.
- [NextRole](https://github.com/human-centered-computing/nextrole/blob/main/README.md) · Defines who may do what and within which scope.

## Existing documentation

> This public documentation repository is based on the Framework specification. Implementation, release and operational readiness require separate review. The original Framework material and history are preserved.
>
> [Source specification](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextApproval/README.md) · [Planning and analysis](https://github.com/human-centered-computing/nextroadmap/tree/main/NextApproval)

> **Localization standard:** English is the canonical, default and fallback language; German, Turkish and Arabic are required selectable translations. Existing additional languages may be retained. See [HCC policy](https://github.com/human-centered-computing/.github/blob/main/POLICIES.md#10-multilingual-and-universal-design).

## Place in NextLife

![NextApproval: Records the authorized human decision. Decision bound to the revision.](assets/module-relationships.en.svg)

## Repository and module dependencies

- **Independent product repository:** [NextApproval](https://github.com/human-centered-computing/nextapproval)
- [Framework repository catalog](https://github.com/human-centered-computing/nextlife-framework/blob/main/README.md)

**Related modules and repositories (design references; not proof of runtime integration):**

- [NextID](https://github.com/human-centered-computing/nextid) · [Framework specification](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextID/README.md)
- [NextRole](https://github.com/human-centered-computing/nextrole) · [Framework specification](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextRole/README.md)
- [NextFlow](https://github.com/human-centered-computing/nextflow) · [Framework specification](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextFlow/README.md)
- [NextLog](https://github.com/human-centered-computing/nextlog) · [Framework specification](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextLog/README.md)

## Purpose

NextApproval is the NextLife application workspace for approval requests, decision steps, authorization, and approval history.

## Design and acceptance criteria (proposed)

Keep approval authority, decision rationale, scope and timestamps traceable. Approval does not replace independent verification or human accountability.

## Architecture

Application-specific configuration, interfaces, and integrations belong here. Shared open-source Core components should remain independently versioned and be referenced through the central [Core catalog](https://github.com/human-centered-computing/nextlife-framework/blob/main/Core/README.md), rather than copied into this module.

## Existing work

The personal NextLife repository contains an [existing NextApproval app workspace](https://github.com/muratdelen/NextLife/tree/main/apps/NextApproval). It is a reference for later assessment and migration; **its source code and configuration have not been copied here**. Review dependencies, licenses, privacy, and secrets before any migration.

**Status:** Documentation scaffold only; this repository does not yet contain the migrated application implementation.

## Human approval reports

[NextHuman → NextHumanAI](NextHuman/NextHumanAI/README.md) records authorized human decisions and references their verification evidence without exposing restricted records.
