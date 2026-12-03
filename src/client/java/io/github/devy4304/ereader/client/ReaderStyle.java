package io.github.devy4304.ereader.client;

import io.github.devy4304.ereader.MinecraftEreader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

public final class ReaderStyle {
	private static String fontFile = "";
	private static int fontSize = ReaderFontSize.DEFAULT;
	private static boolean justified = true;
	private static int brightness = 100;
	private static int warmth = 0;
	private static int closeness = 50;
	private static boolean loaded;

	private ReaderStyle() {
	}

	public static String fontFile() {
		load();
		return fontFile;
	}

	public static int fontSize() {
		load();
		return fontSize;
	}

	public static boolean justified() {
		load();
		return justified;
	}

	public static int brightness() {
		load();
		return brightness;
	}

	public static int warmth() {
		load();
		return warmth;
	}

	public static int closeness() {
		load();
		return closeness;
	}

	public static int width() {
		return ReaderFontSize.width(fontSize());
	}

	public static int linesPerPage() {
		return ReaderFontSize.lines(fontSize(), !fontFile().isEmpty());
	}

	public static int lineHeight() {
		return Minecraft.getInstance().font.lineHeight + (fontFile().isEmpty() ? 0 : 2);
	}

	public static float scale() {
		return Math.min(9.0f / 16 / width(), 11.0f / 16 / (linesPerPage() * lineHeight()));
	}

	public static Style textStyle() {
		return !fontFile().isEmpty()
				? Style.EMPTY.withFont(new FontDescription.Resource(ReaderFonts.fontId(fontFile())))
				: Style.EMPTY;
	}

	public static int measure(String text) {
		return Minecraft.getInstance().font.width(Component.literal(text).setStyle(textStyle()));
	}

	public static void setFontFile(String value) {
		load();
		fontFile = Objects.requireNonNull(value);
		save();
	}

	public static void setFontSize(int value) {
		load();
		fontSize = ReaderFontSize.clamp(value);
		save();
	}

	public static void setJustified(boolean value) {
		load();
		justified = value;
		save();
	}

	public static void setBrightness(int value) {
		load();
		brightness = clampPercent(value);
		save();
	}

	public static void setWarmth(int value) {
		load();
		warmth = clampPercent(value);
		save();
	}

	public static void setCloseness(int value) {
		load();
		closeness = clampPercent(value);
		save();
	}

	private static int clampPercent(int value) {
		return Math.max(0, Math.min(100, value));
	}

	private static int parsePercent(String value, int fallback) {
		try {
			return clampPercent(Integer.parseInt(value));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	private static Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("ereader").resolve("style.properties");
	}

	private static void load() {
		if (loaded) return;
		loaded = true;
		Properties properties = new Properties();
		try {
			Path file = file();
			if (!Files.exists(file)) return;
			try (InputStream in = Files.newInputStream(file)) {
				properties.load(in);
			}
			fontFile = properties.getProperty("fontFile", "");
			fontSize = ReaderFontSize.parse(properties.getProperty("fontSize", "MEDIUM"));
			String value = properties.getProperty("justified", "true");
			if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) justified = Boolean.parseBoolean(value);
			brightness = parsePercent(properties.getProperty("brightness", "100"), 100);
			warmth = parsePercent(properties.getProperty("warmth", "0"), 0);
			closeness = parsePercent(properties.getProperty("closeness", "50"), 50);
		} catch (IOException | IllegalArgumentException | SecurityException e) {
			MinecraftEreader.LOGGER.warn("Could not load reader style", e);
		}
	}

	private static void save() {
		Properties properties = new Properties();
		properties.setProperty("fontFile", fontFile);
		properties.setProperty("fontSize", Integer.toString(fontSize));
		properties.setProperty("justified", Boolean.toString(justified));
		properties.setProperty("brightness", Integer.toString(brightness));
		properties.setProperty("warmth", Integer.toString(warmth));
		properties.setProperty("closeness", Integer.toString(closeness));
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			try (OutputStream out = Files.newOutputStream(file)) {
				properties.store(out, "E-reader style");
			}
		} catch (IOException | SecurityException e) {
			MinecraftEreader.LOGGER.warn("Could not save reader style", e);
		}
	}
}