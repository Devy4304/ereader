package io.github.devy4304.ereader.client.epub;

import io.github.devy4304.ereader.client.ReaderLayout;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;

/** Run directly with java; no test framework or Minecraft dependencies are required. */
public final class EpubParserStandaloneTest {
    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    private static Map<String, byte[]> book() {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("META-INF/container.xml", bytes("<container xmlns='urn:oasis:names:tc:opendocument:xmlns:container'><rootfiles><rootfile full-path='OPS/book.opf'/></rootfiles></container>"));
        entries.put("OPS/book.opf", bytes("<package xmlns='http://www.idpf.org/2007/opf'><manifest>"
                + "<item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='b' href='b.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='pic' href='images/a%20b.png' media-type='image/png'/>"
                + "</manifest><spine><itemref idref='b'/><itemref idref='a'/></spine></package>"));
        entries.put("OPS/a.xhtml", bytes("<html xmlns='http://www.w3.org/1999/xhtml'><body><p>Last</p></body></html>"));
        entries.put("OPS/b.xhtml", bytes("<html xmlns='http://www.w3.org/1999/xhtml'><head><title>hidden</title></head><body><p>Hello <b>world</b></p><img src='images/a%20b.png'/><p>After</p><script>hidden</script></body></html>"));
        entries.put("OPS/images/a b.png", new byte[] {1, 2, 3});
        return entries;
    }

    private static byte[] zip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static EpubBook parse(Map<String, byte[]> entries) throws IOException {
        return EpubParser.parse(new ByteArrayInputStream(zip(entries)));
    }

    private static void rejects(Map<String, byte[]> entries) throws Exception {
        try { parse(entries); throw new AssertionError("Expected IOException"); }
        catch (IOException expected) { }
    }

    private static void rejects(Map<String, byte[]> entries, String message) throws Exception {
        try { parse(entries); throw new AssertionError("Expected IOException: " + message); }
        catch (IOException expected) {
            if (!expected.getMessage().contains(message)) throw expected;
        }
    }

    public static void main(String[] args) throws Exception {
        EpubBook result = parse(book());
        if (!result.toc().isEmpty()) throw new AssertionError(result.toc());
        Map<String, byte[]> navigation = book();
        navigation.put("OPS/book.opf", bytes("<package><manifest>"
                + "<item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='b' href='b.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='nav' href='nav/toc.xhtml' media-type='application/xhtml+xml' properties='foo nav'/>"
                + "</manifest><spine><itemref idref='b'/><itemref idref='a'/></spine></package>"));
        navigation.put("OPS/b.xhtml", bytes("<html><body><p>First <span id='middle'>second</span></p></body></html>"));
        navigation.put("OPS/nav/toc.xhtml", bytes("<html xmlns:epub='http://www.idpf.org/2007/ops'><body>"
                + "<nav epub:type='landmarks'><ol><li><a href='../a.xhtml'>Ignore</a></li></ol></nav>"
                + "<nav epub:type='toc'><ol><li><a href='../b.xhtml#middle'>Chapter <b>One</b></a>"
                + "<ol><li><a href='../a.xhtml'>Next</a></li></ol></li><li><span>Group</span>"
                + "<ol><li><a href='../b.xhtml#missing'>Missing</a></li></ol></li></ol></nav></body></html>"));
        EpubBook navBook = parse(navigation);
        EpubBook.Target middle = new EpubBook.Target("OPS/b.xhtml", "middle");
        if (!navBook.toc().equals(List.of(new EpubBook.TocEntry("Chapter One", middle, List.of(
                new EpubBook.TocEntry("Next", new EpubBook.Target("OPS/a.xhtml", null), List.of()))),
                new EpubBook.TocEntry("Group", null, List.of(new EpubBook.TocEntry("Missing",
                        new EpubBook.Target("OPS/b.xhtml", "missing"), List.of())))))) throw new AssertionError(navBook.toc());
        if (!new EpubBook.Position(0, 6).equals(navBook.positions().get(middle))
                || !new EpubBook.Position(2, 0).equals(navBook.positions().get(new EpubBook.Target("OPS/a.xhtml", null)))
                || navBook.positions().containsKey(new EpubBook.Target("OPS/b.xhtml", "missing")))
            throw new AssertionError(navBook.positions());
        Map<String, byte[]> ncx = book();
        ncx.put("OPS/book.opf", bytes("<package><manifest><item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='b' href='b.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='pic' href='images/a%20b.png' media-type='image/png'/>"
                + "<item id='ncx' href='toc.ncx' media-type='application/x-dtbncx+xml'/>"
                + "</manifest><spine toc='ncx'><itemref idref='b'/><itemref idref='a'/></spine></package>"));
        ncx.put("OPS/toc.ncx", bytes("<ncx><navMap><navPoint><navLabel><text>First</text></navLabel>"
                + "<content src='b.xhtml'/><navPoint><navLabel><text>Second</text></navLabel>"
                + "<content src='a.xhtml#end'/></navPoint></navPoint></navMap></ncx>"));
        EpubBook ncxBook = parse(ncx);
        if (!ncxBook.toc().equals(List.of(new EpubBook.TocEntry("First", new EpubBook.Target("OPS/b.xhtml", null),
                List.of(new EpubBook.TocEntry("Second", new EpubBook.Target("OPS/a.xhtml", "end"), List.of()))))))
            throw new AssertionError(ncxBook.toc());
        try { ncxBook.toc().clear(); throw new AssertionError("mutable TOC"); }
        catch (UnsupportedOperationException expected) { }
        try { ncxBook.toc().getFirst().children().clear(); throw new AssertionError("mutable children"); }
        catch (UnsupportedOperationException expected) { }
        try { ncxBook.positions().clear(); throw new AssertionError("mutable positions"); }
        catch (UnsupportedOperationException expected) { }
        Map<String, byte[]> anchors = book();
        anchors.put("OPS/b.xhtml", bytes("<html><body><p>Before<img id='image' src='images/a%20b.png'/><span id='after'>After</span></p></body></html>"));
        EpubBook anchorBook = parse(anchors);
        if (!new EpubBook.Position(0, 6).equals(anchorBook.positions().get(new EpubBook.Target("OPS/b.xhtml", "image")))
                || !new EpubBook.Position(2, 0).equals(anchorBook.positions().get(new EpubBook.Target("OPS/b.xhtml", "after"))))
            throw new AssertionError(anchorBook.positions());
        navigation.put("OPS/b.xhtml", bytes("<html><body><p>First</p><p id='two words'>Second</p></body></html>"));
        navigation.put("OPS/nav/toc.xhtml", bytes("<html xmlns:epub='http://www.idpf.org/2007/ops'><body><nav epub:type='toc'>"
                + "<ol><li><a href='../b.xhtml#two%20words'>Second</a></li></ol></nav></body></html>"));
        EpubBook encoded = parse(navigation);
        EpubBook.Target second = encoded.toc().getFirst().target();
        if (!second.equals(new EpubBook.Target("OPS/b.xhtml", "two words"))
                || !new EpubBook.Position(0, 6).equals(encoded.positions().get(second)))
            throw new AssertionError(encoded.positions());
        navigation.put("OPS/nav/toc.xhtml", bytes("<html xmlns:epub='http://www.idpf.org/2007/ops'><nav epub:type='toc'>"
                + "<ol><li><a href='../../../escape'>Bad</a></li></ol></nav></html>"));
        rejects(navigation);
        if (!result.blocks().equals(List.of(new EpubBook.Text("Hello world\n"),
                new EpubBook.Image("OPS/images/a b.png"), new EpubBook.Text("\nAfter"), new EpubBook.ChapterBreak(), new EpubBook.Text("Last"))))
            throw new AssertionError(result.blocks());
        Map<String, byte[]> styled = book();
        styled.put("OPS/b.xhtml", bytes("<html><body><p>A <em>bc <span style='font-style: normal'>d</span> e</em> <span style='font-style: italic'>f</span></p></body></html>"));
        EpubBook.Text styledText = (EpubBook.Text) parse(styled).blocks().getFirst();
        if (!styledText.text().equals("A bc d e f") || !styledText.italics().equals(List.of(
                new EpubBook.ItalicRange(2, 5), new EpubBook.ItalicRange(6, 8), new EpubBook.ItalicRange(9, 10))))
            throw new AssertionError(styledText);
        Map<String, byte[]> formatting = book();
        formatting.put("OPS/b.xhtml", bytes("<html><head><style>.large { font-size: 150%; } p.spaced { margin-bottom: 1em; }</style></head>"
                + "<body><p class='spaced'>A <span class='large'>B<span style='font-size: 0.5em'>C</span></span></p>"
                + "<p id='next'>D</p></body></html>"));
        EpubBook formatted = parse(formatting);
        EpubBook.Text formattedText = (EpubBook.Text) formatted.blocks().getFirst();
        if (!formattedText.text().equals("A BC\n\nD") || !formattedText.fontSizes().equals(List.of(
                new EpubBook.FontSizeRange(2, 3, 1.5), new EpubBook.FontSizeRange(3, 4, 0.75)))
                || !new EpubBook.Position(0, 6).equals(formatted.positions().get(new EpubBook.Target("OPS/b.xhtml", "next"))))
            throw new AssertionError(formattedText + " " + formatted.positions());
        try { formattedText.fontSizes().clear(); throw new AssertionError("mutable font sizes"); }
        catch (UnsupportedOperationException expected) { }
        formatting.put("OPS/b.xhtml", bytes("<html><head><style>span { font-size: 200%; } .x { font-size: 150%; }</style></head>"
                + "<body><p><span class='x' style='font-size: 50%'>A <img src='images/a%20b.png'/> B </span></p>"
                + "<p style='margin-top: 0; font-size: -1em'>C</p></body></html>"));
        EpubBook imageFormatting = parse(formatting);
        EpubBook.Text beforeImage = (EpubBook.Text) imageFormatting.blocks().get(0);
        EpubBook.Text afterImage = (EpubBook.Text) imageFormatting.blocks().get(2);
        if (!beforeImage.fontSizes().equals(List.of(new EpubBook.FontSizeRange(0, 2, 0.5)))
                || !afterImage.text().equals(" B\nC")
                || !afterImage.fontSizes().equals(List.of(new EpubBook.FontSizeRange(0, 2, 0.5))))
            throw new AssertionError(imageFormatting.blocks());
        Map<String, byte[]> linked = book();
        linked.put("OPS/styles/book.css", bytes(".x { font-size: 150%; } p { margin-bottom: 1em; }"));
        linked.put("OPS/b.xhtml", bytes("<html><head><style>.x { font-size: 200%; }</style>"
                + "<link rel='alternate stylesheet' href='styles/book.css'/>"
                + "<style>.x { font-size: 125%; }</style></head><body><p><span class='x'>A</span></p>"
                + "<p id='next'>B</p></body></html>"));
        EpubBook linkedBook = parse(linked);
        EpubBook.Text linkedText = (EpubBook.Text) linkedBook.blocks().getFirst();
        if (!linkedText.text().equals("A\n\nB") || !linkedText.fontSizes().equals(List.of(new EpubBook.FontSizeRange(0, 1, 1.25)))
                || !new EpubBook.Position(0, 3).equals(linkedBook.positions().get(new EpubBook.Target("OPS/b.xhtml", "next"))))
            throw new AssertionError(linkedBook.blocks() + " " + linkedBook.positions());
        linked.put("OPS/styles/my book.css", bytes(".x { font-size: 150%; font-style: italic; }"));
        linked.put("OPS/b.xhtml", bytes("<html><head><link rel='StyleSheet' href='styles/my%20book.css'/></head>"
                + "<body><p><span class='x'>A</span></p></body></html>"));
        linkedText = (EpubBook.Text) parse(linked).blocks().getFirst();
        if (!linkedText.fontSizes().equals(List.of(new EpubBook.FontSizeRange(0, 1, 1.5)))
                || !linkedText.italics().equals(List.of(new EpubBook.ItalicRange(0, 1))))
            throw new AssertionError(linkedText);
        linked.put("OPS/styles/large.css", bytes(" ".repeat(262145) + "p { margin-bottom: 1em; }"));
        linked.put("OPS/b.xhtml", bytes("<html><head><link rel='stylesheet' href='https://example.com/a.css'/>"
                + "<link rel='stylesheet' href='../../escape.css'/><link rel='stylesheet' href='missing.css'/>"
                + "<link rel='notstylesheet' href='styles/book.css'/><link rel='stylesheet' href='styles/large.css'/>"
                + "</head><body><p>A</p><p>B</p></body></html>"));
        if (!((EpubBook.Text) parse(linked).blocks().getFirst()).text().equals("A\nB"))
            throw new AssertionError("unsafe or unrelated stylesheet applied");
        ReaderLayout styledLayout = new ReaderLayout(5, 10, String::length);
        int offset = 0;
        for (EpubBook.ItalicRange range : styledText.italics()) {
            styledLayout.addInlineText(styledText.text().substring(offset, range.start()));
            styledLayout.addInlineText(styledText.text().substring(range.start(), range.end()), true);
            offset = range.end();
        }
        styledLayout.addInlineText(styledText.text().substring(offset));
        var styledLines = styledLayout.finish().getFirst().lines();
        if (styledLines.size() != 2 || !styledLines.getFirst().runs().get(1).italic()
                || !styledLines.get(1).runs().getLast().italic()) throw new AssertionError(styledLines);
        Map<String, byte[]> inline = book();
        inline.put("OPS/b.xhtml", bytes("<html><body><p>Before <img src='images/a%20b.png'/> after<img src='images/a%20b.png'/>!</p></body></html>"));
        if (!parse(inline).blocks().equals(List.of(new EpubBook.Text("Before "), new EpubBook.Image("OPS/images/a b.png"),
                new EpubBook.Text(" after"), new EpubBook.Image("OPS/images/a b.png"), new EpubBook.Text("!"), new EpubBook.ChapterBreak(), new EpubBook.Text("Last"))))
            throw new AssertionError(parse(inline).blocks());
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB), "png", png);
        inline.put("OPS/images/a b.png", png.toByteArray());
        EpubBook mixed = parse(inline);
        ReaderLayout mixedLayout = new ReaderLayout(100, 10, String::length);
        Map<String, byte[]> mixedImages = mixed.images();
        for (EpubBook.Block block : mixed.blocks()) {
            if (block instanceof EpubBook.Text text) mixedLayout.addInlineText(text.text());
            else if (block instanceof EpubBook.Image image) mixedLayout.addInlineImage(mixedImages.get(image.path()), 2);
            else if (block instanceof EpubBook.ChapterBreak) mixedLayout.addChapterBreak();
        }
        var mixedLines = mixedLayout.finish().get(0).lines();
        if (mixedLines.size() != 2 || mixedLines.get(0).runs().size() != 5 || !mixedLines.get(1).text().equals("Last"))
            throw new AssertionError(mixedLines);
        result.images().get("OPS/images/a b.png")[0] = 9;
        if (result.images().get("OPS/images/a b.png")[0] != 1) throw new AssertionError("mutable image");
        Map<String, byte[]> breaks = book();
        breaks.put("OPS/b.xhtml", bytes("<html><body>\n <p>A<br/><br/>B</p>\n <p>C</p>\n</body></html>"));
        EpubBook brokenLines = parse(breaks);
        if (!brokenLines.blocks().equals(List.of(new EpubBook.Text("A\n\nB\nC"), new EpubBook.ChapterBreak(), new EpubBook.Text("Last"))))
            throw new AssertionError(brokenLines.blocks());
        ReaderLayout layout = new ReaderLayout(20, 2, String::length);
        for (EpubBook.Block block : brokenLines.blocks()) {
            if (block instanceof EpubBook.Text text) layout.addText(text.text());
        }
        var pages = layout.finish();
        if (!pages.stream().map(page -> page.lines().stream().map(ReaderLayout.Line::text).toList()).toList()
                .equals(List.of(List.of("A", ""), List.of("B", "C"), List.of("Last"))))
            throw new AssertionError(pages);
        breaks.put("OPS/b.xhtml", bytes("<html><body><p><br/>A<br/></p></body></html>"));
        if (!parse(breaks).blocks().get(0).equals(new EpubBook.Text("\nA\n")))
            throw new AssertionError(parse(breaks).blocks());
        breaks.put("OPS/b.xhtml", bytes("<html><body><p>One\u0085two</p></body></html>"));
        EpubBook unicodeSpace = parse(breaks);
        if (!unicodeSpace.blocks().get(0).equals(new EpubBook.Text("One two")))
            throw new AssertionError(unicodeSpace.blocks());
        ReaderLayout unicodeLayout = new ReaderLayout(20, 1, String::length);
        unicodeLayout.addText(((EpubBook.Text) unicodeSpace.blocks().get(0)).text());
        if (unicodeLayout.finish().size() != 1) throw new AssertionError(unicodeLayout.finish());
        Map<String, byte[]> invalid = book();
        invalid.put("OPS/b.xhtml", bytes("<!DOCTYPE html [<!ENTITY x SYSTEM 'file:///secret'>]><html><body>&x;</body></html>"));
        rejects(invalid);
        invalid = book();
        invalid.remove("OPS/a.xhtml");
        rejects(invalid);
        invalid = book();
        invalid.put("../escape", bytes("x"));
        rejects(invalid);
        invalid = book();
        invalid.put("large", new byte[16 * 1024 * 1024 + 1]);
        rejects(invalid);
        Map<String, byte[]> repeated = book();
        repeated.put("OPS/book.opf", bytes("<package><manifest><item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "</manifest><spine>" + "<itemref idref='a'/>".repeat(1025) + "</spine></package>"));
        rejects(repeated, "Too many EPUB spine items");
        repeated.put("OPS/book.opf", bytes("<package><manifest><item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "</manifest><spine>" + "<itemref idref='a'/>".repeat(1024) + "</spine></package>"));
        if (parse(repeated).blocks().size() != 2047) throw new AssertionError("repeated spine order");
        repeated.put("OPS/book.opf", bytes("<package><manifest><item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "</manifest><spine>" + "<itemref idref='a'/>".repeat(33) + "</spine></package>"));
        repeated.put("OPS/a.xhtml", bytes("<html><body>" + "x".repeat(1024 * 1024) + "</body></html>"));
        rejects(repeated, "EPUB spine exceeds expansion limit");
        repeated.put("OPS/book.opf", bytes("<package><manifest><item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "</manifest><spine>" + "<itemref idref='a'/>".repeat(3) + "</spine></package>"));
        repeated.put("OPS/a.xhtml", bytes("<html><body>" + "<span>x</span>".repeat(42000) + "</body></html>"));
        rejects(repeated, "EPUB content exceeds node limit");
        Map<String, byte[]> deep = book();
        deep.put("OPS/b.xhtml", bytes("<html><body>" + "<span>".repeat(126) + "x" + "</span>".repeat(126) + "</body></html>"));
        if (!parse(deep).blocks().getFirst().equals(new EpubBook.Text("x"))) throw new AssertionError("depth limit boundary");
        deep.put("OPS/b.xhtml", bytes("<html><body>" + "<span>".repeat(128) + "x" + "</span>".repeat(128) + "</body></html>"));
        rejects(deep, "Invalid or unsafe EPUB XML");
        Map<String, byte[]> deepNav = book();
        deepNav.put("OPS/book.opf", bytes("<package><manifest><item id='a' href='a.xhtml' media-type='application/xhtml+xml'/>"
                + "<item id='nav' href='nav.xhtml' media-type='application/xhtml+xml' properties='nav'/>"
                + "</manifest><spine><itemref idref='a'/></spine></package>"));
        deepNav.put("OPS/nav.xhtml", bytes("<html xmlns:epub='http://www.idpf.org/2007/ops'><nav epub:type='toc'>"
                + "<ol><li><ol>".repeat(70) + "</ol></li></ol>".repeat(70) + "</nav></html>"));
        rejects(deepNav, "Invalid or unsafe EPUB XML");
        ncx.put("OPS/toc.ncx", bytes("<ncx><navMap>" + "<navPoint>".repeat(127)
                + "</navPoint>".repeat(127) + "</navMap></ncx>"));
        rejects(ncx, "Invalid or unsafe EPUB XML");
        System.out.println("EPUB standalone tests passed");
    }
}