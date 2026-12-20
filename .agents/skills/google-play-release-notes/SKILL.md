---
name: google-play-release-notes
description: strings.xml의 release_{versionCode} 문자열에서 각 로케일별 릴리즈 노트를 추출하여 Google Play / 다국어 XML 릴리즈 노트 태그(<en-US>, <de-DE>, <es-ES>, <fr-FR>, <hi-IN>, <it-IT>, <ja-JP>, <ko-KR>, <ru-RU>, <zh-CN>, <zh-TW>) 형식으로 변환 및 출력하는 절차.
---

# Google Play / 다국어 릴리즈 노트 추출 및 포맷팅

`app/src/main/res/values-*/strings.xml`에 정의된 `release_{versionCode}` 키를 기반으로 다국어 XML 태그 형식의 릴리즈 노트를 작성하는 가이드입니다.

## 1. 개요 및 로케일 매핑

`strings.xml`의 `release_{versionCode}` 문자열을 읽어서 요청된 11개 로케일 태그에 맞게 릴리즈 노트를 포맷팅합니다.

| XML 태그 | strings.xml 디렉터리 | 언어 |
| --- | --- | --- |
| `<en-US>` | `values-en/strings.xml` (또는 `values/strings.xml`) | 영어 |
| `<de-DE>` | `values-de/strings.xml` | 독일어 |
| `<es-ES>` | `values-es/strings.xml` | 스페인어 |
| `<fr-FR>` | `values-fr/strings.xml` | 프랑스어 |
| `<hi-IN>` | `values-hi/strings.xml` | 힌디어 |
| `<it-IT>` | `values-it/strings.xml` | 이탈리아어 |
| `<ja-JP>` | `values-ja/strings.xml` | 일본어 |
| `<ko-KR>` | `values-ko/strings.xml` | 한국어 |
| `<ru-RU>` | `values-ru/strings.xml` | 러시아어 |
| `<zh-CN>` | `values-zh-rCN/strings.xml` | 간체 중국어 |
| `<zh-TW>` | `values-zh-rTW/strings.xml` | 번체 중국어 |

## 2. 작업 절차

1. **대상 버전 확인**:
   - `versionCode`가 지정되지 않은 경우 `app/build.gradle.kts` 또는 `values/strings.xml`에서 가장 최근의 `release_{versionCode}` 키를 찾습니다.
2. **문자열 추출**:
   - 11개 로케일 파일에서 해당 `release_{versionCode}` 문자열 블록을 읽습니다.
3. **포맷팅 규칙 적용**:
   - 첫 줄 (`v{versionName} / yyyy.MM.dd\n`)은 `# Changes in {versionName} (date: yyyy.MM.dd)` 형식으로 헤더 변환합니다.
   - 이후 개별 항목 줄들은 `  * ` 접두어(공백 2칸 + 별표 + 공백 1칸)를 붙입니다.
   - XML 이스케이프 문자를 해제합니다 (`\'` -> `'`, `\n` -> 실제 줄바꿈).
   - 각 로케일을 해당 `<locale-tag>`로 감쌉니다.

## 3. 포맷 예시

```xml
<en-US>
# Changes in 1.4.362.202612200 (date: 2026.12.20)
  * Main sheet: multi-tag OR filter, Future toggle, no tap-through
  * Keyboard: rows hide, Android 10- sheet fix, font refresh
  ...
</en-US>
<ko-KR>
# Changes in 1.4.362.202612200 (date: 2026.12.20)
  * 메인 바텀시트: 여러 태그 OR 필터, 미래 토글, 빈 곳 탭 차단
  * 키보드: 행 숨김, Android 10 이하 시트 고정, 글자 크기 즉시 반영
  ...
</ko-KR>
```
