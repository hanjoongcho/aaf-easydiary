# AGENTS.md

Working rules for AI agents that read, change or document this repository — Claude, Codex, Copilot, Cursor, Gemini and any other assistant. It is the entry point that says **where each rule lives** rather than restating the rules themselves; `GEMINI.md` carries the same intent for Gemini.

## 1. The repository is the single source of truth

The Markdown documents committed in this repository are the **single source of truth (SSOT)** of the project. What the app is, how it is built and released, how the code is organised, what a contribution must follow and how the documentation is written are decided only in these files, which travel with the source.

Those documents sit on two levels, and only the first one is the source:

- **SSOT — the canonical documents (1.1).** The project Markdown files in the repository root and under `docs/`. A rule, a version, a path or a decision is defined here and nowhere else.
- **Derived and guidance documents (1.2).** `AGENTS.md`, `GEMINI.md`, `.agents/skills/*/SKILL.md` and the GitHub Wiki. They keep to the SSOT and cite or link it wherever they need one of its rules or values, and they may freely define what it leaves open — how a task is carried out, checklists, working methods — as long as that does not contradict it. They never become the place where a fact owned by the SSOT is decided: when the two disagree, the SSOT is right and the guidance document is corrected.

`AGENTS.md` and `GEMINI.md` lie in the root but are guidance, not source. What they carry is where a rule lives and how to follow it, and they point at the SSOT for the rule itself.

### 1.1 SSOT documents

| Repository document | What it is the source of |
| --- | --- |
| `README.md`, `README_ko.md` | English and Korean README: what the app is, features, previews, downloads, translation credits |
| `CONTRIBUTING.md` | Contribution rules: `develop` as the pull-request target, the 13 locales, the version literals in `defaultConfig`, tests, bug reports |
| `docs/build-guide.en.md`, `docs/build-guide.ko.md` | Build guide in English and Korean: requirements, the four flavors and their symbol/icon scope, signing, the FOSS and GMS build commands, tests, CI, the Room schema workflow, troubleshooting |
| `docs/developer-commands.en.md`, `docs/developer-commands.ko.md` | Frequently used developer commands in English and Korean: build and flavor tasks, unit and instrumentation test commands, R8 configuration analysis, ADB and wireless debugging, release string helpers |
| `docs/architecture.en.md`, `docs/architecture.ko.md` | Architecture and Compose component overview in English and Korean: source sets and flavors, package structure, Jetpack Compose components, XML and Compose hybrid status |
| `docs/ui/inner-card-policy.en.md`, `docs/ui/inner-card-policy.ko.md` | Inner card and chip UI policy in English and Korean: flat 6% primary tint (Dark preset textColor fallback), no elevation, 8dp corner, 1dp 18% border and clipped ripple only on clickable inner cards, agreed exceptions, XML `card_dashboard_inner_tint` / `dashboardInnerCardBorder` rules, applied components |
| `docs/ui/font-size-policy.en.md`, `docs/ui/font-size-policy.ko.md` | Font size policy in English and Korean: the global `settingFontSizeSp` sp setting (10–35 sp in 0.5 sp steps, 15 sp first launch) that follows the system font scale (XML `TypedValue.COMPLEX_UNIT_SP`, Compose `TextUnitType.Sp`), lazy migration from the legacy `font_size` px key with sp/px backup and restore compatibility, XML `Context.initTextSize` rules with skipped ids, Compose `SimpleText` and immediate updates, the five shared relative ratios (`FONT_SIZE_RATIO_XS` 75%, `S` 85%, `M` 100%, `L` 115%, `XL` 130%) applied through `app:fontSizeRatio` in XML and `fontSize × FONT_SIZE_RATIO_*` in Compose (chips, symbol tabs, toolbars, D-Day, tree, streak and chart scales) plus the postcard offset exception, fixed Compose and XML sizes, widget and export sizes, Markwon heading and code sizing |
| `docs/ui/feedback-policy.en.md`, `docs/ui/feedback-policy.ko.md` | Feedback notification policy in English and Korean: the `makeToast` standard helper (`applicationContext` based, main-thread safe, survives a finishing screen), Toast vs Snackbar selection, background operations with no toast (draft autosave and the like), the 13-locale short completion wording rule, and the applied save, edit and delete sites |
| `docs/image-processing.en.md`, `docs/image-processing.ko.md` | Image processing rules in English and Korean: custom symbol crop and saved size (512), attached diary photo attach-time downsampling and editor viewer crop (자유 · 1:1 · 4:3 · 16:9) with 90° rotation, EXIF orientation, PNG/JPEG/GIF format rules, non-destructive crop output |
| `docs/android-version-history.en.md`, `docs/android-version-history.ko.md` | Android version history and Easy Diary compatibility in English and Korean: current minSdk/targetSdk and their history, the Android 1.0–17 API table, API-level branches with source paths |
| `docs/adr/*.md` | Architecture decision records, in English and Korean pairs; `docs/adr/README.en.md` and `docs/adr/README.ko.md` say how one is written |
| `docs/diagrams/` | Model ERD, data-layer and activity flow diagrams |
| `docs/faq/faq_en.md`, `docs/faq/faq_ko.md`, `docs/faq/faq_zh_rcn.md` | FAQ text in English, Korean and Simplified Chinese, which the released app reads from `master` through its `faq_url` strings |
| `docs/manual/settings/*.md` | Settings manual in English and Korean pairs: `README.en.md` and `README.ko.md` for the Settings overview, then one page per Settings page — `basic-settings`, `font-settings`, `lock-settings`, `backup-and-restore-gms`, `backup-and-restore-device`, `schedule-settings` and `application-information`; the Settings pages of the GitHub Wiki mirror these documents |
| `FAQs.md`, `FAQs_ko.md`, `FAQs_zh_rcn.md` | A legacy mirror of the same FAQ, kept at the repository root for the app versions up to v1.4.360 whose `faq_url` still points there; nothing is decided here that `docs/faq/` does not say |
| `PRIVACY.md`, `PRIVACY_ko.md` | Privacy policy |
| `THIRDPARTY.md`, `LICENSE` | Licenses, including the attribution terms of the third-party icon packs |

### 1.2 Derived and guidance documents

| Document | What it does |
| --- | --- |
| `AGENTS.md` | This file: the map of where each rule lives, and the order to follow before opening a pull request (section 4) |
| `GEMINI.md` | Working rules for an agent that writes code — Compose first, Clean Architecture (Presentation/Domain/Data, no UseCase layer), Hilt, Room, naming, the pre-commit checklist — following the SSOT for the architecture decisions `docs/adr/` records and for the process `CONTRIBUTING.md` sets |
| `.agents/skills/*/SKILL.md` | Per-task checklists: `android-code-refactor`, `clean-architecture-scaffold`, `compose-performance-reviewer`, `coroutines-flow-safety`, `flavor-build-verification`, `release-process`, `warning-code-refactor` |
| GitHub Wiki | A reader-facing mirror of the SSOT documents, kept behind them (section 2) |

## 2. The GitHub Wiki is a mirror, not the source

- The wiki (`aaf-easydiary.wiki`) is a separate git repository that only GitHub serves. It is not in a clone, in a release tarball or in an F-Droid checkout, so it never reaches someone reading the code offline.
- Read it as a reader-facing summary of the repository documents, and expect it to lag behind them.
- When a wiki page and a repository document disagree, the repository document wins and the wiki is corrected — not the other way round.
- Never record a project rule, an architecture decision or a contribution policy **only** on the wiki. Change the repository document first, in the same pull request as the code it applies to, and carry the change to the matching wiki page afterwards, or say in the pull request that the wiki still needs it.

## 3. Documentation rules

- `README.md` and `README_ko.md` are kept one-to-one. A change to one is made to the other in the same pull request, with the same sections, links and images in both.
- Link instead of copying. A rule has one home (the table in section 1) and other documents point at it; when a rule moves, update the pointer rather than leaving two versions behind.
- README files render in two places and must work in both: GitHub itself and GitHub Pages (Jekyll with kramdown, deployed by `.github/workflows/deploy-pages.yml` from `master`). Raw HTML that wraps Markdown, such as `<details>`, needs the `markdown="1"` attribute to be parsed by kramdown, with a blank line after `<summary>`. Kramdown also needs a blank line between a heading and a table. The Pages workflow rewrites the standalone `https://github.com/user-attachments/assets/...` lines into `<video>` tags in the working copy only, so keep those URLs on a line of their own.
- Text the user sees is not documentation: UI strings live in the 13 `strings.xml` files described in `CONTRIBUTING.md`.

## 4. Before you open a pull request

1. Read the document that owns the area you are touching — `CONTRIBUTING.md` for process, `GEMINI.md` and the matching `.agents/skills/*/SKILL.md` checklist for code, `docs/adr/` for architecture.
2. Open the pull request against `develop`; `master` holds the released sources and is updated by the maintainer at release time.
3. Add or change a user-facing string in all 13 locales in the same pull request, and leave `versionCode`/`versionName` alone unless the maintainer asked for a release bump.
4. When the change reverses or creates an architecture decision, record it in `docs/adr/` (English and Korean) and update the diagrams it affects.
5. When the change alters something a wiki page summarises, mirror it on the wiki or note it in the pull request; when it alters a document, check it renders on both GitHub and GitHub Pages.
