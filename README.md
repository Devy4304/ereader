# Minecraft Ereader

## Reading

Install the mod and Fabric API on the client and server. Craft a battery with iron ingots above and below a copper ingot and redstone on either side. Craft the reader with iron ingots in the left and right columns, a glass pane at the top center, paper in the center, and a battery at the bottom center. The reader and battery are also available in the creative Tools & Utilities and Ingredients tabs, respectively. Put UTF-8 `.txt` and `.epub` files in the `ereader` folder in the Minecraft game directory (for a development run, `run\ereader`). Hold the reader and press `R` to open the library, then select a book. Use Refresh to discover newly added files.

Right-click while holding the reader to raise or lower it in first person. Use `[` and `]` to turn pages and `L` to toggle the frontlight. The keys can be changed in Controls. Reading positions are saved per book in `ereader/positions.properties` in the game directory and restored when reopening a book. The selected book and light are client-local and shared by all readers; the light is not saved. Use Style in the library to choose font, size and justification; positions after changing style are approximate. Small embedded raster images can appear inline; larger images use their own page. Image sizing is based on intrinsic dimensions rather than EPUB CSS. EPUB typography supports italics, relative font sizes and paragraph spacing from inline styles and a subset of embedded or linked CSS. Other CSS, embedded book fonts, DRM, external resources, SVG images, and documents requiring XML doctypes or DTD entities are not supported. Italics use Minecraft's synthetic slant, not a separate italic font file. The frontlight brightens the screen and content but does not illuminate the world.

Use the library's Reading Style menu to adjust frontlight brightness and warmth. These settings are saved; they apply only while the frontlight is on. At zero brightness the reader uses ambient light. Shader packs can change the appearance, and the screen may still darken depending on viewing direction.

Open the library and choose Contents to navigate the current EPUB's table of contents. Selecting a chapter closes the menu and saves the new reading position. Text files and EPUBs without a usable table of contents show an empty list.

Choose Close Book in the library to return to the sleep screen; reopening the book restores its saved page. To customize the sleep screen, put a PNG image at `ereader/screensaver.png` in the game directory (for an IDE run, `run\ereader\screensaver.png`). The image is fitted above the library prompt and displayed in grayscale. Changes are detected while the game is running; missing or invalid images use the built-in artwork.

To use custom TrueType fonts, put `.ttf` files in `ereader/fonts` in the game directory (for an IDE run, `run\ereader\fonts`). Open the library's Reading Style menu and cycle the Font button to choose one. Use Refresh fonts after adding or replacing files while the game is running. Fonts such as Bookerly are not included; use legally obtained font files.

For safety, EPUBs are limited to 1,024 spine items, 32 MiB of expanded spine content, 250,000 content nodes, and XML nesting depth 128, in addition to archive size limits. Images exceeding 4,096 pixels on either side or 16 million pixels are not displayed. Large or complex books may still take time and memory to load; use trusted files. Saved page numbers for other books may point to a different passage after changing reading style.

## Building

Use Java 25 and run `gradlew.bat build` on Windows.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.
