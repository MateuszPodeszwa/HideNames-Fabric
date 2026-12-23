package net.mc121.hide_names_fabric;

import net.fabricmc.api.ModInitializer;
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

	/**
	 * Asks the server to hide names each time a player joins.
	 */
	@Override
	public void onInitialize() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				NameTagHider.onPlayerJoin(server, handler.getPlayer()));

		LOGGER.info("Player name tags are hidden");
	}
}