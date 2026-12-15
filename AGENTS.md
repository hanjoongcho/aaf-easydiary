# AGENTS.md

Working rules for AI agents that read, change or document this repository — Claude, Codex, Copilot, Cursor, Gemini and any other assistant. It is the entry point that says **where each rule lives** rather than restating the rules themselves; `GEMINI.md` carries the same intent for Gemini.

## 1. The repository is the single source of truth

The Markdown documents committed in this repository are the **single source of truth (SSOT)** of the project. What the app is, how it is built and released, how the code is organised, what a contribution must follow and how the documentation is written are decided only in these files, which travel with the source.

| Repository document | What it is the source of |
| --- | --- |
| `README.md`, `README_ko.md` | English and Korean README: what the app is, features, previews, downloads, translation credits |
| `Contributing.md` | Contribution rules: `develop` as the pull-request target, the 13 locales, the version literals in `defaultConfig`, tests, bug reports |
| `GEMINI.md` | Coding rules: Compose first, Clean Architecture (Presentation/Domain/Data, no UseCase layer), Hilt, Room, naming, the pre-commit checklist |
| `.agents/skills/*/SKILL.md` | Per-task checklists: `android-code-refactor`, `clean-architecture-scaffold`, `compose-performance-reviewer`, `coroutines-flow-safety`, `flavor-build-verification`, `release-process`, `warning-code-refactor` |
| `docs/build-guide.en.md`, `docs/build-guide.ko.md` | Build guide in English and Korean: requirements, the four flavors and their symbol/icon scope, signing, the FOSS and GMS build commands, tests, CI, the Room schema workflow, troubleshooting |
| `docs/adr/*.md` | Architecture decision records, in English and Korean pairs; `docs/README.en.md` and `docs/README.ko.md` say how one is written |
| `docs/diagrams/` | Model ERD, data-layer and activity flow diagrams |
| `FAQs.md`, `FAQs_ko.md` | FAQ text, which the released app also reads from `master` through its `faq_url` strings |
| `Privacy.md`, `Privacy_ko.md` | Privacy policy |
| `THIRDPARTY.md`, `LICENSE` | Licenses |
| `AGENTS.md` | This file: the map of everything above |

## 2. The GitHub Wiki is a mirror, not the source

- The wiki (`aaf-easydiary.wiki`) is a separate git repository that only GitHub serves. It is not in a clone, in a release tarball or in an F-Droid checkout, so it never reaches someone reading the code offline.
- Read it as a reader-facing summary of the repository documents, and expect it to lag behind them.
- When a wiki page and a repository document disagree, the repository document wins and the wiki is corrected — not the other way round.
- Never record a project rule, an architecture decision or a contribution policy **only** on the wiki. Change the repository document first, in the same pull request as the code it applies to, and carry the change to the matching wiki page afterwards, or say in the pull request that the wiki still needs it.

## 3. Documentation rules

- `README.md` and `README_ko.md` are kept one-to-one. A change to one is made to the other in the same pull request, with the same sections, links and images in both.
- Link instead of copying. A rule has one home (the table in section 1) and other documents point at it; when a rule moves, update the pointer rather than leaving two versions behind.
- README files render in two places and must work in both: GitHub itself and GitHub Pages (Jekyll with kramdown, deployed by `.github/workflows/deploy-pages.yml` from `master`). Raw HTML that wraps Markdown, such as `<details>`, needs the `markdown="1"` attribute to be parsed by kramdown, with a blank line after `<summary>`. Kramdown also needs a blank line between a heading and a table. The Pages workflow rewrites the standalone `https://github.com/user-attachments/assets/...` lines into `<video>` tags in the working copy only, so keep those URLs on a line of their own.
- Text the user sees is not documentation: UI strings live in the 13 `strings.xml` files described in `Contributing.md`.

## 4. Before you open a pull request

1. Read the document that owns the area you are touching — `Contributing.md` for process, `GEMINI.md` and the matching `.agents/skills/*/SKILL.md` checklist for code, `docs/adr/` for architecture.
2. Open the pull request against `develop`; `master` holds the released sources and is updated by the maintainer at release time.
3. Add or change a user-facing string in all 13 locales in the same pull request, and leave `versionCode`/`versionName` alone unless the maintainer asked for a release bump.
4. When the change reverses or creates an architecture decision, record it in `docs/adr/` (English and Korean) and update the diagrams it affects.
5. When the change alters something a wiki page summarises, mirror it on the wiki or note it in the pull request; when it alters a document, check it renders on both GitHub and GitHub Pages.
