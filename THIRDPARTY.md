# License

This file lists the third-party components Easy Diary ships and the license each is distributed under. It is kept against `gradle/libs.versions.toml` and `app/build.gradle.kts`: when a dependency is added or removed, change this file in the same pull request, and re-check the list with `./gradlew app:dependencies --configuration releaseRuntimeClasspath`.

License names link to their full text.

## Application

### aaf-easydiary
- **License**: [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.html)
- **Copyright**: hanjoongcho
- **URL**: https://github.com/hanjoongcho/aaf-easydiary

### Simple-Commons
- **License**: [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.html)
- **URL**: https://github.com/SimpleMobileTools/Simple-Commons
- **Note**: No longer vendored as its own package. The helpers and widgets the app still uses were lifted into `me.blog.korn123.easydiary.*` (#359 4.2) and keep their Simple-Commons provenance, so this notice stays.

## Android & Jetpack

### AndroidX (Jetpack)
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: The Android Open Source Project
- **URL**: https://developer.android.com/jetpack/androidx
- **Artifacts**: appcompat, cardview, constraintlayout, biometric, viewpager2; lifecycle (livedata-ktx, viewmodel-ktx, runtime-ktx, viewmodel-compose, runtime-compose); activity-ktx, activity-compose; fragment-ktx, fragment-compose; preference-ktx; work-runtime-ktx; browser; core-splashscreen; credentials, credentials-play-services-auth; hilt-navigation-compose; test artifacts androidx.test.core/core-ktx, androidx.test.ext.junit/junit-ktx, runner, espresso-core

### Jetpack Compose
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: The Android Open Source Project
- **URL**: https://developer.android.com/jetpack/compose
- **Artifacts**: compose material3, material-icons-extended, runtime-livedata, foundation-layout, ui-tooling, ui-tooling-preview, ui-graphics, material3-window-size-class (BOM 1.12.1)

### Material Components for Android
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: The Android Open Source Project
- **URL**: https://github.com/material-components/material-components-android

### FlexboxLayout
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Google LLC
- **URL**: https://github.com/google/flexbox-layout

### Dagger Hilt
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: The Dagger Authors
- **URL**: https://dagger.dev/hilt

### Room
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: The Android Open Source Project
- **URL**: https://developer.android.com/jetpack/androidx/releases/room

### Kotlin standard library
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: JetBrains s.r.o.
- **URL**: https://github.com/JetBrains/kotlin

## Google

### Google Play services and Google API Client
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Google LLC
- **URL**: https://developers.google.com/android/guides/overview
- **Artifacts**: play-services-review, play-services-review-ktx, google-api-client-android, google-api-services-drive, google-api-services-calendar, google-http-client-gson, com.google.android.libraries.identity.googleid:googleid
- **Terms**: Use of these services is also subject to the [Google APIs Terms of Service](https://developers.google.com/terms).

### Gson
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Google LLC
- **URL**: https://github.com/google/gson

### Guava
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Google LLC
- **URL**: https://github.com/google/guava
- **Note**: Not declared directly; it arrives through google-http-client in the `gmsProd`, `gmsDev` and `lab` builds.

### glide
- **License**: BSD 3-Clause style (Google) for the library itself, plus the parts below
- **Copyright**: 2014 Google, Inc. All rights reserved.
- **URL**: https://github.com/bumptech/glide
- **Parts**:
  - disklrucache — © 2012 Jake Wharton, © 2011 The Android Open Source Project — [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
  - gif_decoder — © 2013 Xcellent Creations, Inc. — MIT License
  - gif_encoder (AnimatedGifEncoder, LZWEncoder) — no copyright asserted; the Unisys LZW patent notice applies
  - NeuQuant.java — © 1994 Anthony Dekker — free and unrestricted use, copyright notice must remain intact

## Libraries

### Kizitonwose Calendar
- **License**: [MIT License](https://opensource.org/license/mit)
- **Copyright**: Kizito Nwose (2019)
- **URL**: https://github.com/kizitonwose/Calendar

### dotsindicator
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **URL**: https://github.com/tommybuonomo/dotsindicator

### Retrofit
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Square, Inc.
- **URL**: https://github.com/square/retrofit
- **Artifacts**: retrofit, converter-gson, converter-scalars (`lab` flavor only, `labImplementation`)
- **Note**: Declared for the remote data source scaffolding; the repositories currently use the local Room source only.

### Landscapist
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **URL**: https://github.com/skydoves/landscapist

### Markwon
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Dimitry Ivanov (legal@noties.io), 2019
- **URL**: https://github.com/noties/Markwon

### Zip4j
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **Copyright**: Srikanth Reddy Lingala (2010)
- **URL**: https://github.com/srikanth-lingala/zip4j

### BannerViewPager
- **License**: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
- **URL**: https://github.com/zhpanvip/BannerViewPager

## Icons

### Icon Packs (Flaticon)
Each pack is licensed under the license shown; versions are the Easy Diary release it has been used since.

- **international-flags** — Freepik · [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/) · https://www.flaticon.com/packs/international-flags · 1.4.88+
- **linear-color-emoticons** — Freepik · [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/) · https://www.flaticon.com/packs/linear-color-emoticons · 1.4.76+
- **food-and-drink-9** — Twitter · [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/) · https://www.flaticon.com/packs/food-and-drink-9 · 1.4.76+
- **landscapes-collection** — Freepik · [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/) · https://www.flaticon.com/packs/landscapes-collection · 1.4.76+
- **emoji-17** — Freepik · [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/) · https://www.flaticon.com/packs/emoji-17 · 1.4.76+
- **daily-routine-objects-actions-3** — Freepik · [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/) · https://www.flaticon.com/packs/daily-routine-objects-actions-3 · 1.4.76+
- **weather-set-2** — Smashicons · [Flaticon Basic License](https://www.flaticon.com/legal) (free with attribution: "designed by Smashicons from Flaticon") · https://www.flaticon.com/packs/weather-set-2 · 1.3.3+

### Icons from Flaticon
Icons made by the authors below are from [www.flaticon.com](https://www.flaticon.com/) and licensed under [CC 3.0 BY](http://creativecommons.org/licenses/by/3.0/).

- [Freepik](https://www.freepik.com/) · [monkik](https://www.flaticon.com/authors/monkik) · [Flat Icons](https://www.flaticon.com/authors/flat-icons) · [Vectors Market](https://www.flaticon.com/authors/vectors-market)
- [Smashicons](https://www.flaticon.com/authors/smashicons) · [Pause08](https://www.flaticon.com/authors/pause08) · [Nikita Golubev](https://www.flaticon.com/authors/nikita-golubev) · [photo3idea_studio](https://www.flaticon.com/authors/photo3idea-studio)
- [wanicon](https://www.flaticon.com/authors/wanicon) · [Skyclick](https://www.flaticon.com/authors/skyclick) · [Pixel perfect](https://www.flaticon.com/authors/pixel-perfect) · [Good Ware](https://www.flaticon.com/authors/good-ware)
- [surang](https://www.flaticon.com/authors/surang) · [itim2101](https://www.flaticon.com/authors/itim2101) · [pongsakornRed](https://www.flaticon.com/authors/pongsakornred) · [Roundicons](https://www.flaticon.com/authors/roundicons) · [prettycons](https://www.flaticon.com/authors/prettycons)

### Icons: etc.
- **iconsdb** — [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) · http://www.iconsdb.com/
- **icons8** — [CC BY-ND 3.0](https://creativecommons.org/licenses/by-nd/3.0/) · https://icons8.com/ · link back to icons8.com required, no derivatives
- **glyphs.bulb9** — free to use, no attribution required · http://glyphs.bulb9.com/
- **useiconic** — [MIT License](https://opensource.org/license/mit) · https://useiconic.com/open/
- **wpzoom** — [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) · http://www.wpzoom.com/ · link to wpzoom.com required
- **puppetscientists** — [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) · http://puppetscientists.com/#icons

## Fonts & Images

### nanum fonts
- **License**: [SIL Open Font License 1.1](https://openfontlicense.org/) (FAQ: http://scripts.sil.org/OFL)
- **Copyright**: © 2010 NAVER Corporation (http://www.nhncorp.com)
- **Reserved Font Names**: Nanum, Naver Nanum, NanumGothic, Naver NanumGothic, NanumMyeongjo, Naver NanumMyeongjo, NanumBrush, Naver NanumBrush, NanumPen, Naver NanumPen, Naver NanumGothicEco, NanumGothicEco, Naver NanumMyeongjoEco, NanumMyeongjoEco, Naver NanumGothicLight, NanumGothicLight, NanumBarunGothic, Naver NanumBarunGothic
- **URL**: http://hangeul.naver.com/2016/nanum

### circle fonts
- **License**: 동그라미재단 무료 서체 (지적재산권은 동그라미재단에 있음)
- **Terms**: 개인·기업 사용자를 포함한 모든 사용자에게 무료로 제공되며 자유롭게 수정·재배포할 수 있음. 글꼴 자체를 유료로 판매하는 것은 금지. 출처 표기 권장(예: "이 페이지에는 동그라미재단에서 제공한 동그라미재단서체가 적용되어 있습니다.")
- **URL**: http://www.thecircle.or.kr

### opensans fonts
- **License**: [Apache License 2.0](https://www.fontsquirrel.com/license/open-sans)
- **URL**: https://www.fontsquirrel.com/fonts/open-sans

### Background images
- [london-street-buildings-city-cars-1256026](https://pixabay.com/illustrations/london-street-buildings-city-cars-1256026/) — Pixabay
- [travel-road-trip-van-mountain-4514822](https://pixabay.com/vectors/travel-road-trip-van-mountain-4514822/) — Pixabay
- Image by [Clker-Free-Vector-Images](https://pixabay.com/users/clker-free-vector-images-3736/) from [Pixabay](https://pixabay.com/)
