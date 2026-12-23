# Application Information

**English** · [한국어](application-information.ko.md)

**Settings → Application Information** is the last page of [Settings](README.en.md) — seventh in the Google Play / GitHub build (GMS) and sixth in the F-Droid build (FOSS). Its six cards do not change a setting; they open the store page, the share sheet, the app's documents and the release notes. The only hidden control is the long-press on **Open Source Licenses**.

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [Settings](README.en.md), [FAQ](../../faq/faq_en.md).

## Contents

- [At a glance](#at-a-glance)
- [Rate App](#rate-app)
- [Invite friends](#invite-friends)
- [FAQs](#faqs)
- [Privacy Policy](#privacy-policy)
- [Release Notes](#release-notes)
- [Open Source Licenses](#open-source-licenses)

## At a glance

| Card | The card shows | Tapping opens |
| --- | --- | --- |
| **Rate App** | The app version, e.g. `v1.4.363.202612220_gms_release (363)` | The store listing — Google Play in the GMS build, the F-Droid page in the F-Droid build |
| **Invite friends** | *Share the Easy Diary application with your friends.* | The Android share sheet with a short message and the store link |
| **FAQs** | *You can check frequently asked questions and answers.* | The Easy Diary FAQ document |
| **Privacy Policy** | *Easy Diary Privacy Policy.* | The Easy Diary privacy policy |
| **Release Notes** | *Check for new features by release version.* | The release notes dialog — what is new in each version |
| **Open Source Licenses** | *Open source software notices* | The open-source notices (`THIRDPARTY.md`); long-press toggles the debug console |

## Rate App

The card's description is the build you are running, in the form `v<version name>_<flavor>_<build type> (<version code>)` — for example `v1.4.363.202612220_gms_release (363)`.

Tapping the card opens the store listing for Easy Diary:

* **GMS build** — the Google Play app (the web listing if the Play Store app is missing).
* **F-Droid build** — `https://f-droid.org/packages/me.blog.korn123.easydiary/` in the browser.

The card opens the listing only; the Play review dialog itself is controlled by **Google Play In-App Review** in [Basic Settings](basic-settings.en.md).

## Invite friends

Tapping the card opens the Android share sheet (chooser title **Invite via**) with the app name as the subject and a short message holding the store link for the build you are using:

* English — `Hey, come check out Easy Diary at <store link>`
* Korean — `이봐요, <store link>에서 이지 다이어리을(를) 확인해보세요`

Everything you pick in the share sheet receives that message; the app sends nothing by itself.

## FAQs

Opens the FAQ document in the app's Markdown viewer, read online from the repository. The document follows the app language: [docs/faq/faq_en.md](../../faq/faq_en.md) for English, [docs/faq/faq_ko.md](../../faq/faq_ko.md) for Korean, [docs/faq/faq_zh_rcn.md](../../faq/faq_zh_rcn.md) for Simplified Chinese; every other language opens the English document.

## Privacy Policy

Opens the Easy Diary privacy policy in the app's Markdown viewer, read online from the repository: [PRIVACY_ko.md](../../../PRIVACY_ko.md) in Korean and [PRIVACY.md](../../../PRIVACY.md) in every other language.

## Release Notes

Opens the in-app **What's new** dialog — the same dialog the app shows after an update. It lists the bigger changes by release version, newest first (starting at v1.4.363 in the current code), with the note *only the bigger updates are listed here, there are always some smaller improvements too*.

## Open Source Licenses

Opens the open-source notices, `THIRDPARTY.md`, in the app's Markdown viewer.

**Long-press** on this card switches the debug console on or off: the app shows `Debug console is enabled.` or `Debug console is disabled.` and switches its launcher icon to the debug launcher (or back). Nothing else on the page changes.

---

**[한국어로 보기 →](application-information.ko.md)**
