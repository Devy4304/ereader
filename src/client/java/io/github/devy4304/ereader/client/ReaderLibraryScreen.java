package io.github.devy4304.ereader.client;

import io.github.devy4304.ereader.MinecraftEreader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class ReaderLibraryScreen extends Screen {
	private final Path directory;
	private List<Path> books = List.of();
	private Component message;
	private int page;
	private int pageSize = 1;

	public ReaderLibraryScreen(Path directory) {
		super(Component.translatable("screen.ereader.library"));
		this.directory = directory;
		refresh();
	}

	private void refresh() {
		try {
			Files.createDirectories(directory);
			try (Stream<Path> files = Files.list(directory)) {
				books = files.filter(Files::isRegularFile).filter(path -> {
					String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
					return name.endsWith(".txt") || name.endsWith(".epub");
				}).sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER)).toList();
			}
			message = books.isEmpty() ? Component.translatable("screen.ereader.empty") : null;
		} catch (IOException | UncheckedIOException | SecurityException e) {
			books = List.of();
			message = Component.translatable("screen.ereader.folder_error");
			MinecraftEreader.LOGGER.warn("Could not open reader library {}", directory, e);
		}
		page = 0;
	}

	@Override
	protected void init() {
		pageSize = Math.max(1, (height - 158) / 24);
		page = Math.min(page, Math.max(0, (books.size() - 1) / pageSize));
		int buttonWidth = Math.min(300, width - 20);
		int x = (width - buttonWidth) / 2;
		int start = page * pageSize;
		for (int i = start; i < Math.min(books.size(), start + pageSize); i++) {
			Path book = books.get(i);
			addRenderableWidget(Button.builder(Component.literal(book.getFileName().toString()), button -> load(book))
					.bounds(x, 40 + (i - start) * 24, buttonWidth, 20).build());
		}
		int y = height - 100;
		Button previous = addRenderableWidget(Button.builder(Component.translatable("screen.ereader.previous"), button -> changePage(-1))
				.bounds(x, y, buttonWidth / 2 - 2, 20).build());
		previous.active = page > 0;
		Button next = addRenderableWidget(Button.builder(Component.translatable("screen.ereader.next"), button -> changePage(1))
				.bounds(x + buttonWidth / 2 + 2, y, buttonWidth / 2 - 2, 20).build());
		next.active = start + pageSize < books.size();
		addRenderableWidget(Button.builder(Component.literal("Reading Style"), button -> minecraft.gui.setScreen(new ReaderStyleScreen(this)))
				.bounds(x, height - 76, buttonWidth / 2 - 2, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Contents"), button -> minecraft.gui.setScreen(new ReaderContentsScreen(this)))
				.bounds(x + buttonWidth / 2 + 2, height - 76, buttonWidth / 2 - 2, 20).build());
		Button closeBook = addRenderableWidget(Button.builder(Component.literal("Close Book"), button -> {
			ReaderState.closeBook();
			onClose();
		}).bounds(x, height - 52, buttonWidth, 20).build());
		closeBook.active = ReaderState.hasBook();
		addRenderableWidget(Button.builder(Component.translatable("screen.ereader.refresh"), button -> {
			refresh();
			rebuildWidgets();
		}).bounds(x, height - 28, buttonWidth / 2 - 2, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
				.bounds(x + buttonWidth / 2 + 2, height - 28, buttonWidth / 2 - 2, 20).build());
	}

	private void changePage(int delta) {
		page += delta;
		rebuildWidgets();
	}

	private void load(Path book) {
		try {
			ReaderState.load(book);
			onClose();
		} catch (IOException | SecurityException e) {
			message = Component.translatable("screen.ereader.load_error", book.getFileName().toString());
			MinecraftEreader.LOGGER.warn("Could not load reader book {}", book, e);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
		if (message != null) {
			graphics.centeredText(font, message, width / 2, 24, 0xFFFFAAAA);
		} else {
			graphics.centeredText(font, Component.translatable("screen.ereader.page", page + 1,
					Math.max(1, (books.size() + pageSize - 1) / pageSize)), width / 2, 24, 0xFFFFFFFF);
		}
	}
}