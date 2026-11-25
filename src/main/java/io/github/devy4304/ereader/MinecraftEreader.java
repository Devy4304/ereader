package io.github.devy4304.ereader;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinecraftEreader implements ModInitializer {
	public static final String MOD_ID = "ereader";
	public static final ResourceKey<Item> READER_KEY = ResourceKey.create(Registries.ITEM, id("ereader"));
	public static final Item READER = Registry.register(BuiltInRegistries.ITEM, READER_KEY,
			new Item(new Item.Properties().setId(READER_KEY).stacksTo(1)));
	public static final ResourceKey<Item> BATTERY_KEY = ResourceKey.create(Registries.ITEM, id("battery"));
	public static final Item BATTERY = Registry.register(BuiltInRegistries.ITEM, BATTERY_KEY,
			new Item(new Item.Properties().setId(BATTERY_KEY)));

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(READER));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(BATTERY));
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("E-reader initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
