package io.github.devy4304.ereader.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

final class ReaderFrontlightRenderer {
	private static final Identifier SCREEN = Identifier.fromNamespaceAndPath("minecraft", "textures/block/white_concrete.png");

	private ReaderFrontlightRenderer() {
	}

	static void submit(boolean frontlight, PoseStack pose, SubmitNodeCollector collector) {
		if (!frontlight) return;
		collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(SCREEN), (p, vertices) -> {
			vertex(vertices, p, 13, 14, 0, 0);
			vertex(vertices, p, 13, 2, 0, 1);
			vertex(vertices, p, 3, 2, 1, 1);
			vertex(vertices, p, 3, 14, 1, 0);
		});
	}

	private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v) {
		vertices.addVertex(pose, x / 16, y / 16, 6.895f / 16).setColor(0xFFFFFFFF).setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, -1);
	}
}