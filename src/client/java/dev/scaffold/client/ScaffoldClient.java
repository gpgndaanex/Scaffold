package dev.scaffold.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.scaffold.ScaffoldMod;
import dev.scaffold.client.gui.ScaffoldScreen;
import dev.scaffold.client.module.Modules;
import dev.scaffold.client.module.modules.ScaffoldModule;
import dev.scaffold.client.module.modules.SilentRotationModule;
import dev.scaffold.client.rotation.Rotations;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class ScaffoldClient implements ClientModInitializer {
	private static KeyMapping openGuiKey;
	private static KeyMapping toggleScaffoldKey;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(ScaffoldMod.MOD_ID, "main")
		);

		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.scaffold.gui",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				category
		));

		toggleScaffoldKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.scaffold.toggle",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_R,
				category
		));

		Modules.MANAGER.register(new ScaffoldModule());
		Modules.MANAGER.register(new SilentRotationModule());

		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			// The held rotation has to be in place before the modules send any packets.
			Rotations.beginTick(mc);
			handleKeys(mc);
			Modules.MANAGER.onTick(mc);
		});

		ClientTickEvents.END_CLIENT_TICK.register(Rotations::endTick);

		ScaffoldMod.LOGGER.info("Scaffold client initialized");
	}

	private static void handleKeys(Minecraft mc) {
		while (openGuiKey.consumeClick()) {
			if (mc.screen == null) {
				mc.setScreen(new ScaffoldScreen());
			}
		}

		while (toggleScaffoldKey.consumeClick()) {
			ScaffoldModule module = Modules.MANAGER.get(ScaffoldModule.class);

			if (module != null) {
				module.toggle();
			}
		}
	}
}
