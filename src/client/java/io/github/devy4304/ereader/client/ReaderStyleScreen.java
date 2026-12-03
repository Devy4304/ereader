package io.github.devy4304.ereader.client;

import io.github.devy4304.ereader.MinecraftEreader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class ReaderStyleScreen extends Screen {
	private final Screen parent;
	private List<ReaderFonts.FontFile> fonts = List.of();
	private boolean loading;
	private String status = "";

	public ReaderStyleScreen(Screen parent) {
		super(Component.literal("Reading Style"));
		this.parent = parent;
	}

	@Override
	public void added() {
		super.added();
		fonts = ReaderFonts.loadedFonts();
		status = fonts.isEmpty() ? "Add .ttf files to ereader/fonts and refresh" : "";
		rebuildWidgets();
	}

	@Override
	protected void init() {
		int buttonWidth = Math.min(200, width - 20);
		int x = (width - buttonWidth) / 2;
		int y = height / 2 - 96;
		Button fontButton = addRenderableWidget(Button.builder(Component.literal("Font: " + (ReaderStyle.fontFile().isEmpty() ? "Default" : ReaderStyle.fontFile())), button -> {
			int index = -1;
			for (int i = 0; i < fonts.size(); i++) if (fonts.get(i).name().equals(ReaderStyle.fontFile())) index = i;
			ReaderStyle.setFontFile(index + 1 < fonts.size() ? fonts.get(index + 1).name() : "");
			ReaderState.styleChanged();
			rebuildWidgets();
		}).bounds(x, y, buttonWidth, 20).build());
		fontButton.active = !loading && !fonts.isEmpty();
		addRenderableWidget(new AbstractSliderButton(x, y + 24, buttonWidth, 20, Component.literal("Size: " + ReaderStyle.fontSize() + "%"),
				(double) (ReaderStyle.fontSize() - ReaderFontSize.MIN) / (ReaderFontSize.MAX - ReaderFontSize.MIN)) {
			private int selectedSize() {
				return ReaderFontSize.clamp((int) Math.round(ReaderFontSize.MIN + value * (ReaderFontSize.MAX - ReaderFontSize.MIN)));
			}

			@Override
			protected void updateMessage() {
				setMessage(Component.literal("Size: " + selectedSize() + "%"));
			}

			@Override
			protected void applyValue() {
				int size = selectedSize();
				if (size != ReaderStyle.fontSize()) {
					ReaderStyle.setFontSize(size);
					ReaderState.styleChanged();
				}
			}
		});
		addRenderableWidget(Button.builder(Component.literal("Justified: " + (ReaderStyle.justified() ? "On" : "Off")), button -> {
			ReaderStyle.setJustified(!ReaderStyle.justified());
			ReaderState.styleChanged();
			rebuildWidgets();
		}).bounds(x, y + 48, buttonWidth, 20).build());
		addRenderableWidget(percentSlider(x, y + 72, buttonWidth, "Brightness", ReaderStyle::brightness, ReaderStyle::setBrightness));
		addRenderableWidget(percentSlider(x, y + 96, buttonWidth, "Warmth", ReaderStyle::warmth, ReaderStyle::setWarmth));
		addRenderableWidget(percentSlider(x, y + 120, buttonWidth, "Closeness", ReaderStyle::closeness, ReaderStyle::setCloseness));
		Button refresh = addRenderableWidget(Button.builder(Component.literal("Refresh fonts"), button -> refreshFonts())
				.bounds(x, y + 144, buttonWidth, 20).build());
		refresh.active = !loading;
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(x, y + 168, buttonWidth, 20).build());
	}

	private AbstractSliderButton percentSlider(int x, int y, int width, String label, IntSupplier getter, IntConsumer setter) {
		return new AbstractSliderButton(x, y, width, 20, Component.literal(label + ": " + getter.getAsInt() + "%"), getter.getAsInt() / 100.0) {
			@Override
			protected void updateMessage() {
				setMessage(Component.literal(label + ": " + (int) Math.round(value * 100) + "%"));
			}

			@Override
			protected void applyValue() {
				int selected = (int) Math.round(value * 100);
				if (selected != getter.getAsInt()) setter.accept(selected);
			}
		};
	}

	private void refreshFonts() {
		if (loading) return;
		try {
			ReaderFonts.discover(minecraft.gameDirectory.toPath());
			loading = true;
			status = "Loading fonts...";
			rebuildWidgets();
			ReaderFonts.refresh(minecraft).whenComplete((unused, error) -> minecraft.execute(() -> {
				loading = false;
				if (error != null) {
					MinecraftEreader.LOGGER.warn("Could not reload reader fonts", error);
					status = "Font reload failed";
				} else {
					fonts = ReaderFonts.loadedFonts();
					if (!ReaderStyle.fontFile().isEmpty() && fonts.stream().noneMatch(f -> f.name().equals(ReaderStyle.fontFile()))) ReaderStyle.setFontFile("");
					ReaderState.styleChanged();
					status = fonts.isEmpty() ? "Add .ttf files to ereader/fonts" : "";
				}
				if (minecraft.gui.screen() == this) rebuildWidgets();
			}));
		} catch (IOException | SecurityException e) {
			MinecraftEreader.LOGGER.warn("Could not list reader fonts", e);
			status = "Could not read font folder";
			rebuildWidgets();
		}
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
		graphics.centeredText(font, Component.literal(status), width / 2, height - 12, 0xFFFFFFFF);
	}
}