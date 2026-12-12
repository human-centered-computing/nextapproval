[English](README.md) · [Türkçe](README.tr.md) · [Deutsch](README.de.md) · [العربية](README.ar.md) · [Kurmancî](README.ku.md) · [Español](README.es.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md)

# NextApproval

[Ablauf und Algorithmus (Englisch)](docs/WORKFLOW.md)

**NextLife-Modul.**

![NextApproval: Erfasst die befugte menschliche Entscheidung](assets/module-cover.webp)

## Rolle in NextLife

Dokumentiert die Entscheidung der befugten Person zur geprüften Projektfassung.

### Umfang und Schutzmaßnahmen

Die Freigabe gilt für die geprüfte Fassung. Eine ersetzte oder fehlende Freigabe erlaubt kein Weiterarbeiten.

## Zugehörige Module

- [NextResult](https://github.com/human-centered-computing/nextresult/blob/main/README.de.md) · Bewertet anhand von Rückmeldungen und weiteren Nachweisen, welchen Nutzen und welche Schäden Menschen erfahren.
- [NextAI](https://github.com/human-centered-computing/nextai/blob/main/README.de.md) · Gemeinsame Infrastruktur für Modelle und Werkzeuge. Sie prüft vor einer Handlung die Berechtigung und die erforderliche Freigabe.
- [NextCouncil](https://github.com/human-centered-computing/nextcouncil/blob/main/README.de.md) · Befugte Menschen legen ethische Regeln fest und entscheiden im Rahmen ihres Mandats über Projektfreigaben. NextApproval dokumentiert die Entscheidungen.
- [NextRole](https://github.com/human-centered-computing/nextrole/blob/main/README.de.md) · Legt fest, wer welche Handlungen in welchem Rahmen ausführen darf.

## Vorhandene Dokumentation

> Dieses öffentliche Dokumentations-Repository basiert auf der Framework-Spezifikation. Implementierung, Veröffentlichung und Betriebsreife erfordern eine gesonderte Prüfung. Originalmaterial und Historie bleiben im Framework erhalten.
>
> [Quellspezifikation](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextApproval/README.de.md) · [Planung und Analyse](https://github.com/human-centered-computing/nextroadmap/tree/main/NextApproval)

> **Lokalisierungsstandard:** Englisch ist die maßgebliche Standard- und Ausweichsprache; Deutsch, Türkisch und Arabisch sind obligatorische auswählbare Übersetzungen. Bestehende zusätzliche Sprachen können beibehalten werden. Siehe [HCC-Richtlinie](https://github.com/human-centered-computing/.github/blob/main/POLICIES.md#10-multilingual-and-universal-design).

## Rolle in NextLife

![NextApproval: Erfasst die befugte menschliche Entscheidung. Entscheidung zur Revision.](assets/module-relationships.de.svg)

## Repository und Modulabhängigkeiten

- **Eigenständiges Produkt-Repository:** [NextApproval](https://github.com/human-centered-computing/nextapproval)
- [Framework-Repository-Katalog](https://github.com/human-centered-computing/nextlife-framework/blob/main/README.de.md)

**Verbundene Module und Repositories (Entwurfsreferenzen, kein Nachweis laufender Integrationen):**

- [NextID](https://github.com/human-centered-computing/nextid) · [Framework-Spezifikation](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextID/README.de.md)
- [NextRole](https://github.com/human-centered-computing/nextrole) · [Framework-Spezifikation](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextRole/README.de.md)
- [NextFlow](https://github.com/human-centered-computing/nextflow) · [Framework-Spezifikation](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextFlow/README.de.md)
- [NextLog](https://github.com/human-centered-computing/nextlog) · [Framework-Spezifikation](https://github.com/human-centered-computing/nextlife-framework/blob/main/NextLog/README.de.md)

## Zweck

NextApproval ist der NextLife-Anwendungsarbeitsbereich für Genehmigungsanträge, Entscheidungsschritte, Autorisierung und Genehmigungsverlauf.

## Entwurfs- und Abnahmekriterien (vorgeschlagen)

Genehmigungsbefugnis, Entscheidungsbegründung, Geltungsbereich und Zeitstempel müssen nachvollziehbar sein. Eine Genehmigung ersetzt weder unabhängige Prüfung noch menschliche Verantwortung.

## Architektur

Anwendungsspezifische Konfiguration, Schnittstellen und Integrationen gehören hierher. Gemeinsame Open-Source-Core-Komponenten bleiben unabhängig versioniert und werden über den zentralen [Core-Katalog](https://github.com/human-centered-computing/nextlife-framework/blob/main/Core/README.md) referenziert, statt in dieses Modul kopiert zu werden.

## Bestehende Arbeiten

Das persönliche NextLife-Repository enthält einen [bestehenden NextApproval-Anwendungsarbeitsbereich](https://github.com/muratdelen/NextLife/tree/main/apps/NextApproval). Er dient als Referenz für spätere Bewertung und Migration; **sein Quellcode und seine Konfiguration wurden noch nicht hierher kopiert**. Prüfen Sie Abhängigkeiten, Lizenzen, Datenschutz und Geheimnisse vor jeder Migration.

**Status:** Nur Dokumentationsgerüst; dieses Repository enthält noch keine migrierte Anwendungsimplementierung.
