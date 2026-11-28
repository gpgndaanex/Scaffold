package dev.scaffold;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ScaffoldMod implements ModInitializer {
	public static final String MOD_ID = "scaffold";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Scaffold initializing");

		// Common (server + client) game logic goes here.
		ServerLifecycleEvents.SERVER_STARTED.register(server ->
				LOGGER.info("Scaffold ready on a {} server", server.getClass().getSimpleName()));
	}
}
