<div align="center">
  <img src="src/main/resources/assets/ereader/icon.png" alt="Minecraft Ereader icon" width="96">
  <h1>Minecraft Ereader</h1>
  <p><strong>Your library, wherever your adventure takes you.</strong></p>
  <p>Read your own EPUB and text files on a handheld reader, right inside Minecraft.</p>
  <p><strong>Minecraft 26.2</strong> · <strong>Fabric</strong> · <strong>CC0 1.0</strong></p>
  <p><a href="#getting-started">Get started</a> · <a href="#controls">Controls</a> · <a href="#library-and-reading-style">Customize</a> · <a href="#format-support-and-limitations">Compatibility</a></p>
</div>

![Illustration of an e-reader and a stack of books](docs/reader-banner.svg)

Raise your reader in first person, turn pages as you explore, and adjust the frontlight and typography to suit your surroundings. Text appears on the 3D item itself—not just in a menu.

## ![Features](docs/section-features.svg)

- **An in-world reader:** hold the reader in either hand and raise it for a closer view.
- **Your own library:** open local `.epub` and UTF-8 `.txt` files and navigate EPUB chapters from the table of contents.
- **Reading that feels like reading:** embedded raster images, inline symbols, italics, paragraph spacing, and supported relative font sizes.
- **Make it yours:** choose a font, adjust text size and justification, and customize frontlight brightness and warmth.
- **Pick up where you left off:** reading positions are saved per book, and closing a book returns the reader to a customizable sleep screen.
- **Survival-ready:** craft a battery and an e-reader, or find both in the creative inventory.

## ![Requirements and installation](docs/section-installation.svg)

- Minecraft **26.2**
- Fabric Loader **0.20.1 or newer**
- **Fabric API**
- Java **25 or newer**

Install the mod and Fabric API in your Minecraft instance's `mods` folder. For multiplayer, install them on both the server and participating clients. The mod also works in singleplayer.

Books are read from each player's local files; they are not transferred by the server.

<a name="getting-started"></a>
## ![Getting started](docs/section-started.svg)

1. Obtain an e-reader by crafting one or taking one from the creative **Tools & Utilities** tab.
2. Put `.epub` or UTF-8 `.txt` files in the `ereader` folder inside your Minecraft game directory. Create the folder if needed. For an IDE development launch, this is usually `run/ereader`.
3. Hold the reader and press **R** to open the library, then select a book. Use **Refresh** to find files added while the library is open.
4. Right-click to raise the reader and start reading.

### Controls

| Default | Action |
| --- | --- |
| Right-click | Raise or lower the reader |
| `R` | Open the library |
| `[` / `]` | Previous / next page |
| `L` | Toggle the frontlight |

Keyboard bindings can be changed in Minecraft's Controls settings. The raised main-hand reader is centered; the offhand reader stays to the side.

### Crafting

Craft a **battery** from iron ingots, a copper ingot and redstone dust:

| | | |
| --- | --- | --- |
| | <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> | |
| <img src="docs/items/redstone.png" alt="Redstone dust" title="Redstone dust" width="40"> | <img src="docs/items/copper_ingot.png" alt="Copper ingot" title="Copper ingot" width="40"> | <img src="docs/items/redstone.png" alt="Redstone dust" title="Redstone dust" width="40"> |
| | <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> | |

Then craft the **e-reader**:

| | | |
| --- | --- | --- |
| <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> | <img src="docs/items/glass_pane.png" alt="Glass pane" title="Glass pane" width="40"> | <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> |
| <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> | <img src="docs/items/paper.png" alt="Paper" title="Paper" width="40"> | <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> |
| <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> | <img src="docs/items/battery.svg" alt="Battery" title="Battery" width="40"> | <img src="docs/items/iron_ingot.png" alt="Iron ingot" title="Iron ingot" width="40"> |

The battery is also available in the creative **Ingredients** tab.

<a name="library-and-reading-style"></a>
## ![Library and reading style](docs/section-library.svg)

Open the library with **R** while holding the reader. Choose **Contents** to jump to a chapter in the current EPUB, or **Close Book** to return to the sleep screen. Text files and EPUBs without a usable table of contents have no chapter list.

In **Reading Style**, adjust the font, font size, justification, raised reader closeness, frontlight brightness, and warmth. Closeness applies to both hands, with 50% preserving the default position. Brightness and warmth apply only while the frontlight is on; at zero brightness the screen uses ambient light. The frontlight affects the reader, not the surrounding world. Shader packs can change its appearance, and the screen may darken depending on viewing direction.

Settings and per-book positions are stored locally. Changing reading style repaginates books, so saved page numbers can lead to a different passage. The selected book and frontlight state are shared by your readers on the client; the light's on/off state is not saved.

### Custom fonts

Place legally obtained `.ttf` files in `ereader/fonts` inside your game directory. Open **Reading Style** and use the **Font** button to select one. After adding or replacing fonts while the game is running, choose **Refresh fonts**; this reloads resources. Fonts such as Bookerly are not included.

### Custom sleep screen

Place a PNG at `ereader/screensaver.png` in your game directory. A **360 × 440** image is a good starting point; other sizes are fitted without cropping. The image is displayed in grayscale with the library prompt overlaid near the bottom. Changes are detected while the game is running; missing or invalid images fall back to the built-in artwork.

<a name="format-support-and-limitations"></a>
## ![Format support and limitations](docs/section-compatibility.svg)

EPUB support includes raster images and a subset of inline, embedded, and linked CSS for relative font sizes and paragraph spacing. Image placement uses intrinsic dimensions rather than EPUB CSS; small images can appear inline, while larger images may occupy a separate page. Italics use Minecraft's synthetic slant.

DRM, SVG images, embedded book fonts, external resources, and XML doctypes or DTD entities are not supported. Other EPUB styling may not be reproduced exactly.

Book and image size limits help protect against excessive resource use, but large or complex files can still take time and memory to load. Use trusted books. EPUBs are limited to 1,024 spine items, 32 MiB of expanded spine content, 250,000 content nodes, and XML nesting depth 128, in addition to archive size limits. Images exceeding 4,096 pixels on either side or 16 million pixels are not displayed.

## ![Building from source](docs/section-build.svg)

With Java 25 installed, run:

```shell
./gradlew build
```

On Windows, use `gradlew.bat build` instead. For IDE launches, use the `run/ereader` directory for books and customization files.

## ![License](docs/section-license.svg)

This project is available under [CC0 1.0 Universal](LICENSE). Fonts and books you supply are separate and may have their own licensing terms.
