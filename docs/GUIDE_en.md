# Guide to Pixane Photo for Android tablets

*Version 0.2.1 — **still in development**: some features are missing, others may change or have defects.*

## Where to start

13 step-by-step tutorials, with pictures:

<!-- tutoriels -->
1. [First steps](tutoriels/en/01-first-steps.md)
2. [Crop and straighten](tutoriels/en/02-crop.md)
3. [Light, colours and filters](tutoriels/en/03-light-filters.md)
4. [Retouch with a brush](tutoriels/en/04-retouch.md)
5. [Write on a photo](tutoriels/en/05-text.md)
6. [Erase an object with AI](tutoriels/en/06-erase-object.md)
7. [Enlarge an image (upscale)](tutoriels/en/07-upscale.md)
8. [Draw with a pen](tutoriels/en/08-draw.md)
9. [Layers](tutoriels/en/09-layers.md)
10. [Shapes, fill, symmetry](tutoriels/en/10-shapes-fill-symmetry.md)
11. [Move a part, insert an image](tutoriels/en/11-selection-image.md)
12. [Full screen and settings](tutoriels/en/12-full-screen-settings.md)
13. [Hand a photo to another AI (optional)](tutoriels/en/13-another-ai.md)
<!-- /tutoriels -->

## The screen

- **Top left**: Open, Blank page, My drawings, Save, Undo, Redo.
- **Top centre**: the three tabs, **Photo**, **Drawing** and **AI**. They work on the same image; changing tabs loses nothing.
- **Top right**: the eye (hold it to see the photo before your changes), Whole photo, Full screen, Settings, Measured times (how
  long the last computations took on your tablet).
- **Left**: the tools of the tab. **Right**: their settings. For left-handed people, the two sides are swapped.
- **Bottom**: what the app is doing, and the size of the image.

The name of a button appears when you hold it, or when the mouse passes over it.

## Open and save

- **Open** shows the photos of the tablet: the app only sees the one you choose. Pixane Photo is also offered in **Share** and
  **Open with** in other apps.
- **Blank page**: landscape 2560 × 1600, portrait 1600 × 2560, square 2048 × 2048, A4 portrait or landscape (300 dots per inch).
- **Save** creates a new image in **Pictures/Pixane**, as **JPEG** or **PNG**. The original photo is never replaced. A blank page
  can be saved as a PNG **without the paper** (transparent background).
- **My drawings** keeps your work automatically, with its layers; you can carry on with it, copy it or delete it. It stays on this
  tablet and disappears if the app is uninstalled.

## Photo tab

- **Crop**: free frame or 1:1, 4:3, 3:2, 16:9, 3:4, 2:3, 9:16; straighten; quarter turn; mirror.
- **Light**: Auto, brightness, contrast, highlights, shadows, warmth, tint, saturation, sharpness, dark corners.
- **Filters**: nine styles, including sepia and two black and whites, with an adjustable strength.
- **Retouch**: Clone, Blur, Sharpen, Lighten, Darken, with a brush.
- **Text**: font, bold, italic, shadow, colour, size, angle; can be changed until it is put on the photo; **your own fonts**: **Add a font…** (.ttf, .otf, .ttc or .zip files), long press to remove one.

## Drawing tab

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

## AI tab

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

## Gestures

| Gesture | Effect |
|---|---|
| Two fingers apart | move, zoom; when drawing, turn the page |
| Short two-finger tap | undo (except a change to the whole page, such as a rotation: Undo button) |
| Short three-finger tap | redo |
| One finger, when drawing | draws until a pen has been used; after that, nothing: a resting hand must not move the image (**Hand** tool: one finger is enough) |

## Keyboard, mouse and touchpad

- **Mouse**: left button = the tool, right button = erase, middle button = move, wheel = zoom, **Shift** + wheel = pencil size.
- **Touchpad**: one finger = the tool, two fingers = move, pinch = zoom.
- **Keyboard**: **Ctrl + O** open, **Ctrl + N** blank page, **Ctrl + S** save, **Ctrl + Z** undo, **Ctrl + Shift + Z** or
  **Ctrl + Y** redo, **B** draw, **E** eraser, **I** colour picker, **U** smudge, **G** fill, **F** shapes, **[** and **]** size,
  **+** and **−** zoom, hold **Space** = move, **F11** full screen. The full list is in **Settings > Shortcuts…**

## Settings

- **Colour**: burgundy, red, orange, green, turquoise, blue, purple. The light or dark theme follows the tablet.
- The whole interface (75 to 200 %), text (80 to 150 %), icons (four sizes).
- Drawing hand: left or right.
- Ways of working: finger, mouse, touchpad, keyboard, gestures, each with its own switch; and **locks for the rotation** of the page or of the
  screen.
- **Another AI**, **Guide and tutorials**, **About** (licence, third-party components, new versions, report a problem).

## Updating

The app does not go on the Internet, so it cannot tell you about a new version. **About > New versions** opens the page in your
browser. Installing the new file **over** the old one keeps your drawings and settings; do not uninstall first.

## If something goes wrong

- **“App not installed”**: the tablet is not 64-bit (arm64), its Android is older than 10, or there is not enough room (allow 1 GB).
- **The app will not install on a phone**: this version is made for tablets.
- **“Not enough memory for this photo”**: close other apps or crop the photo.
- **The pen does not draw**: the selected layer may be hidden; a message says so at the bottom.
- **The finger no longer draws**: this is intended once the pen has been used.
- **The image moves while drawing**: Settings, **Lock the image while drawing**.
- **Erasing leaves a trace**: see the end of [tutorial 6](tutoriels/en/06-erase-object.md).

## Privacy

No account, no advertising, no statistics, **no Internet access**: the published app does not even have the permission. Your photos
only leave the tablet if you turn on “Another AI” and confirm each time.
