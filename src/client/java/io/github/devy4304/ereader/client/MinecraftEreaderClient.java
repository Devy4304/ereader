package io.github.devy4304.ereader.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.devy4304.ereader.MinecraftEreader;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public class MinecraftEreaderClient implements ClientModInitializer {
	public static InteractionHand raisedHand;

	@Override
	public void onInitializeClient() {
		ReaderTextRenderer.register();
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() && player.getItemInHand(hand).is(MinecraftEreader.READER)) {
				raisedHand = raisedHand == hand ? null : hand;
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		KeyMapping.Category category = KeyMapping.Category.register(MinecraftEreader.id("reader"));
		KeyMapping next = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ereader.next", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, category));
		KeyMapping previous = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ereader.previous", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, category));
		KeyMapping light = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ereader.light", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, category));
		KeyMapping reload = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ereader.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || (raisedHand != null && !client.player.getItemInHand(raisedHand).is(MinecraftEreader.READER))) raisedHand = null;
			boolean holding = client.player != null && client.gui.screen() == null &&
					(client.player.getMainHandItem().is(MinecraftEreader.READER) || client.player.getOffhandItem().is(MinecraftEreader.READER));
			while (next.consumeClick()) if (holding) ReaderState.nextPage();
			while (previous.consumeClick()) if (holding) ReaderState.previousPage();
			while (light.consumeClick()) if (holding) ReaderState.toggleFrontlight();
			while (reload.consumeClick()) {
				if (holding) {
					client.gui.setScreen(new ReaderLibraryScreen(client.gameDirectory.toPath().resolve("ereader")));
					holding = false;
				}
			}
		});
	}
}