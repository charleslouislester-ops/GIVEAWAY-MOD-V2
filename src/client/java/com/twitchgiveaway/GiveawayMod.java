package com.twitchgiveaway;

import com.mojang.blaze3d.platform.InputConstants;
import com.twitchgiveaway.core.Config;
import com.twitchgiveaway.core.Session;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class GiveawayMod implements ClientModInitializer {
	public static final String MOD_ID = "twitchgiveaway";

	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		Config.load(FabricLoader.getInstance().getConfigDir().resolve("twitchgiveaway.properties"));

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.twitchgiveaway.dashboard",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_L,
			category
		));

		Session.I.localMessage = msg -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[Giveaway] " + msg));
		};

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openKey.consumeClick()) {
				client.gui.setScreen(new DashboardScreen());
			}
		});

		GiveawayHud.register();
	}
}
