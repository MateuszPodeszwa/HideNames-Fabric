package net.mc121.hide_names_fabric;

import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.Optional;

/**
 * Keeps players off the locator bar, so nobody can use it to find a player with a hidden name.
 *
 * <p>Minecraft has a value for how far away a player shows on the bar. This class turns it
 * down to zero. The change is never saved, so it is gone if the mod is removed.
 *
 * @author Mateusz Podeszwa
 * @see HideNamesSettings#isOnLocatorBar(java.util.UUID)
 */
public final class LocatorBarHider {
	private static final Identifier MODIFIER_ID = Identifier.of("hide-names-fabric", "hidden");

	private LocatorBarHider() {
	}

	/**
	 * Checks if this Minecraft version has a locator bar. It was added in 1.21.6.
	 */
	public static boolean hasLocatorBar() {
		return findRange().isPresent();
	}

	/**
	 * Updates everyone online.
	 *
	 * @param server the server to update
	 */
	public static void update(MinecraftServer server) {
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			update(player);
		}
	}

	/**
	 * Takes one player off the locator bar or puts them back.
	 *
	 * @param player the player to update
	 */
	public static void update(ServerPlayerEntity player) {
		if (!hasLocatorBar()) {
			return;
		}

		EntityAttributeInstance range = player.getAttributeInstance(findRange().get());
		if (range == null) {
			return;
		}

		boolean show = HideNamesSettings.get().isOnLocatorBar(player.getUuid());

		if (show) {
			range.removeModifier(MODIFIER_ID);
		} else if (!range.hasModifier(MODIFIER_ID)) {
			// Taking away all of the range leaves zero
			range.addTemporaryModifier(new EntityAttributeModifier(
					MODIFIER_ID, -1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	/**
	 * Finds the value that says how far away a player shows on the bar.
	 */
	private static Optional<RegistryEntry<EntityAttribute>> findRange() {
		// These two steps work in every 1.21 version. The shorter way changed in some of them
		return Registries.ATTRIBUTE.getOrEmpty(Identifier.of("minecraft", "waypoint_transmit_range"))
				.map(attribute -> Registries.ATTRIBUTE.getEntry(attribute));
	}
}