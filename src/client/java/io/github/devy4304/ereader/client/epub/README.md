### EPUB parser

Call `EpubParser.parse(Path)` or `EpubParser.parse(InputStream)` to obtain an `EpubBook`.
The stream overload leaves the stream open. Both throw `IOException` for invalid,
unsupported, unsafe, or oversized input.

Iterate `book.blocks()` in order: `EpubBook.Text.text()` contains normalized text,
and `EpubBook.Image.path()` identifies an embedded resource in `book.images()`.
The image map contains defensive copies of the original encoded image bytes, not
decoded bitmaps. Text is collected from XHTML bodies, with structural breaks
represented by newlines; scripts and styles are omitted. Each spine document
ends a text block. This is not a full HTML or CSS renderer.

The parser accepts XHTML spine items and manifest images, rejects external resource
references and XML doctypes, and limits ZIPs to 4096 entries, 16 MiB per entry,
and 64 MiB total decompressed data. EPUBs requiring DTD entities, remote images,
or non-XHTML spine content are not supported.

The standalone test can be compiled and run from the project root (PowerShell):

```powershell
javac -d build\epub-standalone src\client\java\io\github\devy4304\ereader\client\epub\EpubBook.java src\client\java\io\github\devy4304\ereader\client\epub\EpubParser.java standalone-tests\EpubParserStandaloneTest.java
java -cp build\epub-standalone io.github.devy4304.ereader.client.epub.EpubParserStandaloneTest
```