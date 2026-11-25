package io.github.devy4304.ereader.client.epub;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/** Standalone EPUB reader. No network or filesystem resources are resolved from the book. */
public final class EpubParser {
    private static final int MAX_ENTRIES = 4096;
    private static final int MAX_ENTRY_BYTES = 16 * 1024 * 1024;
    private static final int MAX_TOTAL_BYTES = 64 * 1024 * 1024;
    private static final int MAX_SPINE_ITEMS = 1024;
    private static final int MAX_SPINE_BYTES = 32 * 1024 * 1024;
    private static final int MAX_CONTENT_NODES = 250_000;
    private static final int MAX_XML_DEPTH = 128;

    private EpubParser() {}

    /** Parses a book from disk. Malformed, unsafe, or oversized books throw IOException. */
    public static EpubBook parse(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            return parse(input);
        }
    }

    /** Parses a book without closing the caller's stream. */
    public static EpubBook parse(InputStream input) throws IOException {
        Map<String, byte[]> entries = readEntries(input);
        Document container = xml(required(entries, "META-INF/container.xml"));
        NodeList roots = container.getElementsByTagNameNS("*", "rootfile");
        if (roots.getLength() == 0) throw new IOException("EPUB container has no rootfile");
        String opfPath = resolve("", ((Element) roots.item(0)).getAttribute("full-path"));
        Document opf = xml(required(entries, opfPath));
        Map<String, Item> manifest = new HashMap<>();
        Map<String, byte[]> images = new LinkedHashMap<>();
        Item nav = null;
        NodeList items = opf.getElementsByTagNameNS("*", "item");
        for (int i = 0; i < items.getLength(); i++) {
            Element element = (Element) items.item(i);
            String id = element.getAttribute("id");
            String path = resolve(opfPath, element.getAttribute("href"));
            String type = element.getAttribute("media-type");
            Item item = new Item(path, type);
            if (id.isEmpty() || manifest.putIfAbsent(id, item) != null)
                throw new IOException("Missing or duplicate manifest ID: " + id);
            if (hasToken(element.getAttribute("properties"), "nav") && nav == null) nav = item;
            if (type.startsWith("image/")) images.put(path, required(entries, path));
        }
        List<EpubBook.Block> blocks = new ArrayList<>();
        Map<EpubBook.Target, EpubBook.Position> positions = new LinkedHashMap<>();
        NodeList spine = opf.getElementsByTagNameNS("*", "itemref");
        if (spine.getLength() > MAX_SPINE_ITEMS) throw new IOException("Too many EPUB spine items");
        int spineBytes = 0;
        int[] contentNodes = {0};
        for (int i = 0; i < spine.getLength(); i++) {
            if (i > 0) blocks.add(new EpubBook.ChapterBreak());
            String id = ((Element) spine.item(i)).getAttribute("idref");
            Item item = manifest.get(id);
            if (item == null) throw new IOException("Unknown spine item: " + id);
            if (!item.type.equals("application/xhtml+xml"))
                throw new IOException("Unsupported spine media type: " + item.type);
            byte[] chapterBytes = required(entries, item.path);
            if (chapterBytes.length > MAX_SPINE_BYTES - spineBytes) throw new IOException("EPUB spine exceeds expansion limit");
            spineBytes += chapterBytes.length;
            Document chapter = xml(chapterBytes);
            NodeList bodies = chapter.getElementsByTagNameNS("*", "body");
            if (bodies.getLength() == 0) throw new IOException("XHTML has no body: " + item.path);
            positions.putIfAbsent(new EpubBook.Target(item.path, null), new EpubBook.Position(blocks.size(), 0));
            Content content = new Content(blocks, images, item.path, positions, chapter, entries, contentNodes);
            content.walk(bodies.item(0));
            content.flush();
        }
        positions.replaceAll((target, position) -> {
            int index = position.blockIndex();
            int limit = index < blocks.size() && blocks.get(index) instanceof EpubBook.Text text ? text.text().length() : 0;
            return new EpubBook.Position(index, Math.min(position.offset(), limit));
        });
        List<EpubBook.TocEntry> toc = nav == null ? null : navToc(xml(required(entries, nav.path)), nav.path);
        if (toc == null) {
            NodeList spines = opf.getElementsByTagNameNS("*", "spine");
            String id = spines.getLength() == 0 ? "" : ((Element) spines.item(0)).getAttribute("toc");
            Item ncx = manifest.get(id);
            toc = ncx == null ? List.of() : ncxToc(xml(required(entries, ncx.path)), ncx.path);
        }
        return new EpubBook(blocks, images, toc, positions);
    }

    private record Item(String path, String type) {}

    private static boolean hasToken(String value, String token) {
        for (String part : value.trim().split("\\s+")) if (part.equals(token)) return true;
        return false;
    }

    private static String name(Element element) {
        return element.getLocalName() == null ? element.getTagName() : element.getLocalName();
    }

    private static Element child(Element parent, String name) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling())
            if (node instanceof Element element && name(element).equals(name)) return element;
        return null;
    }

    private static String label(Element element) {
        return element == null ? "" : element.getTextContent().replaceAll("\\s+", " ").trim();
    }

    private static List<EpubBook.TocEntry> navToc(Document document, String base) throws IOException {
        NodeList nodes = document.getElementsByTagNameNS("*", "nav");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element nav = (Element) nodes.item(i);
            if (hasToken(nav.getAttributeNS("http://www.idpf.org/2007/ops", "type"), "toc")) {
                Element list = child(nav, "ol");
                return list == null ? List.of() : navList(list, base);
            }
        }
        return null;
    }

    private static List<EpubBook.TocEntry> navList(Element list, String base) throws IOException {
        List<EpubBook.TocEntry> result = new ArrayList<>();
        for (Node node = list.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (!(node instanceof Element li) || !name(li).equals("li")) continue;
            Element link = child(li, "a");
            Element heading = link == null ? child(li, "span") : link;
            Element nested = child(li, "ol");
            EpubBook.Target target = link == null || link.getAttribute("href").isEmpty() ? null : target(base, link.getAttribute("href"));
            result.add(new EpubBook.TocEntry(label(heading), target, nested == null ? List.of() : navList(nested, base)));
        }
        return result;
    }

    private static List<EpubBook.TocEntry> ncxToc(Document document, String base) throws IOException {
        NodeList maps = document.getElementsByTagNameNS("*", "navMap");
        return maps.getLength() == 0 ? List.of() : ncxList((Element) maps.item(0), base);
    }

    private static List<EpubBook.TocEntry> ncxList(Element parent, String base) throws IOException {
        List<EpubBook.TocEntry> result = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (!(node instanceof Element point) || !name(point).equals("navPoint")) continue;
            Element navLabel = child(point, "navLabel");
            Element content = child(point, "content");
            String src = content == null ? "" : content.getAttribute("src");
            result.add(new EpubBook.TocEntry(label(navLabel), src.isEmpty() ? null : target(base, src), ncxList(point, base)));
        }
        return result;
    }

    private static EpubBook.Target target(String base, String reference) throws IOException {
        try {
            URI uri = new URI(reference);
            if (uri.isAbsolute() || uri.getRawAuthority() != null || uri.getRawQuery() != null)
                throw new IOException("Invalid EPUB target: " + reference);
            String path = uri.getRawPath();
            String resolved = path == null || path.isEmpty() ? base : resolve(base, reference);
            String fragment = uri.getFragment();
            return new EpubBook.Target(resolved, fragment == null || fragment.isEmpty() ? null : fragment);
        } catch (URISyntaxException e) {
            throw new IOException("Invalid EPUB target: " + reference, e);
        }
    }

    private static Map<String, byte[]> readEntries(InputStream input) throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        // Do not close ZipInputStream: the caller retains ownership of input.
        ZipInputStream zip = new ZipInputStream(input);
        ZipEntry entry;
        int count = 0, total = 0;
        byte[] buffer = new byte[8192];
        while ((entry = zip.getNextEntry()) != null) {
            if (++count > MAX_ENTRIES) throw new IOException("Too many ZIP entries");
            String name = archivePath(entry.getName());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            int n;
            while ((n = zip.read(buffer)) != -1) {
                if (n > MAX_ENTRY_BYTES - out.size() || n > MAX_TOTAL_BYTES - total)
                    throw new IOException("EPUB exceeds decompressed size limit");
                out.write(buffer, 0, n);
                total += n;
            }
            if (!entry.isDirectory() && entries.putIfAbsent(name, out.toByteArray()) != null)
                throw new IOException("Duplicate ZIP entry: " + name);
        }
        return entries;
    }

    private static byte[] required(Map<String, byte[]> entries, String name) throws IOException {
        byte[] data = entries.get(name);
        if (data == null) throw new IOException("Missing EPUB resource: " + name);
        return data;
    }

    private static Document xml(byte[] bytes) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setAttribute("http://www.oracle.com/xml/jaxp/properties/maxElementDepth", MAX_XML_DEPTH);
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() {
                @Override public void fatalError(org.xml.sax.SAXParseException e) throws SAXException { throw e; }
            });
            return builder.parse(new ByteArrayInputStream(bytes));
        } catch (ParserConfigurationException | SAXException | IllegalArgumentException e) {
            throw new IOException("Invalid or unsafe EPUB XML", e);
        }
    }

    private static String resolve(String base, String reference) throws IOException {
        try {
            URI uri = new URI(reference);
            if (uri.isAbsolute() || uri.getRawAuthority() != null || uri.getRawQuery() != null || uri.getRawPath() == null || uri.getRawPath().isEmpty())
                throw new IOException("Invalid EPUB resource reference: " + reference);
            String path = uri.getPath();
            if (path.startsWith("/")) throw new IOException("Absolute EPUB resource path");
            int slash = base.lastIndexOf('/');
            return archivePath((slash < 0 ? "" : base.substring(0, slash + 1)) + path);
        } catch (URISyntaxException e) {
            throw new IOException("Invalid EPUB resource reference: " + reference, e);
        }
    }

    private static String archivePath(String path) throws IOException {
        if (path.startsWith("/") || path.indexOf('\\') >= 0 || path.indexOf('\0') >= 0)
            throw new IOException("Unsafe EPUB path: " + path);
        List<String> parts = new ArrayList<>();
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (parts.isEmpty()) throw new IOException("EPUB path escapes archive: " + path);
                parts.remove(parts.size() - 1);
            } else parts.add(part);
        }
        if (parts.isEmpty()) throw new IOException("Empty EPUB path");
        return String.join("/", parts);
    }

    private static final class Content {
        private record Rule(String selector, String declarations, int specificity) {}
        private static final Pattern SELECTOR = Pattern.compile("(?:(\\w[\\w-]*))?(?:([.#])([\\w-]+))?");
        private final List<EpubBook.Block> blocks;
        private final Map<String, byte[]> images;
        private final String base;
        private final Map<EpubBook.Target, EpubBook.Position> positions;
        private final StringBuilder text = new StringBuilder();
        private final List<EpubBook.ItalicRange> italics = new ArrayList<>();
        private final List<EpubBook.FontSizeRange> fontSizes = new ArrayList<>();
        private final List<Rule> rules = new ArrayList<>();
        private final int[] contentNodes;
        private boolean italic;
        private double fontSize = 1;
        private boolean pendingSpacing;
        private boolean structuralNewline;
        private boolean afterImage;

        Content(List<EpubBook.Block> blocks, Map<String, byte[]> images, String base, Map<EpubBook.Target, EpubBook.Position> positions, Document chapter, Map<String, byte[]> entries, int[] contentNodes) {
            this.blocks = blocks;
            this.images = images;
            this.base = base;
            this.positions = positions;
            this.contentNodes = contentNodes;
            NodeList elements = chapter.getElementsByTagNameNS("*", "*");
            int totalCss = 0;
            for (int i = 0; i < elements.getLength() && rules.size() < 512; i++) {
                Element element = (Element) elements.item(i);
                String css;
                if (name(element).equalsIgnoreCase("style")) css = element.getTextContent();
                else if (name(element).equalsIgnoreCase("link")
                        && hasToken(element.getAttribute("rel").toLowerCase(Locale.ROOT), "stylesheet")) {
                    byte[] data;
                    try { data = entries.get(resolve(base, element.getAttribute("href"))); }
                    catch (IOException e) { continue; }
                    if (data == null || data.length > 262144) continue;
                    css = new String(data, StandardCharsets.UTF_8);
                } else continue;
                if (css.length() > 262144 || css.length() > 1048576 - totalCss) continue;
                totalCss += css.length();
                StringBuilder clean = new StringBuilder();
                int pos = 0;
                while (pos < css.length()) {
                    int comment = css.indexOf("/*", pos);
                    if (comment < 0) { clean.append(css, pos, css.length()); break; }
                    clean.append(css, pos, comment);
                    int end = css.indexOf("*/", comment + 2);
                    if (end < 0) break;
                    pos = end + 2;
                }
                css = clean.toString();
                int start = 0;
                while (start < css.length()) {
                    int open = css.indexOf('{', start);
                    if (open < 0) break;
                    int close = css.indexOf('}', open + 1);
                    if (close < 0) break;
                    String selectors = css.substring(start, open);
                    String body = css.substring(open + 1, close);
                    start = close + 1;
                    if (body.indexOf('{') >= 0) continue;
                    for (String part : selectors.split(",")) {
                        if (rules.size() >= 512) break;
                        String selector = part.trim();
                        Matcher simple = SELECTOR.matcher(selector);
                        if (!simple.matches() || selector.isEmpty()) continue;
                        int specificity = (simple.group(1) == null ? 0 : 1)
                                + (simple.group(2) == null ? 0 : simple.group(2).equals("#") ? 100 : 10);
                        rules.add(new Rule(selector, body, specificity));
                    }
                }
            }
        }

        private Map<String, String> styles(Element element) {
            Map<String, String> result = new HashMap<>();
            Map<String, Integer> priorities = new HashMap<>();
            for (Rule rule : rules) {
                Matcher match = SELECTOR.matcher(rule.selector());
                if (!match.matches()) continue;
                if (match.group(1) != null && !name(element).equalsIgnoreCase(match.group(1))) continue;
                if (match.group(2) != null && (match.group(2).equals("#")
                        ? !element.getAttribute("id").equals(match.group(3))
                        : !hasToken(element.getAttribute("class"), match.group(3)))) continue;
                declarations(result, priorities, rule.declarations(), rule.specificity());
            }
            declarations(result, priorities, element.getAttribute("style"), 1000);
            return result;
        }

        private void declarations(Map<String, String> result, Map<String, Integer> priorities, String css, int priority) {
            for (String declaration : css.split(";")) {
                String[] parts = declaration.split(":", 2);
                if (parts.length != 2) continue;
                String property = parts[0].trim().toLowerCase(Locale.ROOT);
                String value = parts[1].trim().toLowerCase(Locale.ROOT);
                if (priority >= priorities.getOrDefault(property, -1)) {
                    result.put(property, value);
                    priorities.put(property, priority);
                }
            }
        }

        private Double relative(String value) {
            if (value == null) return null;
            try {
                double factor;
                if (value.endsWith("em")) factor = Double.parseDouble(value.substring(0, value.length() - 2));
                else if (value.endsWith("%")) factor = Double.parseDouble(value.substring(0, value.length() - 1)) / 100;
                else if (value.equals("0")) factor = 0;
                else return null;
                return Double.isFinite(factor) && factor >= 0 && factor <= 100 ? factor : null;
            } catch (NumberFormatException e) { return null; }
        }

        private boolean spacing(Map<String, String> style, String side) {
            Double value = relative(style.get("margin-" + side));
            if (value == null) {
                String shorthand = style.get("margin");
                if (shorthand != null) {
                    String[] values = shorthand.trim().split("\\s+");
                    if (values.length <= 4) value = relative(values[side.equals("top") || values.length < 3 ? 0 : 2]);
                }
            }
            return value != null && value > 0;
        }

        void walk(Node node) throws IOException {
            if (++contentNodes[0] > MAX_CONTENT_NODES) throw new IOException("EPUB content exceeds node limit");
            if (node.getNodeType() == Node.TEXT_NODE || node.getNodeType() == Node.CDATA_SECTION_NODE) {
                int start = text.length();
                String value = node.getNodeValue();
                for (int i = 0; i < value.length(); i++) {
                    char c = value.charAt(i);
                    if (Character.isWhitespace(c) || c == '\u0085') {
                        if ((text.length() > 0 && !Character.isWhitespace(text.charAt(text.length() - 1))) || (text.length() == 0 && afterImage)) text.append(' ');
                    } else {
                        text.append(c);
                        structuralNewline = false;
                        afterImage = false;
                    }
                }
                if (italic && text.length() > start) italics.add(new EpubBook.ItalicRange(start, text.length()));
                if (fontSize != 1 && text.length() > start) fontSizes.add(new EpubBook.FontSizeRange(start, text.length(), fontSize));
                return;
            }
            if (node.getNodeType() != Node.ELEMENT_NODE) return;
            Element element = (Element) node;
            String name = element.getLocalName() == null ? element.getTagName() : element.getLocalName();
            if (name.equalsIgnoreCase("script") || name.equalsIgnoreCase("style")) return;
            boolean boundary = name.matches("(?i)p|div|section|article|h[1-6]|li|tr|blockquote");
            Map<String, String> style = styles(element);
            if (boundary) {
                newline();
                if (name.equalsIgnoreCase("p") && (pendingSpacing || spacing(style, "top"))
                        && text.length() > 0 && text.charAt(text.length() - 1) == '\n'
                        && (text.length() < 2 || text.charAt(text.length() - 2) != '\n')) text.append('\n');
                if (name.equalsIgnoreCase("p")) pendingSpacing = false;
            }
            String id = element.getAttribute("id");
            if (id.isEmpty()) id = element.getAttributeNS("http://www.w3.org/XML/1998/namespace", "id");
            if (!id.isEmpty()) positions.putIfAbsent(new EpubBook.Target(base, id), new EpubBook.Position(blocks.size(), text.length()));
            if (name.equalsIgnoreCase("br")) {
                trimTrailingSpace();
                text.append('\n');
                structuralNewline = false;
                return;
            }
            if (name.equalsIgnoreCase("img") || name.equalsIgnoreCase("image")) {
                String ref = element.getAttribute("src");
                if (ref.isEmpty()) ref = element.getAttribute("href");
                if (ref.isEmpty()) ref = element.getAttributeNS("http://www.w3.org/1999/xlink", "href");
                String path = resolve(base, ref);
                if (!images.containsKey(path)) throw new IOException("Image not in manifest: " + path);
                flushInline();
                blocks.add(new EpubBook.Image(path));
                afterImage = true;
                return;
            }
            boolean previousItalic = italic;
            double previousSize = fontSize;
            if (name.equalsIgnoreCase("i") || name.equalsIgnoreCase("em")) italic = true;
            String fontStyle = style.get("font-style");
            if ("normal".equals(fontStyle)) italic = false;
            else if ("italic".equals(fontStyle) || "oblique".equals(fontStyle)) italic = true;
            Double size = relative(style.get("font-size"));
            if (size != null && size > 0 && fontSize * size <= 100) fontSize *= size;
            for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) walk(child);
            italic = previousItalic;
            fontSize = previousSize;
            if (boundary) newline();
            if (name.equalsIgnoreCase("p")) pendingSpacing = spacing(style, "bottom");
        }

        private void newline() {
            trimTrailingSpace();
            if ((text.length() > 0 && text.charAt(text.length() - 1) != '\n') || (text.length() == 0 && afterImage)) {
                text.append('\n');
                structuralNewline = true;
                afterImage = false;
            }
        }

        private void trimTrailingSpace() {
            while (text.length() > 0 && text.charAt(text.length() - 1) == ' ') text.setLength(text.length() - 1);
            for (int i = italics.size() - 1; i >= 0; i--) {
                EpubBook.ItalicRange range = italics.get(i);
                if (range.start() >= text.length()) italics.remove(i);
                else if (range.end() > text.length()) italics.set(i, new EpubBook.ItalicRange(range.start(), text.length()));
            }
            for (int i = fontSizes.size() - 1; i >= 0; i--) {
                EpubBook.FontSizeRange range = fontSizes.get(i);
                if (range.start() >= text.length()) fontSizes.remove(i);
                else if (range.end() > text.length()) fontSizes.set(i, new EpubBook.FontSizeRange(range.start(), text.length(), range.scale()));
            }
        }

        private void flushInline() {
            addTextBlock();
            text.setLength(0);
            italics.clear();
            fontSizes.clear();
            structuralNewline = false;
        }

        void flush() {
            trimTrailingSpace();
            if (structuralNewline) text.setLength(text.length() - 1);
            addTextBlock();
            text.setLength(0);
            italics.clear();
            fontSizes.clear();
            structuralNewline = false;
        }

        private void addTextBlock() {
            if (text.isEmpty()) return;
            List<EpubBook.ItalicRange> ranges = new ArrayList<>();
            for (EpubBook.ItalicRange range : italics) {
                int end = Math.min(range.end(), text.length());
                if (range.start() < end) ranges.add(new EpubBook.ItalicRange(range.start(), end));
            }
            List<EpubBook.FontSizeRange> sizes = new ArrayList<>();
            for (EpubBook.FontSizeRange range : fontSizes) {
                int end = Math.min(range.end(), text.length());
                if (range.start() < end) sizes.add(new EpubBook.FontSizeRange(range.start(), end, range.scale()));
            }
            blocks.add(new EpubBook.Text(text.toString(), ranges, sizes));
        }
    }
}