package io.github.devy4304.ereader.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A plain-text document split into immutable, zero-indexed pages. */
public final class ReaderBook {
	public static final int DEFAULT_COLUMNS = 32;
	public static final int DEFAULT_LINES_PER_PAGE = 10;

	private final List<String> pages;

	private ReaderBook(List<String> pages) {
		this.pages = List.copyOf(pages);
	}

	/** Loads UTF-8 text, propagating I/O and malformed UTF-8 errors to the caller. */
	public static ReaderBook load(Path path) throws IOException {
		return load(path, DEFAULT_COLUMNS, DEFAULT_LINES_PER_PAGE);
	}

	/** Loads UTF-8 text using the supplied maximum code points per line and lines per page. */
	public static ReaderBook load(Path path, int columns, int linesPerPage) throws IOException {
		Objects.requireNonNull(path, "path");
		validateDimensions(columns, linesPerPage);
		return fromText(Files.readString(path, StandardCharsets.UTF_8), columns, linesPerPage);
	}

	/** Paginates text without accessing the filesystem. CRLF and CR are treated as line breaks. */
	public static ReaderBook fromText(String text, int columns, int linesPerPage) {
		Objects.requireNonNull(text, "text");
		validateDimensions(columns, linesPerPage);
		List<String> lines = new ArrayList<>();
		for (String line : text.split("\\r\\n|\\r|\\n", -1)) {
			wrapLine(line, columns, lines);
		}
		List<String> pages = new ArrayList<>();
		for (int start = 0; start < lines.size();) {
			int end = start + Math.min(linesPerPage, lines.size() - start);
			pages.add(String.join("\n", lines.subList(start, end)));
			start = end;
		}
		return new ReaderBook(pages);
	}

	/** Returns an immutable list; an empty document has one empty page. */
	public List<String> pages() {
		return pages;
	}

	public int pageCount() {
		return pages.size();
	}

	/** Returns a page by zero-based index, or throws IndexOutOfBoundsException. */
	public String page(int index) {
		return pages.get(index);
	}

	private static void validateDimensions(int columns, int linesPerPage) {
		if (columns <= 0 || linesPerPage <= 0) {
			throw new IllegalArgumentException("Page dimensions must be positive");
		}
	}

	private static void wrapLine(String line, int columns, List<String> lines) {
		if (line.isEmpty()) {
			lines.add("");
			return;
		}
		int start = 0;
		while (start < line.length()) {
			int limit = start;
			int lastWhitespace = -1;
			for (int count = 0; count < columns && limit < line.length(); count++) {
				int codePoint = line.codePointAt(limit);
				limit += Character.charCount(codePoint);
				if (Character.isWhitespace(codePoint)) {
					lastWhitespace = limit;
				}
			}
			if (limit == line.length()) {
				lines.add(line.substring(start));
				break;
			}
			int end = lastWhitespace == -1 ? limit : lastWhitespace;
			lines.add(line.substring(start, end));
			start = end;
		}
	}
}