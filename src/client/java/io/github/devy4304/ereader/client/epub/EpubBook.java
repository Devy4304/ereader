package io.github.devy4304.ereader.client.epub;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

/** An EPUB's spine content in reading order and its embedded image resources. */
public final class EpubBook {
    public sealed interface Block permits Text, Image, ChapterBreak {}

    /** Separates consecutive spine documents in an ordered layout stream. */
    public record ChapterBreak() implements Block {}

    /** Text in document order; whitespace is collapsed and structural breaks are newlines. */
    public record ItalicRange(int start, int end) {}
    /** UTF-16 range and font size relative to the document's default font size. */
    public record FontSizeRange(int start, int end, double scale) {}
    public record Text(String text, List<ItalicRange> italics, List<FontSizeRange> fontSizes) implements Block {
        public Text {
            italics = List.copyOf(italics);
            fontSizes = List.copyOf(fontSizes);
        }
        public Text(String text, List<ItalicRange> italics) { this(text, italics, List.of()); }
        public Text(String text) { this(text, List.of()); }
    }

    /** A reference to a key in {@link EpubBook#images()}. */
    public record Image(String path) implements Block {}

    /** A normalized archive path and decoded fragment, or null fragment for the document start. */
    public record Target(String path, String fragment) {}

    /** A TOC label, optional target (for grouping headings), and ordered children. */
    public record TocEntry(String label, Target target, List<TocEntry> children) {
        public TocEntry { children = List.copyOf(children); }
    }

    /** Block index and UTF-16 offset in Text; offset is zero for non-text blocks or end of stream. */
    public record Position(int blockIndex, int offset) {}

    private final List<Block> blocks;
    private final Map<String, byte[]> images;
    private final List<TocEntry> toc;
    private final Map<Target, Position> positions;

    EpubBook(List<Block> blocks, Map<String, byte[]> images, List<TocEntry> toc, Map<Target, Position> positions) {
        this.blocks = List.copyOf(blocks);
        this.images = copyImages(images);
        this.toc = List.copyOf(toc);
        this.positions = Map.copyOf(positions);
    }

    public List<Block> blocks() { return blocks; }

    public List<TocEntry> toc() { return toc; }

    /** Locations for spine document starts and IDs; absent targets cannot be mapped to content. */
    public Map<Target, Position> positions() { return positions; }

    /** Returns a defensive copy, keyed by normalized archive path. */
    public Map<String, byte[]> images() { return copyImages(images); }

    private static Map<String, byte[]> copyImages(Map<String, byte[]> source) {
        Map<String, byte[]> copy = new LinkedHashMap<>();
        source.forEach((key, value) -> copy.put(key, value.clone()));
        return java.util.Collections.unmodifiableMap(copy);
    }
}