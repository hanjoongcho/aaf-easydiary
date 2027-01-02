**한국어** | [English](README.md) | [위키](https://github.com/hanjoongcho/aaf-easydiary/wiki)

# Easy Diary

[![Awesome](https://raw.githubusercontent.com/sindresorhus/awesome/main/media/badge.svg)](https://github.com/unicodeveloper/awesome-opensource-apps)
[![Awesome Kotlin Badge](https://kotlin.link/awesome-kotlin.svg)](https://github.com/KotlinBy/awesome-kotlin)
[![GitHub Release](https://img.shields.io/github/v/release/hanjoongcho/aaf-easydiary?label=release)](https://github.com/hanjoongcho/aaf-easydiary/releases/latest)
[![License][licensesvg]][LICENSE]
[![Wiki](https://img.shields.io/badge/docs-wiki-blue)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Home-(%ED%95%9C%EA%B5%AD%EC%96%B4))

<img src="screenshots/ic_launcher.png" width="96" alt="Easy Diary 앱 아이콘">

**하루하루를 소박하게, 오롯이 내 것으로.** Easy Diary는 최고의 사용자 경험을 위해 최적화된 다이어리 애플리케이션입니다. 무료에 광고 없음, GPL-3.0 오픈소스이고 2017년부터 이어 왔으며, 일기는 내 기기에 저장됩니다.

<p align="center">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/ko/01.jpg" width="260" alt="나만의 다이어리 — Easy Diary 스플래시 화면">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/ko/02.jpg" width="260" alt="사진 일기 카드와 태그, 빠른 실행 버튼이 보이는 Easy Diary 홈 피드">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/ko/03.jpg" width="260" alt="사진과 태그가 함께 있는 Easy Diary 일기 상세 화면">
</p>
<p align="center">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/ko/04.jpg" width="260" alt="연속 작성 잔디맵이 보이는 Easy Diary 캘린더">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/ko/05.jpg" width="260" alt="심벌 순위와 태그 TOP 10 차트가 보이는 Easy Diary 태그 통계">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/ko/06.jpg" width="260" alt="일기 알림과 자동 백업을 설정하는 Easy Diary 스케줄 화면">
</p>

## Easy Diary, 이런 점이 좋아요

- **광고도 계정도 인앱 결제도 없어요.** GPL-3.0 오픈소스이고, 일기는 내 기기 안에 그대로 저장돼요.
- **내 방식대로 써요.** 키보드나 음성 입력, Markdown 미리보기, 스케치패드, 일기 안 사진 첨부까지.
- **나중에 다시 찾아봐요.** 캘린더, 타임라인, 키워드 강조 검색, 태그 다중 필터, 약 300종 기본 심벌과 직접 만드는 커스텀 심벌.
- **한눈에 돌아봐요.** 대시보드의 심벌·태그 순위, 연속 작성 히트맵, 일기 트리, D-Day, ‘과거의 오늘’.
- **안전하게 백업해요.** 앱 내부 저장소, 직접 고른 폴더, Google Play 빌드는 Google Drive로 백업하고, 비밀번호를 걸면 AES-256 ZIP으로 잠겨요.
- **취향대로 꾸며요.** 192가지 컬러 테마, 색상 선택기, 커스텀 TTF 폰트, 필요할 때 PIN·지문 잠금.

## 다운로드
[Releases](https://github.com/hanjoongcho/aaf-easydiary/releases/latest) 페이지에서 최신 APK를 다운로드하거나 아래 배너를 클릭하세요.

<a href='https://play.google.com/store/apps/details?id=me.blog.korn123.easydiary'><img alt='Get it on Google Play' src='https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png' width="258" height="98"/></a>
<a href='https://f-droid.org/en/packages/me.blog.korn123.easydiary'><img alt='Get it on F-Droid' src='screenshots/fdroid.png' height="98"/></a>
<a href='https://github.com/hanjoongcho/aaf-easydiary/releases/latest'><img alt='Get it on GitHub' src='screenshots/get-it-on-github.png' height="98"/></a>

[GitHub 릴리스](https://github.com/hanjoongcho/aaf-easydiary/releases/latest)에는 APK가 두 개 붙어 있어요 — 지금 설치한 방식에 맞는 걸 고르면 돼요:

| 빌드 | APK 파일 | 서명 키 |
| --- | --- | --- |
| Google Play | `app-gmsProdRelease-*.apk` | Google Play와 같은 키라서 Play판 위에 바로 업데이트돼요 |
| FOSS | `app-fossRelease-*.apk` | F-Droid와 다른 키라서, 옮겨 갈 땐 백업 → 삭제 → 재설치 순서로 해요 |

**Obtainium**([ImranR98/Obtainium](https://github.com/ImranR98/Obtainium))으로 새 릴리스를 자동으로 받아 갱신할 수 있어요. `hanjoongcho/aaf-easydiary`를 추가하고 쓰는 빌드에 맞게 APK 필터를 걸면 돼요:

- Google Play 빌드: `app-gmsProdRelease-.*\.apk$`
- FOSS 빌드: `app-fossRelease-.*\.apk$`

> 빌드를 바꾸기 전에는 꼭 백업하세요. Google Play·F-Droid·GitHub FOSS 빌드는 서로 다른 서명 키로 서명돼서, 새 빌드를 설치하려면 기존 앱을 먼저 지워야 하고 지우면 폰에 저장된 일기도 함께 사라져요.

## 주요 기능

### ✍ 말로 하든 손으로 쓰든, 저장 전에 먼저 봐요
키보드로 쓰거나 음성 인식으로 말해서 일기를 쓰고 고칠 수 있어요. Markdown 문법으로 적고, 미리보기에서 완성된 모습을 먼저 확인해요.

### 🔍 가물가물한 그 문장, 금방 찾아요
저장한 일기를 바로 검색하고 걸린 키워드를 강조해 주니, 어느 문장이었는지 찾아 헤매지 않아도 돼요.

### 📅 하루하루가 제자리에 쌓여요
내장 캘린더에서 날짜별로 정리된 일기를 봐요. 날짜를 누르면 그날이 어땠는지 바로 읽을 수 있어요.

### 🕒 처음부터 오늘까지, 순서대로 읽어요
타임라인은 일기를 시간순으로 늘어놓아요. 그냥 쭉 읽고 싶은 날에 잘 맞아요.

### 🏷 일기 하나에, 어울리는 만큼 태그를
일기 하나에 여러 개의 태그를 붙이고, 태그 목록도 관리하고, 태그를 한 개 이상 골라 일기 전체를 걸러 볼 수 있어요.

### 🎯 오늘 하루에 어울리는 표정 하나
날씨·기분·일상·할 일·음식·여가·풍경·기호·국기 9개 계열에 약 300종의 기본 심벌이 있어요. 목록만 봐도 그날이 어떤 날이었는지 감이 와요. (FOSS 빌드는 날씨·할 일 계열만 담아요.)

직접 찍은 사진이나 아이콘도 커스텀 심벌로 등록할 수 있어요. 심벌 선택 화면에서 카테고리별로 추가하고 이름·위치를 바꾸거나 삭제하면 되고, 커스텀 심벌은 [v1.4.359](https://github.com/hanjoongcho/aaf-easydiary/releases/tag/v1.4.359.202612110)부터 기본 심벌과 나란히 표시돼요.

### 📊 대시보드가 알아서 세어 줘요
전체·지난 30일·지난 7일 기준 심벌과 태그 순위, 히트맵이 딸린 연속 기록, 일기 트리, D-Day(BETA), ‘과거의 오늘’이 한 화면에 모여 있어요.

### ⏰ 알림도 백업도 약속한 시각에
일기 작성 알림을 지정한 시각에 정확히 띄우고, 자동 백업도 같은 방식으로 돌려요. 데이터베이스만, Google Play 빌드는 Google Drive로, 아니면 고른 폴더에 전체 아카이브로 남겨요.

### 📷 사진과 스케치, 글 바로 옆에
일기에 사진을 첨부하거나 스케치를 그리고, 대시보드에서는 사진이 하이라이트로 걸려요. 사진은 전체 화면 뷰어로 크게 열어 볼 수 있어요.

### 🃏 하루를 엽서로 보내요
일기와 사진으로 엽서를 만들어 누군가에게 보내 보세요. 기념일이나 명절 인사가 조금 더 잘 닿아요.

### 🔒 나만 들어가는 일기
PIN 번호나 지문 인식이 일기와, 폰을 든 다른 사람 사이를 갈라 줘요.

### 🎨 테마 192가지, 색은 직접 골라도 돼요
192가지 컬러 테마 중에서 고르거나, 마음에 드는 게 없으면 색상 선택기로 텍스트와 배경색을 직접 맞춰요.

### 🔤 내 폰트로 쓰는 일기
커스텀 TTF 폰트를 지원해요. Easy Diary 폰트 디렉토리에 파일을 넣기만 하면 앱에서 바로 쓸 수 있어요.

### 📊 차트는 딱 세 가지
하루 중 언제 쓰는지, 심벌을 얼마나 쓰는지, 태그 TOP 10. 필요한 것만 있어요.

### 💾 백업하고, 잠그고, 다시 꺼내요
데이터베이스·태그·커스텀 심벌·스케줄·첨부 사진을 앱 내부 저장소나 고른 폴더로 백업하고 거기서 복원해요. 원하면 비밀번호를 건 AES-256 ZIP으로 암호화할 수 있고, Google Play 빌드는 Google Drive 백업도 지원해요.

백업마다 무엇이 담기고 어떻게 복원하는지는 **[백업 및 복원](https://github.com/hanjoongcho/aaf-easydiary/wiki/%EB%B0%B1%EC%97%85-%EB%B0%8F-%EB%B3%B5%EC%9B%90)** 문서에 자세히 정리되어 있어요. 잠금, 심벌·태그, 스케줄은 **[위키 홈 (한국어)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Home-(%ED%95%9C%EA%B5%AD%EC%96%B4))** 에서 볼 수 있어요.

## 미리보기 (v1.4.360.202612150 – 현재)
### 개요
https://github.com/user-attachments/assets/ce00f5bf-701d-4a02-ade7-0db7234e8a10

### Markdown & 태그 칩
https://github.com/user-attachments/assets/a0e2bb39-2674-40ee-9a95-46743e69534b

### 커스텀 테마
https://github.com/user-attachments/assets/acb8cc59-45ca-48ce-9d02-039f0462d8c3

### 커스텀 심벌
https://github.com/user-attachments/assets/6b74526e-2242-4b28-9183-2773e1484c1b

### 사진 첨부
https://github.com/user-attachments/assets/ac3e3510-4378-4dc4-9bb7-f3731edd689f

### 포스트 카드
https://github.com/user-attachments/assets/6722e469-7c76-4b41-b8e5-1c8c84a3ea4f

### 대시보드
https://github.com/user-attachments/assets/3f3ad3a6-76ba-4d38-b2dd-c65da4ed8781

## 미리보기 (2018 – 2026)

<details markdown="1">
<summary>펼치기/닫기</summary>

### 개요
[![Video Label](https://user-images.githubusercontent.com/7098851/236051294-2977764f-8878-4b3f-a1b2-e66e22daa99a.png)](https://youtu.be/7Lg8o-RHFhY)
### 커스텀 테마
[![Video Label](https://user-images.githubusercontent.com/7098851/236051470-ca8585ec-2552-4d89-8385-63f8b60a40a6.png)](https://youtu.be/hqdfXEfhvxQ)
### Markdown 문법
[![Video Label](https://user-images.githubusercontent.com/7098851/236051854-5a71dec5-ef8d-4555-bbfd-fad54450c810.png)](https://youtu.be/dViTBSIHpwU)
### 웰컴 대시보드 팝업
[![Video Label](https://user-images.githubusercontent.com/7098851/236052799-2d4fad30-30df-4698-8d53-96d0a19e3ca4.png)](https://youtu.be/wzSXtfg_JEs)
### 첨부사진 하이라이트
[![Video Label](https://user-images.githubusercontent.com/7098851/236053272-be8f0682-03c7-41b6-b490-8eae065b7236.png)](https://youtu.be/9AuGKZwZEB0)
### 위치 정보 표시
[![Video Label](https://user-images.githubusercontent.com/7098851/236053735-f5ba6818-9ccd-439d-87ca-81cfbcde76f4.png)](https://youtu.be/DqJadC7YqKQ)
### 최적화된 카드뷰 디자인
[![Video Label](https://user-images.githubusercontent.com/7098851/236054115-895f0795-f50c-4553-b4ce-108ed14f270b.png)](https://youtu.be/T-9l0Q1GmF4)
### 캘린더 시작 요일
[![Video Label](https://user-images.githubusercontent.com/7098851/236054537-e768d899-230b-43bd-9bb6-7cc98d9d95d0.png)](https://youtu.be/8JBuV5pHyXY)
### 폰트 설정
[![Video Label](https://user-images.githubusercontent.com/7098851/236054817-c28de2ce-4ce9-477f-acac-ccaa91067e21.png)](https://youtu.be/o4RUw3lBEtc)
### Google Drive 연동
[![Video Label](https://user-images.githubusercontent.com/7098851/236055151-cbb8d709-9d90-4c26-85f1-dc945aaeb118.png)](https://youtu.be/vS9aszhEhwk)
### 이스터 에그 (커스텀 심벌)
[![Video Label](https://user-images.githubusercontent.com/7098851/236055835-87247600-9b85-4a7e-9765-e3741b8c7c0e.png)](https://youtu.be/2vLxdrQTAio)

</details>

## 클래식 미리보기 (2018년 이전)

<details markdown="1">
<summary>펼치기/닫기</summary>

### 일기 쓰기 (음성 또는 키패드)
<p align="left">
<img src="screenshots/01_1.jpg">
<img src="screenshots/01_2.jpg">
</p>

### 일기 검색
<p align="left">
<img src="screenshots/02.jpg">
</p>

### 일기 보기
<p align="left">
<img src="screenshots/03_1.jpg">
<img src="screenshots/03_2.jpg">
</p>

### 일기 수정
<p align="left">
<img src="screenshots/04.jpg">
</p>

### 차트
<p align="left">
<img src="screenshots/05.jpg">
</p>

### 캘린더
<p align="left">
<img src="screenshots/06.jpg">
</p>

### 다이어리 엽서
<p align="left">
<img src="screenshots/app_easydiary10_01_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_02_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_03.png" width="288" height="512">
<img src="screenshots/app_easydiary10_04.png" width="288" height="512">
<img src="screenshots/app_easydiary10_05_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_06_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_07_en.png" width="288" height="512">
</p>

### 타임라인
<p align="left">
<img src="screenshots/08_1.jpg">
<img src="screenshots/08_2.jpg">
<img src="screenshots/08_3.jpg">
</p>

### 고급 설정
<p align="left">
<img src="screenshots/app_easydiary09_01_en.png" width="288" height="512">
<img src="screenshots/app_easydiary09_03_en.png" width="288" height="512">
<img src="screenshots/app_easydiary09_02_en.png" width="288" height="512">
<img src="screenshots/app_easydiary06_en.png" width="288" height="512">
</p>

</details>

## 문서
* [위키 홈 (한국어)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Home-(%ED%95%9C%EA%B5%AD%EC%96%B4)) — 백업 및 복원, 보안 및 잠금, 일기 심벌 및 태그, 스케줄 및 권한
* [자주 묻는 질문](./docs/faq/faq_ko.md) — 가장 자주 나오는 질문에 짧게 답한 문서
* [빌드 가이드](./docs/build-guide.ko.md) — 준비물, 네 가지 플레이버, 서명, 빌드·테스트·Room 스키마 절차
* [안드로이드 버전 히스토리](./docs/android-version-history.ko.md) — Android 1.0부터 17까지의 버전 표와 API 레벨별 Easy Diary 대응
* [ADR 및 다이어그램 가이드](./docs/adr/README.ko.md) — 아키텍처 결정과 다이어그램 기록 방식

## 사용자 매뉴얼
2023년 기준으로 사용자 매뉴얼은 Notion과 YouTube에서 제공됩니다. 이 매뉴얼은 v1.4.360.202612150 이전 버전을 기준으로 작성되어 일부 기능이 현재 버전과 다를 수 있습니다.
* [Easy Diary 매뉴얼 v0.1](https://spiced-skirt-15c.notion.site/User-Manual-v0-1-909b1fc94f5e40ccb8e8e560911c2e52)

최신 기능과 더 자세한 설명은 **[위키 홈 (한국어)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Home-(%ED%95%9C%EA%B5%AD%EC%96%B4))** 을 참고해 주세요. 위키에 필요한 가이드가 아직 없다면 [이슈](https://github.com/hanjoongcho/aaf-easydiary/issues)로 등록해 주세요. 위키 페이지에 추가하겠습니다.

## 개인정보 처리방침
* [Easy Diary 개인정보 처리방침](https://hanjoongcho.github.io/aaf-easydiary/Privacy_ko)

## 빌드 방법
FOSS 플레이버와 구글 기능 개발용 플레이버(`gmsDev`)는 안드로이드 스튜디오만 있으면 별도 설정 없이 바로 빌드됩니다. `foss`와 `gmsDev`는 `app/src/weatherCommon/res`의 2D 플랫 벡터 날씨 심벌 15종을 함께 쓰고, Google Play 플레이버(`gmsProd`)와 로컬용 `lab`은 저장소에 없는 아이콘 리소스가 필요합니다.

* FOSS(`foss`) — 추가 설정 없이 `./gradlew assembleFossRelease`
* GMS 개발(`gmsDev`) — 추가 설정 없이 `./gradlew assembleGmsDevDebug` (`keys.xml`의 OAuth 클라이언트 ID와 공유 날씨 벡터가 저장소에 들어 있습니다)
* Google Play(`gmsProd`)와 `lab` — `keys.xml`의 OAuth 클라이언트 ID, Flaticon 날씨 아이콘 10개와 `.gitignore`로 빠져 있는 나머지 심벌 드로어블까지 채워야 합니다

서명 키(`local.properties`), 준비물, 플레이버별 아이콘 목록과 빌드 명령은 **[빌드 가이드](./docs/build-guide.ko.md)** 에 정리되어 있습니다.
백업·잠금 등 나머지 문서는 **[위키 홈 (한국어)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Home-(%ED%95%9C%EA%B5%AD%EC%96%B4))** 에서 볼 수 있습니다.

## 번역
이 앱의 번역에 도움을 주신 모든 분들께 진심으로 감사드립니다. 앱은 아래 12개 언어로 제공되고, 화면 문구는 이 12개 언어와 기본 `values`(영어)까지 13개 `strings.xml` 리소스로 관리합니다([CONTRIBUTING.md](CONTRIBUTING.md#ui-strings-and-the-13-locales) 참고). 각 언어의 AI 보조 번역은 피클 (AI 비서)과 제미나이 (AI 비서)가 함께 반영했습니다:

| 언어 | 리소스 | 기여자 |
| --- | --- | --- |
| 한국어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-ko/strings.xml) | [hanjoongcho](https://github.com/hanjoongcho) |
| 영어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-en/strings.xml) | [hanjoongcho](https://github.com/hanjoongcho) |
| 일본어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-ja/strings.xml) | [ScratchBuild](https://github.com/ScratchBuild) |
| 독일어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-de/strings.xml) | [fulmeek](https://github.com/fulmeek) |
| 이탈리아어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-it/strings.xml) | [FrancescoFernicola](https://github.com/FrancescoFernicola)<br>[margherita-martinelli](https://github.com/margherita-martinelli)<br>[antcont](https://github.com/antcont) |
| 프랑스어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-fr/strings.xml) | [Larnicone](https://github.com/Larnicone) |
| 힌디어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-hi/strings.xml) | [Prasanta-Hembram](https://github.com/Prasanta-Hembram) |
| 산탈리어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-sat/strings.xml) | [Prasanta-Hembram](https://github.com/Prasanta-Hembram) |
| 러시아어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-ru/strings.xml) | [stikice](https://github.com/stikice)<br>Nikita Epifanov |
| 중국어(간체) | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-zh-rCN/strings.xml) | [WAining](https://github.com/WAining)<br>[liuteng-sy](https://github.com/liuteng-sy)<br>[Nriver](https://github.com/Nriver) |
| 중국어(번체) | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-zh-rTW/strings.xml) | [ei9](https://github.com/ei9) |
| 스페인어 | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-es/strings.xml) | [Khahory](https://github.com/Khahory) |

## 기여하기
* [기여 가이드](CONTRIBUTING.md) — 기여 규칙 전체. 풀 리퀘스트는 `master`가 아니라 `develop` 브랜치로 보냅니다.
* [빌드 가이드](./docs/build-guide.ko.md) — 풀 리퀘스트를 열기 전에 앱을 빌드하고 테스트하는 방법입니다.

## 라이선스

| 구성 요소 | 라이선스 |
| --- | --- |
| Easy Diary | [GNU General Public License v3.0][LICENSE] |
| 서드파티 라이브러리 | [서드파티 라이선스][THIRDPARTY.md] |

## 스타 히스토리

Easy Diary 덕분에 며칠을 남겨 봤다면, 스타 ⭐ 하나로 다른 분에게도 소개해 주세요. 고마워요!

[![Star History Chart](https://api.star-history.com/svg?repos=hanjoongcho/aaf-easydiary,hanjoongcho/aaf-easyphotomap,hanjoongcho/aaf-easypassword&type=Date)](https://star-history.com/#hanjoongcho/aaf-easydiary&hanjoongcho/aaf-easyphotomap&hanjoongcho/aaf-easypassword&Date)

## 광고, 인앱 결제가 완벽하게 없는 개발자의 다른 앱 소개

같은 개발자가 만든 다른 앱입니다. 광고와 인앱 결제가 없고, 계정 로그인도 네트워크 연결도 필요 없이 모든 데이터를 기기 안에만 저장합니다.

* [vocabook](https://github.com/hanjoongcho/vocabook) — [웹 소개](https://hanjoongcho.github.io/vocabook/): Jetpack Compose로 만든 영어 단어장 앱. 단어를 직접 입력하거나 CSV로 한꺼번에 가져와 플래시카드, 발음 듣기, 4지선다·스펠링 퀴즈, 오답 노트, 복습 주기(SRS)로 외웁니다.
* [gugudan](https://github.com/hanjoongcho/gugudan) — [웹 소개](https://hanjoongcho.github.io/gugudan/): Jetpack Compose로 만든 구구단 게임 앱. 단별 연습·랜덤 퀴즈·60초 타임어택 세 가지 모드와 기기 안 명예의 전당을 제공합니다.
* [watchface-octocat](https://github.com/hanjoongcho/watchface-octocat) — [웹 소개](https://hanjoongcho.github.io/watchface-octocat/): 갤럭시 워치7과 Wear OS 5 이상 워치에서 쓰는 워치페이스 'Octocat Dark'. 순수 검정 바탕에 반전한 GitHub 옥토캣 마크를 얹고 날짜, 24시간 시계, 배터리, 걸음 수, 심박수를 표시하며, Watch Face Format v2로 시계가 직접 그립니다.

[licensesvg]: https://img.shields.io/badge/License-GPL--3.0-brightgreen.svg
[LICENSE]: https://github.com/hanjoongcho/aaf-easydiary/blob/master/LICENSE
[THIRDPARTY.md]: https://github.com/hanjoongcho/aaf-easydiary/blob/master/THIRDPARTY.md
