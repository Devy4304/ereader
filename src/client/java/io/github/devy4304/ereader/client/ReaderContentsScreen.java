package io.github.devy4304.ereader.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ReaderContentsScreen extends Screen {
	private final Screen parent;
	private int page;
	private int pageSize = 1;

	public ReaderContentsScreen(Screen parent) {
		super(Component.literal("Table of Contents"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		var chapters = ReaderState.chapters();
		pageSize = Math.max(1, (height - 110) / 24);
		page = Math.min(page, Math.max(0, (chapters.size() - 1) / pageSize));
		int buttonWidth = Math.min(300, width - 20);
		int x = (width - buttonWidth) / 2;
		int start = page * pageSize;
		for (int i = start; i < Math.min(chapters.size(), start + pageSize); i++) {
			var chapter = chapters.get(i);
			addRenderableWidget(Button.builder(Component.literal(chapter.title()), button -> {
				ReaderState.goToChapter(chapter);
				minecraft.gui.setScreen(null);
			}).bounds(x, 40 + (i - start) * 24, buttonWidth, 20).build());
		}
		Button previous = addRenderableWidget(Button.builder(Component.translatable("screen.ereader.previous"), button -> changePage(-1))
				.bounds(x, height - 52, buttonWidth / 2 - 2, 20).build());
		previous.active = page > 0;
		Button next = addRenderableWidget(Button.builder(Component.translatable("screen.ereader.next"), button -> changePage(1))
				.bounds(x + buttonWidth / 2 + 2, height - 52, buttonWidth / 2 - 2, 20).build());
		next.active = start + pageSize < chapters.size();
		addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
				.bounds(x, height - 28, buttonWidth, 20).build());
	}

	private void changePage(int delta) {
		page += delta;
		rebuildWidgets();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
		if (ReaderState.chapters().isEmpty()) {
			graphics.centeredText(font, Component.literal("No table of contents available"), width / 2, 24, 0xFFFFFFFF);
		} else {
			graphics.centeredText(font, Component.translatable("screen.ereader.page", page + 1,
					Math.max(1, (ReaderState.chapters().size() + pageSize - 1) / pageSize)), width / 2, 24, 0xFFFFFFFF);
		}
	}
}