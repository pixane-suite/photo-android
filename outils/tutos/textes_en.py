"""The tutorials in English: (file, title, text). The pictures come from faire.py."""
T = [
("01-first-steps", "First steps", """
**Goal:** open a photo or a blank page, find your way around, then save. **Time:** about 5 minutes.

> A mistake? The **Undo** arrow at the top goes back. The original photo is never replaced.

## Step 1: start

- **Open** (**1**): choose a photo from the tablet.
- **Blank page** (**2**): choose a format to draw on (landscape, portrait, square, A4).
- **My drawings** (**3**): carry on with saved work.

![The start screen](images/01-1.webp)

Another way: in the photo app of the tablet, **Share** or **Open with**, then **Pixane Photo**.

## Step 2: find your way around

![An open photo](images/01-2.webp)

- The three tabs (**1**) work on the same image: **Photo** edits it, **Drawing** draws over it, **AI** erases an object or
  upscales.
- The tools of the tab are on the left (**2**), their settings on the right (**3**).
- **Undo** and **Redo** (**4**), then **Save** (**5**), are at the top.
- The **eye**, top right, shows the photo before your changes for as long as you hold it.

Two fingers move the image and zoom. The **Hand** tool moves it with one finger.

## Step 3: save

- Touch **Save**, then **JPEG** (**1**) for a photo, or **PNG** (**2**) to keep every detail.

![Choosing the format](images/01-3.webp)

The image goes to **Pictures/Pixane**, among the photos of the tablet.

## Good to know

Your work is also kept automatically in **My drawings**, with its layers. It stays on this tablet: uninstalling the app
deletes it. **Save** puts a safe copy in your photos.
"""),
("02-crop", "Crop and straighten", """
**Goal:** keep the best part of a photo and level the horizon. **Time:** 2 minutes.

## Step 1: choose the frame

- **Photo** tab, **Crop** tool.
- Pull a corner or an edge of the frame (**1**). Inside, the frame moves.
- For a set format, touch **1:1**, **4:3**, **3:2** (**2**), **16:9**…

![The crop frame](images/02-1.webp)

## Step 2: straighten

- Slide **Straighten** (**3**) until the horizon is level. Empty edges are left out automatically.

## Step 3: confirm

- Touch **Crop** (**4**): the final size is written on the button.

For the whole image, the four buttons below (**5**) turn it by a quarter or flip it like a mirror.

> The drawing layers follow the photo. **Undo** brings the whole image back.
"""),
("03-light-filters", "Light, colours and filters", """
**Goal:** rescue a dark or dull photo, or give it a style. **Time:** 3 minutes.

## Light

- **Photo** tab, **Light** tool.
- Touch **Auto** (**1**): a good starting point.
- Adjust the settings (**2**): brightness, contrast, highlights, shadows, warmth, tint, saturation, sharpness, dark corners.
- Touch **Apply** (**3**).

![The light settings](images/03-1.webp)

Hold the **eye** (**4**) to compare with the photo before. **Reset** brings everything back to zero.

**Which setting?** A sky that is too white: lower the highlights. A face in the shade: raise the shadows. A yellow photo taken
under a lamp: lower the warmth.

## Filters

- **Filters** tool, then touch a thumbnail (**1**): it shows your own photo.
- Lower **Strength** for a lighter effect, then touch **Apply**.

![The filters](images/03-2.webp)
"""),
("04-retouch", "Retouch with a brush", """
**Goal:** hide a blemish, lighten or darken one precise spot. **Time:** 5 minutes.

## Clone: copy one place onto another

- **Photo** tab, **Retouch** tool, then **Clone** (**1**).
- Touch the place to copy (**4**): a wall, a sky, some grass, near the blemish and in the same light.
- Rub where it should go (**5**).

![Clone](images/04-1.webp)

- **Choose where to copy from** (**2**) lets you take another one.
- Set the **Size** (**3**) slightly larger than the blemish.

## The other brushes

- **Blur**: soften a background.
- **Sharpen**: bring out a detail, such as eyes.
- **Lighten** and **Darken**: change the light in one place only. Lower the strength and go over it several times.

> To remove a whole object, the **AI** tab is easier: see [tutorial 6](06-erase-object.md).
"""),
("05-text", "Write on a photo", """
**Goal:** add a title, a date or a name. **Time:** 2 minutes.

- **Photo** tab, **Text** tool.
- Touch the photo where the text goes, then type (**1**).
- Choose the font, bold, italic, shadow and the colour.
- Set the **Size** (**2**) and the **Angle**. Drag the text to move it.
- Touch **Put on the photo** (**3**).

![Text on the photo](images/05-1.webp)

> Until it is placed, the text can be changed. Once placed, it is part of the photo: **Undo** removes it.

**With your own font**

- Download a font: a `.ttf`, `.otf` or `.zip` file.
- Touch **Add a font…** (**2**), then choose one or more files.
- The font is used at once and stays in the list (**1**). Long press its name to remove it.

![An added font](images/05-2.webp)

> Some fonts are free for personal use only: check their licence.
"""),
("06-erase-object", "Erase an object with AI", """
**Goal:** make an object or a person disappear; the AI rebuilds the background. **Time:** 2 minutes, computing included.

Everything is computed on the tablet. The very first time, the AI needs a moment to get ready.

## Step 1: select the object

- **AI** tab, **Touch** tool (**2**).
- Touch the object (**1**): all of it is coloured. Touching another object adds it.

![Two tyres selected](images/06-1.webp)

- If it takes too much: **Remove** (**3**), then touch the extra part.
- If it cannot find it: **Outline** the object, or paint it with the **Brush**.

## Step 2: erase

- Touch **Erase** (**4**) and wait: about 25 seconds on our test tablet.

![The tyres are gone](images/06-2.webp)

- **Undo** (**1**) brings the object back; the **eye** (**2**) compares with the photo before.

## If a trace is left

- **A shadow or a reflection**, as in this picture: paint it with the **Brush**, then **Erase** again.
- **A stain**: paint slightly beyond it and try again, or finish with **Clone** ([tutorial 4](04-retouch.md)).

A simple background (wall, sky, sea, grass) gives the best results. Behind a very large object, the AI has to invent: the
result may look blurred.
"""),
("07-upscale", "Enlarge an image (upscale)", """
**Goal:** give a small image more definition, to print it for instance. **Time:** a few minutes of computing.

- **AI** tab, then **Upscale ×2** (**1**) or **Upscale ×4** (**2**).
- Wait. **Stop** gives up without changing anything.

![The two Upscale buttons](images/07-1.webp)

**×2** doubles the width and the height; **×4** multiplies them by four. A greyed-out button means that the image is already too
large for the memory of the tablet.

> This is the longest computation: about 2 min 40 s to upscale a 1920 × 1080 image ×2 on our test tablet. It is better to
> **crop before enlarging**.
"""),
("08-draw", "Draw with a pen", """
**Goal:** choose a pencil and a colour, and draw. **You need:** preferably a pen; a finger or a mouse also works. **Time:**
10 minutes.

## Step 1: choose a pencil

- Open a blank page or a photo, then the **Drawing** tab. The **Draw** tool (**1**) is selected.
- Touch one of the 14 pencil families (**2**) and set its **Size** (**3**).

![The pencils](images/08-1.webp)

| For | Try |
|---|---|
| a sketch | Pencil, Charcoal |
| a clean line, ink | Pen, Ink pen, Calligraphy |
| solid colours | Marker, Gouache |
| soft colours | Pastel, Watercolour, Airbrush |

## Step 2: draw

- **Pressing** harder or lighter changes the line; **tilting** the pen widens the pencil and the charcoal.
- As soon as the pen is used, your hand can rest on the screen: it does not draw.
- The **Eraser** (**4**), the button of the pen or its own eraser rub out. With an **Opacity** below 100%, it rubs like a real
  eraser: each pass removes a little more, without lifting the pen, and pressing removes faster.
- A **resting hand** does nothing once the pen has been used. **Two fingers** apart move, zoom and turn the page. A short two-finger tap undoes, a three-finger tap redoes.

## Step 3: colours

- Further down the panel: ready-made colours (**2**), all the others in the square and the strip, and the **Recent** ones
  (**3**).
- Colour picker (**1**): then touch the image to pick its colour.

![The colours and the picker](images/08-2.webp)

## Choosing a type

Each family has its own types: 20 pencils (from 4H, very hard, to 8B, very soft, hatching, shading…), 22 pens (ballpoint, gel,
dotted, neon…), and 103 more, 145 in all.

![The types of a family](images/08-3.webp)

All the strokes at a glance: [the 145 pencils chart](../../images/crayons-en.webp).

- Touch a family (**1**): its types open below it. Touch it again, or touch **Types** (**2**), to put them away.
- Touch a type (**3**) to take it. Each keeps its own size and opacity, and the family remembers the last one used.
- **Size** goes down to 0.1: below 1, the line becomes lighter and lighter.

## Set up a pencil your way

- At the very bottom, **Steadier line** smooths out shaking.
- **Hold to straighten**: at the end of a stroke, keep the tip still for a moment. An almost straight line becomes straight, a
  curve becomes smooth. It is switched off in the same place.
- The button below it changes the pressure, the grain and the edge of the pencil, and can keep the result as your own pencil.

---

*The painting was made stroke by stroke by a script, with the brushes of the app. The scene is imaginary.*
"""),
("09-layers", "Layers", """
**Goal:** keep the sketch, the colours and the details apart, to correct one without the other. **Time:** 5 minutes.

A **layer** is a transparent sheet laid over the image. You draw on the selected one.

![The layers](images/09-1.webp)

- Touch **Layers** (**1**), then **+** (**2**) to add one.
- Touch a layer to work on it. The **eye** (**3**) hides or shows it.
- The arrows move it up or down; the other buttons duplicate it or merge it with the one below.
- **Layer opacity** (**4**) makes it more or less transparent, even an inserted image that still has its frame. **Photo opacity** does the same for the open photo: pale, it serves as a model to trace.

## A good habit

1. Sketch on **layer 1**.
2. Ink on a layer **above**.
3. Colour on a layer **in between**.
4. Hide the sketch at the end.

## Two useful settings

- **Blending** (**5**): with **Multiply**, the colour lets the line below show through.
- Paint only on what is already painted: to shade a shape without going over its edges.

## The opened photo

It is at the bottom of the list, named **Photo**.

- The **eye** hides or shows it; the **bin** deletes it and keeps the layers.
- **Make the photo a layer**: move it, erase it and blend it like the others.

## Remove the background

1. **Remove the photo's background…**, or **this layer's background…** for an inserted image.
2. Touch what you want to **keep**; **Add** and **Remove** correct the selection.
3. Touch **Remove the background**: the rest becomes transparent.

To keep the transparency: **Save**, **PNG without the paper**.

> The drawing never changes the photo, and **Undo** brings it back if it was deleted. On a blank page, the colour of the paper is chosen here;
> saving as PNG without the paper gives a transparent drawing.
"""),
("10-shapes-fill-symmetry", "Shapes, fill, symmetry", """
**Goal:** draw clean shapes, colour them, make a rosette. **Time:** 5 minutes.

## Shapes, then colour

- **Shapes** tool (**1**), then choose line, curve, arrow, rectangle (**2**), oval or triangle.
- Drag from one corner to the other. The line is that of the selected pencil.
- **Regular** (**3**) gives a true square or circle; **Filled** colours the inside.
- **Fill** tool (**4**): choose a colour, then touch the inside of a closed area.

![A house made with shapes](images/10-1.webp)

If the colour leaks out, there is a gap in the line: close it, or lower the **Tolerance**.

## Straight lines and curves

- **Line**: drag from one end to the other. With **Regular**, it snaps every 15 degrees (horizontal, vertical…).
- **Curve** (**1**): drag from the start to the end, then pull the white points (**2**) to bend the line. Pulling the line itself
  moves it.
- Touch beside it, or **Put down** (**3**): the curve is painted with the selected pencil. **Undo** gives it up.

![A curve to pull](images/10-3.webp)

## Symmetry

- With the **Draw** tool, scroll down to **Symmetry** and choose one of its four kinds, for instance **Rosette** (**1**).
- Draw on one side: the others follow by themselves.

![A rosette](images/10-2.webp)

Touch **None** to go back to normal drawing.

## Smudge

The **Smudge** tool spreads the colour of the layer, like a finger on charcoal or pastel.
"""),
("11-selection-image", "Move a part, insert an image", """
**Goal:** move, enlarge or turn a piece of the drawing, or lay another image on it. **Time:** 3 minutes.

- **Drawing** tab, choose the layer, then the **Select** tool (**1**).
- Circle the part you want: it comes loose.

![A loose piece](images/11-1.webp)

- Drag inside to move it, the corner to enlarge it, the handle at the top to turn it.
- **Copy** (**2**) leaves a copy behind; **Mirror** flips it.
- **Put down** (**3**), or a touch outside, sets it down.

You can also take the whole layer without circling it, or **Insert an image…** on a new layer: a logo, a model to follow…

> Nothing painted there? That part is on another layer. The selection only takes the selected layer.
"""),
("12-full-screen-settings", "Full screen and settings", """
**Goal:** adapt the app to your hand, your eyes and your equipment. **Time:** 3 minutes.

## Full screen

- Top right, the button with four arrows. Only the image and a small bar remain.

![Full screen](images/12-1.webp)

- Drag the bar by its handle (**1**): it stays where you leave it.
- **Tools** (**2**) and **Colour** (**3**) open a panel, which closes as soon as you draw.
- The last button (**4**) leaves full screen.

## Settings

- Top right, the **gear**.

![The settings](images/12-2.webp)

- Colour (**1**): seven to choose from. The light or dark theme follows the tablet.
- The whole interface (**2**), the text and the icons: larger or smaller.
- Drawing hand (**3**): for left-handed people, the tools move to the other side.
- Ways of working (**4**): finger, mouse, touchpad, keyboard and gestures can each be turned on or off. The pen always works.
- **Lock the image while drawing**: only the **Hand** tool moves it.
- **Lock page rotation**: two fingers no longer turn it. **Lock screen rotation**: the picture stays the same way up when the
  tablet is turned.

With a keyboard, **Shortcuts…** gives the list: **B** draw, **E** eraser, **I** colour picker, **Ctrl + Z** undo…
"""),
("13-another-ai", "Hand a photo to another AI (optional)", """
**Goal:** give a copy of your photo to the app of another AI (Gemini, ChatGPT…). **You need:** that app installed, with your own
account. **Time:** 5 minutes.

> **Off by default.** Without it, nothing leaves the tablet. Pixane has no link with these companies, receives nothing and is
> not responsible for what you send them.

## Step 1: turn it on, once

- **Settings**, at the very bottom: **Another AI**, then turn it on.
- Read the text, tick the box (**1**), confirm (**2**).

![Turning Another AI on](images/13-1.webp)

## Step 2: send

- **AI** tab, at the very bottom: **Another AI**.
- Look at the image: it is the exact copy that will be sent, with no location, date or device name.
- Tick the box (**1**), then choose the app (**2**).

![The image to send](images/13-2.webp)

## Step 3: bring the result back

- In the other app, write your request, then save the image you get.
- Open it in Pixane Photo with **Open**, or **share** it to Pixane Photo.

Do not send a photo of someone without their consent. To stop: turn it off in the **Settings**.
"""),
]
