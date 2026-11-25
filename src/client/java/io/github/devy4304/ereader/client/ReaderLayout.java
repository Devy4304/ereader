package io.github.devy4304.ereader.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Lays out paragraphs and image pages for the reader's fixed-size screen. */
public final class ReaderLayout {
	public record Run(String text, byte[] image, int x, int width, int height, boolean italic, float scale) {
		public Run(String text, byte[] image, int x, int width, int height, boolean italic) { this(text, image, x, width, height, italic, 1); }
	}
	public record Line(String text, boolean justify, List<Run> runs, int slots) {
		public Line { runs = List.copyOf(runs); }
		public Line(String text, boolean justify, List<Run> runs) { this(text, justify, runs, 1); }
		public Line(String text, boolean justify) { this(text, justify, List.of(), 1); }
	}
	public record Spacing(float word, float letter) { }

	public static int prefixWidth(String text, int end, ToIntFunction<String> measure) {
		return measure.applyAsInt(text.substring(0, end));
	}

	/** Distributes available space conservatively; sparse lines remain ragged. */
	public static Spacing spacing(String line, int measuredWidth, int targetWidth, int spaceWidth) {
		int gaps = 0;
		int letters = 0;
		for (int i = 0; i < line.length();) {
			int cp = line.codePointAt(i);
			if (cp == ' ') gaps++;
			else letters++;
			i += Character.charCount(cp);
		}
		int extra = Math.max(0, targetWidth - measuredWidth);
		int letterGaps = Math.max(0, letters - 1);
		if (gaps == 0 || extra > gaps * Math.max(1, spaceWidth) + letterGaps * 0.5f)
			return new Spacing(0, 0);
		float letter = letterGaps == 0 ? 0 : Math.min(0.5f, extra / (float) (gaps + letterGaps));
		return new Spacing((extra - letter * letterGaps) / gaps, letter);
	}
	public record Page(List<Line> lines, byte[] image) {
		public Page {
			lines = List.copyOf(lines);
		}
	}

	private final int width;
	private final int height;
	private final ToIntFunction<String> measure;
	private final List<Page> pages = new ArrayList<>();
	private final List<Line> pending = new ArrayList<>();
	private int pendingSlots;
	private final List<Atom> inlineLine = new ArrayList<>();
	private final Map<byte[], byte[]> imageCopies = new IdentityHashMap<>();
	private boolean afterPage;
	private record Atom(String text, byte[] image, int width, int height, boolean page, boolean italic, float scale) { }

	public ReaderLayout(int width, int height, ToIntFunction<String> measure) {
		if (width <= 0 || height <= 0) throw new IllegalArgumentException("Invalid page dimensions");
		this.width = width;
		this.height = height;
		this.measure = measure;
	}

	public void addText(String text) {
		if (text.isEmpty()) return;
		for (String paragraph : text.split("\\R", -1)) {
			String remaining = paragraph.strip();
			if (remaining.isEmpty()) {
				addLine(new Line("", false));
				continue;
			}
			int start = 0;
			while (start < remaining.length()) {
				int end = start;
				int whitespace = -1;
				while (end < remaining.length()) {
					int next = end + Character.charCount(remaining.codePointAt(end));
					if (measure.applyAsInt(remaining.substring(start, next)) > width && end > start) break;
					if (Character.isWhitespace(remaining.codePointAt(end))) whitespace = end;
					end = next;
				}
				if (end == remaining.length()) {
					addLine(new Line(remaining.substring(start), false));
					break;
				}
				int split = Character.isWhitespace(remaining.codePointAt(end)) ? end : whitespace > start ? whitespace : end;
				String line = remaining.substring(start, split).stripTrailing();
				start = split;
				while (start < remaining.length() && Character.isWhitespace(remaining.codePointAt(start)))
					start += Character.charCount(remaining.codePointAt(start));
				addLine(new Line(line, line.indexOf(' ') >= 0));
			}
		}
	}

	public void addImage(byte[] image) {
		flush();
		pages.add(new Page(List.of(), image));
	}

	/** Adds a fragment of ordered EPUB text; adjacent fragments remain on the same line. */
	public void addInlineText(String text) {
		addInlineText(text, false);
	}

	public void addInlineText(String text, boolean italic) {
		addInlineText(text, italic, 1);
	}

	public void addInlineText(String text, boolean italic, float scale) {
		float safeScale = Float.isFinite(scale) ? Math.max(0.6f, Math.min(2f, scale)) : 1;
		text.codePoints().forEach(cp -> layoutAtom(new Atom(new String(Character.toChars(cp)), null, 0, 0, false, italic, safeScale)));
	}

	/** Uses intrinsic image dimensions; small images are fitted to one text line. */
	public void addInlineImage(byte[] image, int lineHeight) {
		if (lineHeight <= 0) throw new IllegalArgumentException("Invalid line height");
		image = imageCopies.computeIfAbsent(image, bytes -> bytes.clone());
		int w = 0, h = 0;
		try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(image))) {
			if (input != null) {
				var readers = ImageIO.getImageReaders(input);
				if (readers.hasNext()) {
					var reader = readers.next();
					try { reader.setInput(input, true, true); w = reader.getWidth(0); h = reader.getHeight(0); }
					finally { reader.dispose(); }
				}
			}
		} catch (IOException | RuntimeException ignored) { }
		boolean small = w > 0 && h > 0 && w <= (long) lineHeight * 2 && h <= (long) lineHeight * 2 && w <= width;
		if (!small && w > 0 && h > 0 && (long) w >= (long) h * 3 && height >= 4) {
			if (!inlineLine.isEmpty()) emitInline(inlineLine, false);
			double factor = Math.min((double) width / w, (double) (height / 3) * lineHeight / h);
			int displayWidth = Math.max(1, (int) Math.round(w * factor));
			int displayHeight = Math.max(1, (int) Math.round(h * factor));
			int slots = (displayHeight + lineHeight - 1) / lineHeight;
			addLine(new Line("", false, List.of(new Run(null, image, (width - displayWidth) / 2, displayWidth, displayHeight, false)), slots));
			afterPage = true;
			return;
		}
		int displayHeight = small ? Math.min(h, lineHeight) : 0;
		int displayWidth = small ? Math.max(1, Math.round(w * (displayHeight / (float) h))) : 0;
		layoutAtom(new Atom(null, image, displayWidth, displayHeight, !small, false, 1));
	}

	/** Ends the current line at a spine-document boundary without adding a blank line. */
	public void addChapterBreak() {
		if (!inlineLine.isEmpty()) emitInline(inlineLine, false);
		afterPage = false;
	}

	/** Page containing the current insertion point, without forcing a line or page break. */
	public int insertionPage() {
		return pages.size();
	}

	public List<Page> finish() {
		if (!inlineLine.isEmpty()) emitInline(inlineLine, false);
		flush();
		if (pages.isEmpty()) pages.add(new Page(List.of(), null));
		return List.copyOf(pages);
	}

	private void layoutAtom(Atom atom) {
		List<Atom> line = inlineLine;
		if (atom.page()) {
			if (!line.isEmpty()) emitInline(line, false);
			addImage(atom.image());
			afterPage = true;
		} else if ("\n".equals(atom.text()) || "\r".equals(atom.text())) {
			if (!afterPage) emitInline(line, false);
			afterPage = false;
		} else {
			afterPage = false;
			line.add(atom);
			while (lineWidth(line) > width && line.size() > 1) {
				int split = -1;
				for (int i = line.size() - 1; i >= 0; i--) {
					if (" ".equals(line.get(i).text())) { split = i; break; }
				}
				if (split <= 0) split = line.size() - 1;
				List<Atom> tail = new ArrayList<>(line.subList(split, line.size()));
				line.subList(split, line.size()).clear();
				emitInline(line, true);
				while (!tail.isEmpty() && " ".equals(tail.get(0).text())) tail.remove(0);
				line.addAll(tail);
			}
		}
	}

	private int lineWidth(List<Atom> atoms) {
		int result = 0;
		StringBuilder text = new StringBuilder();
		float scale = 1;
		boolean italic = false;
		for (Atom atom : atoms) {
			if (atom.image() == null) {
				if (!text.isEmpty() && (scale != atom.scale() || italic != atom.italic())) { result += Math.round(measure.applyAsInt(text.toString()) * scale); text.setLength(0); }
				scale = atom.scale(); italic = atom.italic(); text.append(atom.text());
			} else { result += Math.round(measure.applyAsInt(text.toString()) * scale) + atom.width(); text.setLength(0); }
		}
		return result + Math.round(measure.applyAsInt(text.toString()) * scale);
	}

	private void emitInline(List<Atom> atoms, boolean wrapped) {
		while (!atoms.isEmpty() && " ".equals(atoms.get(atoms.size() - 1).text())) atoms.remove(atoms.size() - 1);
		List<Run> runs = new ArrayList<>();
		StringBuilder text = new StringBuilder(), allText = new StringBuilder();
		int x = 0;
		boolean hasImage = false;
		boolean italic = false, hasItalic = false;
		float scale = 1, maxScale = 1;
		for (Atom atom : atoms) {
			if (atom.image() == null) {
				if (!text.isEmpty() && (italic != atom.italic() || scale != atom.scale())) {
					String s = text.toString(); int w = Math.round(measure.applyAsInt(s) * scale); runs.add(new Run(s, null, x, w, 0, italic, scale)); x += w; text.setLength(0);
				}
				italic = atom.italic(); scale = atom.scale(); maxScale = Math.max(maxScale, scale); hasItalic |= italic || scale != 1; text.append(atom.text()); allText.append(atom.text());
			}
			else {
				if (!text.isEmpty()) { String s = text.toString(); int w = Math.round(measure.applyAsInt(s) * scale); runs.add(new Run(s, null, x, w, 0, italic, scale)); x += w; text.setLength(0); }
				runs.add(new Run(null, atom.image(), x, atom.width(), atom.height(), false));
				x += atom.width();
				hasImage = true;
			}
		}
		if (!text.isEmpty()) { String s = text.toString(); runs.add(new Run(s, null, x, Math.round(measure.applyAsInt(s) * scale), 0, italic, scale)); }
		addLine(new Line(allText.toString(), wrapped && allText.indexOf(" ") >= 0, hasImage || hasItalic ? runs : List.of(), Math.min(height, (int) Math.ceil(maxScale))));
		atoms.clear();
	}

	private void addLine(Line line) {
		if (pendingSlots + line.slots() > height) flush();
		pending.add(line);
		pendingSlots += line.slots();
		if (pendingSlots == height) flush();
	}

	private void flush() {
		if (!pending.isEmpty()) {
			pages.add(new Page(pending, null));
			pending.clear();
			pendingSlots = 0;
		}
	}
}