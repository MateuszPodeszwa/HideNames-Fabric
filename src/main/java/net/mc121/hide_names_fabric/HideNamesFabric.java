package net.mc121.hide_names_fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Starts the mod on the server.
 *
 * @author Mateusz Podeszwa
 * @see NameTagHider
 */
public class HideNamesFabric implements ModInitializer {
	public static final String MOD_ID = "hide-names-fabric";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// Names are checked four times a second, which is quick enough and light on the server
	private static final int TICKS_BETWEEN_CHECKS = 5;

	/**
	 * Loads the settings, adds the command and starts watching the players.
	 */
	@Override
	public void onInitialize() {
		HideNamesSettings.load();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				HideNamesCommand.register(dispatcher));

		ServerLifecycleEvents.SERVER_STARTING.register(server -> NameTagHider.reset());

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			NameTagHider.onPlayerJoin(server, handler.getPlayer());
			LocatorBarHider.update(handler.getPlayer());
		});

		// A player who comes back after dying is a new player to the server
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				LocatorBarHider.update(newPlayer));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % TICKS_BETWEEN_CHECKS == 0 || NameTagHider.hasSomeoneJoined()) {
				NameTagHider.update(server);
				LocatorBarHider.update(server);
			}
		});

		LOGGER.info("Hide Names is ready");
	}
}