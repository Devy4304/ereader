package io.github.devy4304.ereader.client;

import io.github.devy4304.ereader.client.epub.EpubBook;
import io.github.devy4304.ereader.client.epub.EpubParser;
import io.github.devy4304.ereader.MinecraftEreader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

public final class ReaderState {
	private static List<ReaderLayout.Page> pages = List.of(new ReaderLayout.Page(
			List.of(new ReaderLayout.Line("Press R to open library", false)), null));
	private static int page;
	private static boolean frontlight;
	private static Path currentBook;
	public record Chapter(String title, int page) { }
	private static List<Chapter> chapters = List.of();

	private ReaderState() {
	}

	public static List<String> lines() {
		return pages.get(page).lines().stream().map(ReaderLayout.Line::text).toList();
	}

	public static List<Boolean> justified() {
		return pages.get(page).lines().stream().map(ReaderLayout.Line::justify).toList();
	}

	public static byte[] image() {
		return pages.get(page).image();
	}

	public static ReaderLayout.Page currentPage() {
		return pages.get(page);
	}

	public static boolean hasBook() {
		return currentBook != null;
	}

	public static void closeBook() {
		if (currentBook == null) return;
		try {
			ReaderPositions.write(positionsFile(), currentBook, page);
		} catch (IOException | SecurityException e) {
			MinecraftEreader.LOGGER.warn("Could not save reader position", e);
		}
		currentBook = null;
		chapters = List.of();
		pages = List.of(new ReaderLayout.Page(List.of(new ReaderLayout.Line("Press R to open library", false)), null));
		page = 0;
	}

	public static void styleChanged() {
		if (currentBook == null) return;
		int oldPage = page;
		int oldCount = pages.size();
		try {
			load(currentBook);
			setPage(Math.min(pages.size() - 1, (int) ((long) oldPage * pages.size() / oldCount)));
		} catch (IOException | SecurityException e) {
			MinecraftEreader.LOGGER.warn("Could not reflow reader book", e);
		}
	}

	public static boolean frontlight() {
		return frontlight;
	}

	public static void toggleFrontlight() {
		frontlight = !frontlight;
	}

	public static void nextPage() {
		setPage(Math.min(page + 1, pages.size() - 1));
	}

	public static void previousPage() {
		setPage(Math.max(0, page - 1));
	}

	public static List<Chapter> chapters() {
		return chapters;
	}

	public static void goToChapter(Chapter chapter) {
		setPage(Math.max(0, Math.min(chapter.page(), pages.size() - 1)));
	}

	private static void collectChapters(List<EpubBook.TocEntry> entries, Map<EpubBook.Target, Integer> locations,
			List<Chapter> result, int depth) {
		for (EpubBook.TocEntry entry : entries) {
			Integer target = locations.get(entry.target());
			if (target != null) result.add(new Chapter("  ".repeat(Math.min(depth, 8)) + entry.label(), target));
			collectChapters(entry.children(), locations, result, depth + 1);
		}
	}

	private static Path positionsFile() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("ereader").resolve("positions.properties");
	}

	private static void setPage(int value) {
		if (page == value) return;
		page = value;
		if (currentBook != null) {
			try {
				ReaderPositions.write(positionsFile(), currentBook, page);
			} catch (IOException | SecurityException e) {
				MinecraftEreader.LOGGER.warn("Could not save reader position", e);
			}
		}
	}

	public static void load(Path path) throws IOException {
		ReaderLayout layout = new ReaderLayout(ReaderStyle.width(), ReaderStyle.linesPerPage(), ReaderStyle::measure);
		List<Chapter> newChapters = new ArrayList<>();
		String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
		if (name.endsWith(".epub")) {
			EpubBook book = EpubParser.parse(path);
			Map<String, byte[]> images = book.images();
			Map<EpubBook.Position, List<EpubBook.Target>> targets = new HashMap<>();
			Map<Integer, TreeSet<Integer>> offsets = new HashMap<>();
			book.positions().forEach((target, position) -> targets.computeIfAbsent(position, ignored -> new ArrayList<>()).add(target));
			book.positions().values().forEach(position -> offsets.computeIfAbsent(position.blockIndex(), ignored -> new TreeSet<>()).add(position.offset()));
			Map<EpubBook.Target, Integer> locations = new HashMap<>();
			for (int blockIndex = 0; blockIndex <= book.blocks().size(); blockIndex++) {
				List<EpubBook.Target> boundary = targets.get(new EpubBook.Position(blockIndex, 0));
				if (boundary != null) for (var target : boundary) locations.put(target, layout.insertionPage());
				if (blockIndex == book.blocks().size()) break;
				EpubBook.Block block = book.blocks().get(blockIndex);
				if (block instanceof EpubBook.Text text) {
					TreeSet<Integer> boundaries = new TreeSet<>(offsets.getOrDefault(blockIndex, new TreeSet<>()));
					boundaries.add(text.text().length());
					for (EpubBook.ItalicRange range : text.italics()) { boundaries.add(range.start()); boundaries.add(range.end()); }
					for (EpubBook.FontSizeRange range : text.fontSizes()) { boundaries.add(range.start()); boundaries.add(range.end()); }
					int offset = 0, rangeIndex = 0, sizeIndex = 0;
					for (int next : boundaries) {
						if (next <= offset || next > text.text().length()) continue;
						while (rangeIndex < text.italics().size() && text.italics().get(rangeIndex).end() <= offset) rangeIndex++;
						while (sizeIndex < text.fontSizes().size() && text.fontSizes().get(sizeIndex).end() <= offset) sizeIndex++;
						boolean italic = rangeIndex < text.italics().size() && text.italics().get(rangeIndex).start() <= offset;
						float size = sizeIndex < text.fontSizes().size() && text.fontSizes().get(sizeIndex).start() <= offset
								? (float) text.fontSizes().get(sizeIndex).scale() : 1;
						layout.addInlineText(text.text().substring(offset, next), italic, size);
						offset = next;
						List<EpubBook.Target> at = targets.get(new EpubBook.Position(blockIndex, next));
						if (at != null) for (var target : at) locations.put(target, layout.insertionPage());
					}
				}
				else if (block instanceof EpubBook.Image image) layout.addInlineImage(images.get(image.path()), ReaderStyle.lineHeight());
				else if (block instanceof EpubBook.ChapterBreak) layout.addChapterBreak();
			}
			collectChapters(book.toc(), locations, newChapters, 0);
		} else if (name.endsWith(".txt")) {
			if (Files.size(path) > 16 * 1024 * 1024) throw new IOException("Text file is too large");
			layout.addText(Files.readString(path, StandardCharsets.UTF_8));
		} else {
			throw new IOException("Unsupported book format");
		}
		pages = layout.finish();
		chapters = List.copyOf(newChapters);
		page = 0;
		currentBook = path;
		try {
			page = ReaderPositions.read(positionsFile(), path, pages.size());
		} catch (IOException | SecurityException e) {
			MinecraftEreader.LOGGER.warn("Could not restore reader position", e);
		}
	}
}