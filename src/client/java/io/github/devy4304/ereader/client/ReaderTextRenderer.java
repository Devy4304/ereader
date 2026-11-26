package io.github.devy4304.ereader.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import io.github.devy4304.ereader.MinecraftEreader;
import io.github.devy4304.ereader.client.mixin.SpecialModelRenderersAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;
import java.util.function.Consumer;

public final class ReaderTextRenderer implements SpecialModelRenderer<ReaderTextRenderer.Text> {
	public static void register() {
		SpecialModelRenderersAccessor.ereader$getIdMapper().put(MinecraftEreader.id("reader_text"), Unbaked.CODEC);
		ReaderImageCache.register();
	}

	@Override
	public Text extractArgument(ItemStack stack) {
		if (!ReaderState.hasBook()) {
			return new Text(List.of(), List.of(), ReaderScreensaver.image(Minecraft.getInstance().gameDirectory.toPath()), ReaderState.frontlight());
		}
		return Text.fromPage(ReaderState.currentPage(), ReaderState.frontlight());
	}

	@Override
	public void submit(Text text, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outlineColor) {
		ReaderFrontlightRenderer.submit(text.frontlight(), pose, collector);
		int contentLight = text.frontlight() ? ReaderLightSettings.light(light, ReaderStyle.brightness()) : light;
		int imageColor = text.frontlight() ? ReaderLightSettings.tint(ReaderStyle.brightness(), ReaderStyle.warmth()) : 0xFFFFFFFF;
		int textColor = text.frontlight() ? ReaderLightSettings.textColor(ReaderStyle.brightness(), ReaderStyle.warmth()) : 0xFF202020;
		Font font = Minecraft.getInstance().font;
		if (text.image() != null) {
			ReaderImageCache.Image image = ReaderImageCache.get(text.image());
			if (image != null) {
				submitImage(image, pose, collector, contentLight, imageColor);
			}
			return;
		}
		int count = Math.min(ReaderStyle.linesPerPage(), text.lines().size());
		float scale = ReaderStyle.scale();
		int lineHeight = ReaderStyle.lineHeight();
		Style style = ReaderStyle.textStyle();
		pose.pushPose();
		pose.translate(12.5f / 16, 13.5f / 16, 6.89f / 16);
		pose.scale(-scale, -scale, scale);
		int y = 0;
		for (int i = 0; i < count; i++) {
			String line = text.lines().get(i);
			List<ReaderLayout.Run> runs = text.page() == null ? List.of() : text.page().lines().get(i).runs();
			int lineY = y;
			y += (text.page() == null ? 1 : text.page().lines().get(i).slots()) * lineHeight;
			boolean justify = ReaderStyle.justified() && i < text.justified().size() && text.justified().get(i);
			if (runs.stream().anyMatch(run -> run.scale() != 1)) justify = false;
			int measuredWidth = runs.isEmpty() ? font.width(Component.literal(line).setStyle(style))
					: runs.stream().mapToInt(ReaderLayout.Run::width).sum();
			ReaderLayout.Spacing spacing = justify && !line.startsWith(" ") && !line.endsWith(" ")
					? ReaderLayout.spacing(line, measuredWidth, ReaderStyle.width(), font.width(Component.literal(" ").setStyle(style)))
					: new ReaderLayout.Spacing(0, 0);
			if (!runs.isEmpty()) {
				float extra = 0;
				int remainingLetters = (int) line.codePoints().filter(cp -> cp != ' ').count();
				for (ReaderLayout.Run run : runs) {
					Style runStyle = style.withItalic(run.italic());
					if (run.image() != null) {
						ReaderImageCache.Image image = ReaderImageCache.get(run.image());
						if (image != null) submitInlineImage(image, run, extra, lineY, lineHeight, pose, collector, contentLight, imageColor);
					} else if (spacing.word() == 0 && spacing.letter() == 0) {
						pose.pushPose();
						pose.translate(run.x(), lineY, 0);
						pose.scale(run.scale(), run.scale(), 1);
						collector.submitText(pose, 0, 0, FormattedCharSequence.forward(run.text(), runStyle), false,
								Font.DisplayMode.NORMAL, contentLight, textColor, 0, outlineColor);
						pose.popPose();
					} else {
						float runExtra = 0;
						for (int offset = 0; offset < run.text().length();) {
							int cp = run.text().codePointAt(offset);
							String character = new String(Character.toChars(cp));
							float x = run.x() + extra + runExtra + ReaderLayout.prefixWidth(run.text(), offset,
									prefix -> font.width(Component.literal(prefix).setStyle(runStyle)));
							collector.submitText(pose, x, lineY, FormattedCharSequence.forward(character, runStyle), false,
									Font.DisplayMode.NORMAL, contentLight, textColor, 0, outlineColor);
							float added = cp == ' ' ? spacing.word() : --remainingLetters > 0 ? spacing.letter() : 0;
							runExtra += added;
							offset += Character.charCount(cp);
						}
						extra += runExtra;
					}
				}
				continue;
			}
			if (spacing.word() == 0 && spacing.letter() == 0) {
				collector.submitText(pose, 0, lineY,
						FormattedCharSequence.forward(line, style), false,
						Font.DisplayMode.NORMAL, contentLight, textColor, 0, outlineColor);
				continue;
			}
			float extra = 0;
			int remainingLetters = (int) line.codePoints().filter(cp -> cp != ' ').count();
			for (int offset = 0; offset < line.length();) {
				int cp = line.codePointAt(offset);
				String character = new String(Character.toChars(cp));
				float x = extra + ReaderLayout.prefixWidth(line, offset,
						prefix -> font.width(Component.literal(prefix).setStyle(style)));
				collector.submitText(pose, x, lineY,
						FormattedCharSequence.forward(character, style), false,
						Font.DisplayMode.NORMAL, contentLight, textColor, 0, outlineColor);
				if (cp == ' ') extra += spacing.word();
				else if (--remainingLetters > 0) extra += spacing.letter();
				offset += Character.charCount(cp);
			}
		}
		pose.popPose();
	}

	private static void submitImage(ReaderImageCache.Image image, PoseStack pose, SubmitNodeCollector collector, int light, int color) {
		float width = 9.0f / 16;
		float height = 11.0f / 16;
		float scale = Math.min(width / image.width(), height / image.height());
		float w = image.width() * scale;
		float h = image.height() * scale;
		pose.pushPose();
		pose.translate(12.5f / 16 - (width - w) / 2, 13.5f / 16 - (height - h) / 2, 6.89f / 16);
		pose.scale(-1, -1, 1);
		collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(image.id()), (p, vertices) -> {
			vertex(vertices, p, 0, 0, 0, 0, light, color);
			vertex(vertices, p, 0, h, 0, 1, light, color);
			vertex(vertices, p, w, h, 1, 1, light, color);
			vertex(vertices, p, w, 0, 1, 0, light, color);
		});
		pose.popPose();
	}

	private static void submitInlineImage(ReaderImageCache.Image image, ReaderLayout.Run run, float extra, int y, int lineHeight, PoseStack pose, SubmitNodeCollector collector, int light, int color) {
		float x = run.x() + extra, top = y + Math.max(0, lineHeight - run.height()), w = run.width(), h = run.height();
		collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(image.id()), (p, vertices) -> {
			vertex(vertices, p, x, top, 0, 0, light, color);
			vertex(vertices, p, x, top + h, 0, 1, light, color);
			vertex(vertices, p, x + w, top + h, 1, 1, light, color);
			vertex(vertices, p, x + w, top, 1, 0, light, color);
		});
	}

	private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v, int light, int color) {
		vertices.addVertex(pose, x, y, 0).setColor(color).setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, -1);
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		output.accept(new Vector3f(3.0f / 16, 2.0f / 16, 6.89f / 16));
		output.accept(new Vector3f(13.0f / 16, 14.0f / 16, 6.89f / 16));
	}

	public record Text(List<String> lines, List<Boolean> justified, byte[] image, boolean frontlight, ReaderLayout.Page page) {
		public Text(List<String> lines, List<Boolean> justified, byte[] image, boolean frontlight) {
			this(lines, justified, image, frontlight, null);
		}
		public static Text fromPage(ReaderLayout.Page page, boolean frontlight) {
			return new Text(page.lines().stream().map(ReaderLayout.Line::text).toList(),
					page.lines().stream().map(ReaderLayout.Line::justify).toList(), page.image(), frontlight, page);
		}
	}

	public record Unbaked() implements SpecialModelRenderer.Unbaked<Text> {
		public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

		@Override
		public SpecialModelRenderer<Text> bake(SpecialModelRenderer.BakingContext context) {
			return new ReaderTextRenderer();
		}

		@Override
		public MapCodec<Unbaked> type() {
			return CODEC;
		}
	}
}