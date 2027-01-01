# Font Settings

**English** · [한국어](font-settings.ko.md)

Easy Diary lets you change the typeface your diary is drawn in, the size of its text, how much space sits between lines, and whether diary titles are bold. All four sit on one page: **Settings → Font setting**, the second page of [Settings](README.en.md).

- **Baseline:** `origin/develop` at [`f7ea73f8cd1bba212e8041503ae30a0f22d160ef`](https://github.com/hanjoongcho/aaf-easydiary/commit/f7ea73f8cd1bba212e8041503ae30a0f22d160ef) (2027-01-01).
- **Related documents:** [Settings](README.en.md), [FAQ](../../faq/faq_en.md).

## Contents

- [The page at a glance](#the-page-at-a-glance)
- [Choosing a font](#choosing-a-font)
- [Line spacing](#line-spacing)
- [Font size](#font-size)
- [Adding a TTF font](#adding-a-ttf-font)
- [Boldface configuration](#boldface-configuration)
- [Font settings and backups](#font-settings-and-backups)

## The page at a glance

**Settings → Font setting**

| Card | What it sets | Range | Starts at |
| --- | --- | --- | --- |
| **Font setting** | The typeface. The card shows the font in use; tap it to open the font list | Built-in fonts, and TTF fonts you add | Device setting font |
| **Font line spacing** | The space between lines; the card title shows the factor (`Font line spacing 1.0`) | 0.2 – 1.8 in 0.1 steps | 1.0 |
| **Set font size** | The text size, shown in sp (`15.0 sp`) | 10.0 – 35.0 sp in 0.5 sp steps | 15.0 sp |
| **Add TTF font** | Registers a font file of your own | `.ttf` files only | — |
| **Boldface configuration** | Draws diary titles and the timeline time in bold | On / off | Off |

Every change is saved as you make it and is applied to the screens you open afterwards.

## Choosing a font

Tap **Font setting** to open the font list. The built-in fonts come first:

| English UI | Korean UI | Font |
| --- | --- | --- |
| **NanumPen** | 나눔손글씨 펜 | Nanum Pen handwriting |
| **NanumBrush** | 나눔손글씨 붓 | Nanum Brush handwriting |
| **CircleL** | 동그라미재단L | The Circle L |
| **Device setting font** | 디바이스 설정폰트 | The phone's own font |

* Every name in the list is drawn in its own typeface, so you can see the font before choosing it.
* The font in use is marked with a check.
* Tap a font to choose it: the choice is applied at once and the list closes. **Cancel** closes the list without changing anything.
* A fresh install uses **Device setting font**.
* A font you added appears after the built-in ones, listed by its file name without the `.ttf` extension.
* The built-in list has these four entries in the Korean and English app languages; in every other app language it currently holds only the device setting font.

The chosen font is applied across the app — the diary list and its cards, the reading view, the editor, the timeline, the calendar and the statistics screen.

## Line spacing

The **Font line spacing** card changes how much space sits between the lines of the app's text. Its title shows the current factor (for example `Font line spacing 1.0`).

* Range **0.2 to 1.8** in steps of **0.1**; the starting value is **1.0**.
* Drag the slider, or tap − / + to move one step at a time.
* 1.0 is the normal spacing; a larger value spreads lines apart, a smaller one pulls them together.

## Font size

The **Set font size** card changes the size of the app's text. The current size is shown in the middle in **sp** (for example `15.0 sp`).

* Range **10.0 to 35.0 sp** in steps of **0.5 sp**; a fresh install starts at **15.0 sp**.
* Tap − / + to change the size by one step.
* The value is stored in sp as it is (`font_size_sp`), and the app draws text at that sp value multiplied by the device **system font size (font scale)**. Raising the font size in the device settings grows the text that follows this setting together with fixed sp text.
* The top toolbar follows this value too, drawn a little larger or smaller to fit its spot (toolbar title ×1.15–1.30, subtitle ×0.85). Calendar date numbers, D-Day badges and the symbol picker tabs also grow and shrink at 0.75× the setting, while a few areas that use fixed sizes — the lock-screen keypad, the alarm clock and home-screen widgets — do not follow it.

## Adding a TTF font

**Settings → Font setting → Add TTF font**

1. Tap **Add TTF font** and pick a font file in the system file picker. No storage permission is asked for. The picker filters by the TTF MIME types (`font/ttf`, `application/x-font-ttf`, `application/x-font-truetype`) and generic binary (`application/octet-stream`), so file managers that report `.ttf` as generic binary may also list other binary files.
2. If the picked file name ends with `.ttf` (in upper or lower case), the app copies it into `AAFactory/EasyDiary/Fonts/` in the app's private storage and shows the toast `<name> font registered.` If the copy fails, it shows `Could not add the <name> font.` and removes the partial file.
3. The font now sits at the end of the font list, under its file name without the `.ttf` extension, and can be chosen like the built-in fonts.
4. A file whose name does not end with `.ttf` is refused: the app shows the toast `<file name> is not a TTF file.` and keeps nothing.
5. If `Fonts/` already holds a file with that name (including a name that differs only in letter case), the app asks whether to overwrite it. **OK** replaces the stored copy and deletes any existing file saved under a different letter case, so the font stays listed once. **Cancel** leaves the files untouched and shows the toast `Canceled.`.

The font settings page has no button to delete a font you added; a font you add stays in the list.

## Boldface configuration

The **Boldface configuration** switch is off at first. Turned on, the app draws diary titles in bold — on the diary cards of the list and the dashboard, in the reading view and on a postcard — and the time line at the start of each timeline item in bold.

## Font settings and backups

* **A full data backup** (**Backup full data**) — and the **Full backup (External folder)** schedule, which writes the same archive — includes the `Fonts/` folder, so the TTF fonts you added travel with everything else. After **Recover full data**, they are back in the font list.
* **A database backup** and **a Google Drive backup** do not carry the font files. They do carry the font settings themselves (chosen font, size, line spacing and bold), because the settings are part of the database backup. So on a restored phone a built-in font or **Device setting font** comes back as chosen, while a TTF font you added is missing: the app draws text with the device's default font until you add the file again.
* **Android's own backup** does not include `AAFactory/`, so it carries no added fonts either.
* **Updates and older backups:** previous versions stored the font size in px. After an app update, or when restoring an older backup, that px value is divided by the device's font scale and converted to the nearest 0.5 sp, so the size carries over within one 0.5 sp step. An older backup made on a device with another resolution or font scale can convert slightly differently. A new backup carries both the sp value and the px value for older versions, so downgrading keeps the size.

The backup paths themselves are compared in [Backup and Restore (Device Storage)](backup-and-restore-device.en.md).

---

**[한국어로 보기 →](font-settings.ko.md)**
