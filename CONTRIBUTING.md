# Contributor's guide

# Contributing Guide for Easy Diary

Welcome to the contributor's guide for Easy Diary open source software. If this document is open purposely by you, then you are interested in contributing to the Easy Diary project, and that's really amazing! 
The developer welcomes all contributions ranging from use-cases, documentation, code, patches, bug reports, feature requests, etc. Contributions are not restricted to programmers only, therefore, you do not need to be a programmer to share your views about the project.
Feel free to post suggestions, bugs & crashes, comments on a code in the project, or just anything that isn't as smooth as it should be as an issue on Github. 
If you're feeling adventurous, you're more than welcome to fork Easy Diary repository and submit pull requests either to implement a new feature, fix a bug, or clean up the code. 

---

### Submitting Feature Requests

If you wish to make contributions with respect to feature requests, please check the issue tracker to ascertain if the feature hasn't already been requested before by another user. If the feature has already been requested, but it is a closed issue that hasn't been marked as "won't fix", feel free to reopen the issue or create yours. 
To request a new feature you should [open an issue](https://github.com/hanjoongcho/aaf-easydiary/issues/new).

In order to help the developer understand the feature request;
- Title of the issue should be explicit, giving insight into the content of the issue.
- The area of the project where your feature would be applied or implemented should be properly stated. Add screenshots of mockup if possible.
- It would be great if a detailed use case is included in your request.

When submitting a feature request, please make a single issue for each feature request (i.e. don't submit an issue that contains a list of features). Such issues are hard to keep track of and often get lost.  

---

## Code Contribution

Do you have ideas of some new cool functionalities, a bug fix or other code you wish to contribute? This is the perfect section to guide you on that path.

### Before you build

The `foss` and `gmsDev` flavors build from a clean clone: `./gradlew assembleFossDebug` and `./gradlew assembleGmsDevDebug`. Their `keys.xml`, their symbol sets and their icons — including the fifteen 2D flat vector weather symbols shared from `app/src/weatherCommon/res` — are committed. The `gmsProd` and `lab` flavors cannot be built from the public sources alone: `.gitignore` excludes `app/src/gmsProd/res/values/keys.xml` and the `app/src/gmsProd/res/drawable/ic_*` symbol and PNG assets, which the maintainer keeps private. The required JDK, Android SDK and Gradle versions and the full flavor table are in the [Build Guide](docs/build-guide.en.md).

### Code Quality

When submitting code it is preferred to ensure the code quality is up to par (or better) than the existing one, and that the tests pass: `./gradlew test` runs the unit tests in `app/src/test`, and `./gradlew connectedAndroidTest` runs `app/src/androidTest` on a device or emulator.

### Tests
Wherever possible please include tests, especially if your change implements or impacts a library routine. Even the slightest change can have a ripple effect of chaos.

`StringTranslationTest` compares every locale's `strings.xml` and fails when one of them lacks a key another has, so run it after touching a string resource.

For code contributions that will lead to huge operational changes, please first discuss the changes you wish to make via issue, email, or any other method before making a change. <hr>

## Branches and releases

* Open pull requests against the **`develop`** branch. `develop` is where the next release is prepared; `master` holds the released sources and is updated by the maintainer at release time.
* The version number lives in `app/build.gradle.kts` (`versionCode` and `versionName` in `defaultConfig`). They are written as literals there so F-Droid's `checkupdates` can read them. Do not raise them in a pull request unless the maintainer asks; they are set with the release.
* `versionName` follows `{major}.{minor}.{versionCode}.{yyyyMMdd}{n}` — today `1.4.{versionCode}.{yyyyMMdd}{n}`. Each field means:
  * **`major`** (`1` → `2`): a generation-level overhaul (a full architecture or UI redesign, a shift to cloud/account-centric use) or a breaking change after which existing user data or backups cannot be migrated forward.
  * **`minor`** (`4` → `5`): a major user-visible milestone — raising `minSdk` (dropping older OS versions), replacing the storage or backup engine (such as the Realm → Room transition), or a large-scale UX redesign of the core screens or editor. Routine features, bug fixes, refactoring, CI and documentation changes do not bump `minor`.
  * **`versionCode`**: increases by `+1` on every release and is **never reset** when `major` or `minor` changes (Google Play, `Release(id)` and F-Droid `changelogs/<versionCode>.txt` depend on it).
  * **`{yyyyMMdd}{n}`**: the release date plus the **release sequence number for that date, starting at 0** — `0` for the first release of the day, `1` for the second, and so on. For example, a second release on the same day moves `1.4.365.202612290` to `1.4.366.202612291`.
* `1.4` has been kept since `1.4.6` (2018-01-09) as a matter of convention and stays as-is until the next qualifying milestone.
* The release notes are kept in the `release_{versionCode}` strings, `app/src/main/assets/RELEASE_{en,ko,ja}.txt`, `EasyDiaryActivity.checkWhatsNewDialog()` and the F-Droid changelogs under `fastlane/metadata/android/`, and are written together with the release.
* The step-by-step release checklist — the notice issue, the release notes in every locale, the version bump, the `develop` → `master` merge, the tag, the GitHub Release and the F-Droid check — is [`.agents/skills/release-process/SKILL.md`](.agents/skills/release-process/SKILL.md) (written in Korean).

### Notice issue: `[Notice] Upcoming changes in v<version>`

Every release has one pinned notice issue, titled `[Notice] Upcoming changes in v<version>`. Its number changes with every release, so find it by title (`gh issue list --search "Upcoming changes in:title" --state all`). It collects the changes merged into `develop` for the next release, and the release notes are chosen from it.

* **Add a change only after its pull request is merged into `develop`.** An open pull request may still change or never land.
* **Add only what a user can notice.** Internal refactors (such as the `#359` library replacements), CI, documentation and the dev console samples stay out.
* **Keep each item to one or two sentences and the pull request link.** Say what changed for the user, not the whole history of the pull request. The issue is not a changelog: it holds only as much as a reader needs to know what is different in the new version.
* **Choose at most seven items from the issue for the release notes**, within the 420-character target and the 500-character hard limit described below. A change the notice issue does not carry — a regression fix with no new user-facing behaviour, for example — does not go into the notes either.

### F-Droid "What's New" changelogs

F-Droid only shows release notes for a version when the app's own sources carry them, so every release also writes `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`.

* The file name is the released APK's `versionCode`, literally and without padding (`360.txt`, then `361.txt`). It must match the `versionCode` in `app/build.gradle.kts`.
* Each file is at most **500 characters** — `fdroidserver` truncates anything longer — so keep one short line per item.
* The 500-character cap is a hard limit, not a target. Write both the `release_{versionCode}` string (header line included) and the changelog file to **420 characters or less**. That leaves room for bullets, line breaks and language tags in the Google Play Console "What's New" field and a safety margin before F-Droid's cut-off; do not let a note creep into the 490s. The v1.4.361 notes reached en 495, fr 497 and es 494 characters and the last line had to be dropped by hand in the console.
* The text is the locale's `release_{versionCode}` string with the `v{versionName} / yyyy.MM.dd` header line left out (the client already shows the version name and date), its `\n` escapes turned into real line breaks and its `\'` escapes turned into `'`.
* One directory per F-Droid locale. `en-US` is F-Droid's fallback language and carries the English note; the others are `ko-KR`, `ja-JP`, `de-DE`, `es-ES`, `fr-FR`, `hi-IN`, `it-IT`, `ru-RU`, `zh-CN` and `zh-TW`. `values`, `values-en` and `values-sat` are all English, so all three feed `en-US`.
* The file for a version belongs to the commit that version is tagged from — that is, to the release pull request, next to the strings and the `assets` notes. F-Droid reads the app's metadata from the newest release it knows, so a changelog committed after its own release tag reaches F-Droid clients only once a later release is built.
* The store listing is separate and is not written per release: `metadata/en-US/` carries `title.txt`, `short_description.txt`, `full_description.txt` and `images/`, which F-Droid uses because `fdroiddata`'s `me.blog.korn123.easydiary.yml` sets no `Summary` or `Description` of its own. Change those together with the app description.

## UI strings and the 13 locales

Text the user sees lives in `app/src/main/res/values*/strings.xml`. There are 13 locales: `values` (the default, English), `values-en`, `values-de`, `values-es`, `values-fr`, `values-hi`, `values-it`, `values-ja`, `values-ko`, `values-ru`, `values-sat`, `values-zh-rCN` and `values-zh-rTW`.

When you add or change a string, change all 13 files in the same pull request. A key that only some locales carry shows up untranslated to the rest of the users, and `StringTranslationTest` reports it.

## Code rules and architecture

* `GEMINI.md` holds the coding rules an AI agent follows in this repository (Compose first, Hilt, Room, naming).
* `.agents/skills/*/SKILL.md` holds the review checklists (refactoring, flavor build verification, Compose performance, coroutine safety, the release process).
* `docs/adr/` records architecture decisions and `docs/adr/README.en.md` explains how they are written.

## Bug & Crash Reports

Did you encounter an error which ultimately led to a crash while using Easy Diary? Let the developer know about it by creating a new issue. 

Filing a great bug report helps the developer pinpoint the cause of the bug and effectively work on a fix.

### Steps on how to file a great bug report.

Before filing a bug report,
- Ensure you're running the latest version of the software
- Confirm if it's actually a bug and not an error caused by a plugin on your system. Test with other systems to verify
- If the same issue persists after testing on other devices then it is indeed a bug. 

---

- Check the issue tracker if the bug hasn't been reported by other users. If it has been reported before it is likely to be in [opened issues](https://github.com/hanjoongcho/aaf-easydiary/issues). Also, check closed issues too.

The most important aspect of a bug report is the details. The more concise the details, the easier it'll be for the developer or someone else to tackle the bug.

- Title of the issue should give the developer insight about what the report is all about. 
- A brief explanation of the behaviour you expected the software to perform.
- The actual behaviour of the software when you experienced the bug.
- Steps to reproduce the bug coupled with screenshots and videos if possible.
- Test environment which is details of the Device, Operating system, Software version.

## Documentation

This is the creation of vital documents which a necessary for a software. Documentation also deals with written content creation. If you are copywriter this contribution category is for you. 
For better implementation, ensure to create the document with markdown text styling.
Rename the file with respect to content and add ```.md``` at the end so markdown is effective.
Send a pull request after the document is created.

## Creating a pull request

Here's a detailed content on how to [Create a pull request](https://help.github.com/articles/creating-a-pull-request)

Simply put, the way to create a Pull request is first to; 

1. Fork the repository of the project which in this case is [Easy Diary](https://github.com/hanjoongcho/aaf-easydiary)
2. Commit modifications and changes to your fork
3. Send a [pull request](https://help.github.com/articles/creating-a-pull-request) to the original repository you forked your repository from in step 1, with `develop` as the base branch

## Contact

For further inquiries, you can contact the developer via email. Send an email to hanjoongcho@gmail.com. The developer can also be contacted by opening an issue on the repository.

You can also check out the developer's profile [here](https://github.com/hanjoongcho).

## License

Easy Diary is released under the [GNU General Public License v3.0](LICENSE). By contributing you agree that your contribution is licensed under the same terms.
