# Pixane Photo for Android tablets

[Français](README.md) · **English**

Part of the **[Pixane Suite](https://github.com/pixane-suite)**: free programs with a common look. This is the lighter tablet version of [Pixane Photo for Windows](https://github.com/pixane-suite/photo).

> [!WARNING]
> **Version 0.2.1, still in development.** It edits, draws and erases objects, but some features are missing and defects surely remain. Tried on a single tablet so far: [your feedback](../../issues) is welcome.

![A racing car, half photo, half pencil drawing](docs/presentation.jpg)

**Photo editing and drawing** for Android tablets, with artificial intelligence **computed on the tablet itself**. Interface in French and English.

> **Nothing is sent.** No account, no advertising, no statistics, and **no Internet access**: the app does not even have the permission.

**[Download](../../releases)** · **[13 illustrated tutorials](#where-to-start)** · **[Guide](#guide)**

## A painting made with its brushes

![The painting being made in the app: brushes, colours, layers](docs/voilier.webp)

*Filmed in the app. This boat is entirely imaginary: no photo was used. A script gave the brush strokes (166,000) to the real brushes of Pixane Photo, on three layers; the long parts are sped up, and marked as such. [Watch the large video](https://github.com/pixane-suite/photo-android/releases/download/v0.1.0/Pixane-Photo-Android-voilier.mp4) · [the finished painting](docs/voilier.jpg)*

## A drawing made by hand, with the pen

![A lotus in a crescent moon, surrounded by brambles: the sketch in progress, with the full-screen toolbar](docs/lotus-croquis.webp)

*A drawing in progress, made entirely by my wife in Pixane Photo, on the tablet: first the sketch on one layer (light lines), then the final lines on another layer above it. The finished picture will be added here.*

## 145 pencils and brushes

![The stroke of each of the 145 pencils and brushes, by family](docs/images/crayons-en.webp)

*Drawn by the app's own engine. Touch the picture to enlarge it.*

## What the app can do

Three tabs, on the same image:

**Photo**
- Crop, straighten, turn, mirror
- Light and colours: nine settings, and **Auto**
- Nine filters, shown on your own photo, with an adjustable strength
- Retouching brushes: **clone**, blur, sharpen, lighten, darken
- Text

**Drawing**
- **145 pencils and brushes**: pencil, pen, ink pen, calligraphy, marker, highlighter, charcoal, pastel, gouache, watercolour, airbrush, chalk, oil paint, spray can; and your own
- **Pen pressure and tilt**, its eraser and its button; a hand resting on the screen does not draw
- **Layers**, opacity and blending; real eraser, smudge, fill, shapes, straight lines and curves, symmetry and rosette, selection to move, inserted image, colour picker
- On a photo or a blank page, also in **full screen**; for right- or **left-handed** people

**AI, on the tablet**
- Select an object with a touch, outline it or paint it, then **erase** it: the background is rebuilt
- **Enlarge** an image ×2 or ×4 (upscale)

**Comfort**
- Work is **kept automatically** in “My drawings”; the original photo is never replaced
- Pen, finger, **mouse, touchpad and keyboard**
- Seven colours, light or dark theme, interface size from 75 to 200 %

| Erasing an object: before | after |
|---|---|
| ![Two tyres selected](docs/tutoriels/en/images/06-1.webp) | ![The tyres are gone](docs/tutoriels/en/images/06-2.webp) |

## Download

**[Pixane Photo for Android](../../releases)** (`Pixane-Photo-Android-<version>.apk`, about 400 MB: the AI models are inside, there is nothing else to download).

| | Minimum |
|---|---|
| **Device** | Tablet (600 dp screen or more, about 7 inches); not for phones yet |
| **System** | Android 10 |
| **Processor** | 64-bit (arm64): almost every tablet since 2017 |
| **Memory** | 6 GB recommended for the AI |
| **Free space** | 1 GB |

Tried on a **Lenovo Idea Tab 11″ (8 GB, Android 17)** with its pen; the recommended memory is an estimate.

### Installing

1. On the tablet, open [the download page](../../releases) and touch the `.apk` file.
2. Open the downloaded file. Android asks you to allow this source: **Settings**, then **Allow from this source**, and go back.
3. Touch **Install**.

> **Why this warning?** Android shows it for any app that does not come from the Play Store. Make sure the file comes from this page; its SHA-256 checksum is given with each version. Once installed, you can withdraw the permission.

To **update**, install the new file over the old one: drawings and settings stay. Do not uninstall first, that would delete them.

To request a feature or report a problem, open an [Issue](../../issues); for a question, use the [Discussions](../../discussions). See [`CONTRIBUTING.md`](CONTRIBUTING.md).

## Where this project comes from (Why and how?)

After **Pixane Photo** and **Pixane Video** for Windows, I wanted the essentials on a tablet, with a pen: edit a photo, erase what is in the way, and draw, without a subscription and without sending one's images over the Internet.

### Full transparency with you:

I want to be 100 % honest with everyone: **I am not a programmer and I speak no language other than French**.

> **"I am not a developer: an AI typed most of the code, I came up with the ideas. If that does not suit you, go ahead and vibe code your own!"**

I was helped by the artificial intelligence **Claude Code**: it worked with me throughout the project, to turn my ideas into a program and to prepare the English version, so that the app can reach as many people as possible.

It is shared here as it is, gladly, with the sole aim of being useful. It is entirely free, but as you can read in the License section below, it remains protected to make sure it is never sold.

Welcome to all future users!

## Guide

<!-- guide -->
*Version 0.2.1 — **still in development**: some features are missing, others may change or have defects.*

### Where to start

13 step-by-step tutorials, with pictures:

<!-- tutoriels -->
1. [First steps](docs/tutoriels/en/01-first-steps.md)
2. [Crop and straighten](docs/tutoriels/en/02-crop.md)
3. [Light, colours and filters](docs/tutoriels/en/03-light-filters.md)
4. [Retouch with a brush](docs/tutoriels/en/04-retouch.md)
5. [Write on a photo](docs/tutoriels/en/05-text.md)
6. [Erase an object with AI](docs/tutoriels/en/06-erase-object.md)
7. [Enlarge an image (upscale)](docs/tutoriels/en/07-upscale.md)
8. [Draw with a pen](docs/tutoriels/en/08-draw.md)
9. [Layers](docs/tutoriels/en/09-layers.md)
10. [Shapes, fill, symmetry](docs/tutoriels/en/10-shapes-fill-symmetry.md)
11. [Move a part, insert an image](docs/tutoriels/en/11-selection-image.md)
12. [Full screen and settings](docs/tutoriels/en/12-full-screen-settings.md)
13. [Hand a photo to another AI (optional)](docs/tutoriels/en/13-another-ai.md)
<!-- /tutoriels -->

### The screen

- **Top left**: Open, Blank page, My drawings, Save, Undo, Redo.
- **Top centre**: the three tabs, **Photo**, **Drawing** and **AI**. They work on the same image; changing tabs loses nothing.
- **Top right**: the eye (hold it to see the photo before your changes), Whole photo, Full screen, Settings, Measured times (how
  long the last computations took on your tablet).
- **Left**: the tools of the tab. **Right**: their settings. For left-handed people, the two sides are swapped.
- **Bottom**: what the app is doing, and the size of the image.

The name of a button appears when you hold it, or when the mouse passes over it.

### Open and save

- **Open** shows the photos of the tablet: the app only sees the one you choose. Pixane Photo is also offered in **Share** and
  **Open with** in other apps.
- **Blank page**: landscape 2560 × 1600, portrait 1600 × 2560, square 2048 × 2048, A4 portrait or landscape (300 dots per inch).
- **Save** creates a new image in **Pictures/Pixane**, as **JPEG** or **PNG**. The original photo is never replaced. A blank page
  can be saved as a PNG **without the paper** (transparent background).
- **My drawings** keeps your work automatically, with its layers; you can carry on with it, copy it or delete it. It stays on this
  tablet and disappears if the app is uninstalled.

### Photo tab

- **Crop**: free frame or 1:1, 4:3, 3:2, 16:9, 3:4, 2:3, 9:16; straighten; quarter turn; mirror.
- **Light**: Auto, brightness, contrast, highlights, shadows, warmth, tint, saturation, sharpness, dark corners.
- **Filters**: nine styles, including sepia and two black and whites, with an adjustable strength.
- **Retouch**: Clone, Blur, Sharpen, Lighten, Darken, with a brush.
- **Text**: font, bold, italic, shadow, colour, size, angle; can be changed until it is put on the photo; **your own fonts**: **Add a font…** (.ttf, .otf, .ttc or .zip files), long press to remove one.

### Drawing tab

- **145 pencils and brushes** in 14 families: pencil, pen, ink pen, calligraphy, marker, highlighter, charcoal, pastel, gouache, watercolour,
  airbrush, chalk, oil paint, spray can. Touch a family to see its types. Each one keeps its size (from 0.1) and opacity; you can adjust it and keep it as **your own pencil**.
- **Eraser** like a real one (opacity below 100%): each pass removes a little more, without lifting. **Hold to straighten**: a tip
  kept still at the end of a stroke makes it straight, or a smooth curve.
- **Pen**: pressure and tilt change the line; its button or its eraser rubs out; a resting hand neither draws nor moves the image.
- **Eraser**, **Smudge**, **Fill** (with tolerance), **Shapes** (line, curve to pull, arrow, rectangle, oval, triangle), **Select** (move, enlarge,
  turn, copy, mirror), **Insert an image**, colour picker.
- **Symmetry**: left / right, top / bottom, four, rosette.
- **Layers**: opacity (of each layer and of the photo), four blending modes, paint only on what is already painted.
- **The photo** is in the layer list: hide it, delete it, make it a layer. The drawing never changes it.

### AI tab

- **Select** an object: touch it, outline it or paint it. **Add** and **Remove** correct the selection.
- **Erase**: the object disappears and the AI rebuilds the background.
- **Remove the background** of the photo or of an inserted image: what is selected stays, the rest becomes transparent.
- **Upscale ×2 / ×4**: more definition. This is the longest computation.
- **Another AI** (optional, off by default): hands a copy of the photo to the AI app you choose.

Everything except “Another AI” is computed **on the tablet**, without the Internet.

| Measured on a Lenovo Idea Tab 11″ (8 GB of memory) | Time |
|---|---|
| Getting the AI ready after opening a photo | about 7 seconds |
| Erase an object | about 25 seconds |
| Upscale ×2 of a 1920 × 1080 image | about 2 min 40 s |

Another tablet will be faster or slower.

### Gestures

| Gesture | Effect |
|---|---|
| Two fingers apart | move, zoom; when drawing, turn the page |
| Short two-finger tap | undo (except a change to the whole page, such as a rotation: Undo button) |
| Short three-finger tap | redo |
| One finger, when drawing | draws until a pen has been used; after that, nothing: a resting hand must not move the image (**Hand** tool: one finger is enough) |

### Keyboard, mouse and touchpad

- **Mouse**: left button = the tool, right button = erase, middle button = move, wheel = zoom, **Shift** + wheel = pencil size.
- **Touchpad**: one finger = the tool, two fingers = move, pinch = zoom.
- **Keyboard**: **Ctrl + O** open, **Ctrl + N** blank page, **Ctrl + S** save, **Ctrl + Z** undo, **Ctrl + Shift + Z** or
  **Ctrl + Y** redo, **B** draw, **E** eraser, **I** colour picker, **U** smudge, **G** fill, **F** shapes, **[** and **]** size,
  **+** and **−** zoom, hold **Space** = move, **F11** full screen. The full list is in **Settings > Shortcuts…**

### Settings

- **Colour**: burgundy, red, orange, green, turquoise, blue, purple. The light or dark theme follows the tablet.
- The whole interface (75 to 200 %), text (80 to 150 %), icons (four sizes).
- Drawing hand: left or right.
- Ways of working: finger, mouse, touchpad, keyboard, gestures, each with its own switch; and **locks for the rotation** of the page or of the
  screen.
- **Another AI**, **Guide and tutorials**, **About** (licence, third-party components, new versions, report a problem).

### Updating

The app does not go on the Internet, so it cannot tell you about a new version. **About > New versions** opens the page in your
browser. Installing the new file **over** the old one keeps your drawings and settings; do not uninstall first.

### If something goes wrong

- **“App not installed”**: the tablet is not 64-bit (arm64), its Android is older than 10, or there is not enough room (allow 1 GB).
- **The app will not install on a phone**: this version is made for tablets.
- **“Not enough memory for this photo”**: close other apps or crop the photo.
- **The pen does not draw**: the selected layer may be hidden; a message says so at the bottom.
- **The finger no longer draws**: this is intended once the pen has been used.
- **The image moves while drawing**: Settings, **Lock the image while drawing**.
- **Erasing leaves a trace**: see the end of [tutorial 6](docs/tutoriels/en/06-erase-object.md).

### Privacy

No account, no advertising, no statistics, **no Internet access**: the published app does not even have the permission. Your photos
only leave the tablet if you turn on “Another AI” and confirm each time.
<!-- /guide -->

## “Another AI” (optional, off by default)

Those who want to can turn on “Another AI” in the Settings: Pixane Photo then hands a copy of the photo to the app of another AI (Gemini, ChatGPT…), already installed on the tablet, through Android sharing. Before each photo is sent, the exact image is shown and must be confirmed.

**Responsibility**: the user alone decides to send a photo, which one and to whom. Pixane receives nothing, does not control these companies, has no link with them and is not responsible for the information sent to them or for what they do with it. Their terms, prices and age limits apply. Do not send a photo of someone without their consent.

## For developers

Kotlin and Jetpack Compose. `coeur`: the computations, without Android; `banc`: trying the computations on a PC; `app`: the app. `compiler-version.cmd` shows how the published version is built. The AI models are not in the repository (too large); their names are in `app/build.gradle.kts`, and they are inside the `.apk` file. Comments are in French.

## Thanks

To **Alf van Beem** for the photo of the car ([“Maserati 250F pic1”](https://commons.wikimedia.org/wiki/File:Maserati_250F_pic1.jpg), Wikimedia Commons, public domain), used for the presentation image and the tutorials. Background, badges and lettering were removed from the presentation image; its right half is drawn by a script, with the Pixane Photo pencil. No link with the maker of the car.

## License

![Pixane License: free, non-commercial, may be modified](docs/licence-pixane-en.png)

Pixane Photo is published under the **Pixane License 1.3**, shared by all the programs of the Pixane Suite — © 2026 Georges Christophe (chrypox). The full text, the only one that prevails, is in the French file [`LICENSE`](LICENSE) (English translation: [`LICENSE.en.txt`](LICENSE.en.txt)). In short:

- **Free**: free use, also in companies and internally; selling it, renting it or including it in a paid offer is forbidden.
- **Sharing**: free copying and sharing, with the license and the author's name.
- **Modifications allowed**: anyone may modify Pixane Photo, publish a modified version (fork) or reuse its code, provided that the author's name is kept, the version is marked as modified, and it is published under the same license.
- **Rights of others**: something that does not respect a license or your rights? Write to admin@chrypox.be.

Components: ONNX Runtime (MIT), Jetpack Compose and Kotlin (Apache-2.0); models SAM 2.1 and LaMa (Apache-2.0), Real-ESRGAN (BSD-3-Clause). Texts: [`LICENCES_TIERS.md`](LICENCES_TIERS.md).

**Code of conduct**: [CODE_OF_CONDUCT.md](https://github.com/pixane-suite/.github/blob/main/CODE_OF_CONDUCT.md) · **Security** (report a vulnerability): [SECURITY.md](https://github.com/pixane-suite/.github/blob/main/SECURITY.md) — shared by the whole Pixane Suite.
