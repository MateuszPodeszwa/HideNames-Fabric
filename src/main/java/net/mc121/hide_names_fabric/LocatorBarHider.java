package net.mc121.hide_names_fabric;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;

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
	private static final Identifier MODIFIER_ID = Identifier.fromNamespaceAndPath("hide-names-fabric", "hidden");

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
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			update(player);
		}
	}

	/**
	 * Takes one player off the locator bar or puts them back.
	 *
	 * @param player the player to update
	 */
	public static void update(ServerPlayer player) {
		if (!hasLocatorBar()) {
			return;
		}

		AttributeInstance range = player.getAttribute(findRange().get());
		if (range == null) {
			return;
		}

		boolean show = HideNamesSettings.get().isOnLocatorBar(player.getUUID());

		if (show) {
			range.removeModifier(MODIFIER_ID);
		} else if (!range.hasModifier(MODIFIER_ID)) {
			// Taking away all of the range leaves zero
			range.addTransientModifier(new AttributeModifier(
					MODIFIER_ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	/**
	 * Finds the value that says how far away a player shows on the bar.
	 */
	private static Optional<? extends Holder<Attribute>> findRange() {
		return BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("minecraft", "waypoint_transmit_range"));
	}
}