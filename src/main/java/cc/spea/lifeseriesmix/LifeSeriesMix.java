package cc.spea.lifeseriesmix;

import cc.spea.lifeseriesmix.vanilla.VanillaControls;
import cc.spea.lifeseriesmix.vanilla.VanillaDialogs;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LifeSeriesMix implements ModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("life-series-mix");

	private static final String TESTED_MINECRAFT = "26.3";
	private static final String TESTED_LIFE_SERIES = "1.5.11";

	@Override
	public void onInitialize() {
		warnIfUntested("minecraft", TESTED_MINECRAFT);
		warnIfUntested("lifeseries", TESTED_LIFE_SERIES);
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
			MixCommand.register(dispatcher);
			VanillaDialogs.register(dispatcher);
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Mix.refreshSecretHealth(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			VanillaControls.forget(handler.player);
			VanillaDialogs.forget(handler.player);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			VanillaControls.tick();
			VanillaDialogs.tick(server);
		});
	}

	/** Newer versions are let in on purpose. Hooks that no longer fit are skipped, so say where to look first. */
	private static void warnIfUntested(String mod, String tested) {
		String version = FabricLoader.getInstance().getModContainer(mod).orElseThrow().getMetadata().getVersion().getFriendlyString();
		if (version.split("\\+")[0].equals(tested)) return;
		LOGGER.warn("Life Series Mix was tested with {} {}, but this is {}. It may work, but some seasons might not mix properly. "
				+ "Back up your world, and check for mixin warnings above.", mod, tested, version);
	}
}
