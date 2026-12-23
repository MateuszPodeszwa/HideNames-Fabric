package net.mc121.hide_names_fabric;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

/**
 * Decides if one player can see the name of another player.
 *
 * <p>This class only answers the question. {@link NameTagHider} does the hiding.
 *
 * @author Mateusz Podeszwa
 * @see NameMode
 */
public final class NameVisibility {
	// Makes it a little easier to look at a player who is far away
	private static final double EXTRA_AIM_SPACE = 0.3;

	private NameVisibility() {
	}

	/**
	 * Checks if the viewer can see the name of the target.
	 *
	 * @param world the world the viewer is in
	 * @param viewer the player who is looking
	 * @param target the player whose name may be shown
	 */
	public static boolean canSeeName(ServerLevel world, ServerPlayer viewer, ServerPlayer target) {
		HideNamesSettings settings = HideNamesSettings.get();

		if (settings.isHidden(target.getUUID()) || !isCloseEnough(world, viewer, target)) {
			return false;
		}

		// In sight and look mode a player can hide their own name by holding shift
		boolean isHiding = target.isShiftKeyDown();

		return switch (settings.getMode()) {
			// In hidden mode only players picked by an admin get this far
			case HIDDEN, NORMAL -> true;
			case SIGHT -> !isHiding && isNothingBetween(world, viewer, target);
			case LOOK -> !isHiding && isLookingAt(viewer, target) && isNothingBetween(world, viewer, target);
		};
	}

	/**
	 * Checks if both players are in the same world and within the distance limit.
	 */
	private static boolean isCloseEnough(ServerLevel world, ServerPlayer viewer, ServerPlayer target) {
		int maxDistance = HideNamesSettings.get().getMaxDistance();

		return viewer.distanceToSqr(target) <= maxDistance * maxDistance
				&& world.players().contains(target);
	}

	/**
	 * Checks if there is only air between the eyes of both players. Glass, plants and water
	 * all count as being in the way.
	 */
	private static boolean isNothingBetween(ServerLevel world, ServerPlayer viewer, ServerPlayer target) {
		HitResult hit = world.clip(new ClipContext(
				viewer.getEyePosition(),
				target.getEyePosition(),
				ClipContext.Block.OUTLINE,
				ClipContext.Fluid.ANY,
				viewer));

		return hit.getType() == HitResult.Type.MISS;
	}

	/**
	 * Checks if the viewer has the middle of the screen on the target.
	 */
	private static boolean isLookingAt(ServerPlayer viewer, ServerPlayer target) {
		Vec3 start = viewer.getEyePosition();
		Vec3 end = start.add(viewer.getViewVector(1).scale(HideNamesSettings.get().getMaxDistance() + 1));

		return target.getBoundingBox().inflate(EXTRA_AIM_SPACE).clip(start, end).isPresent();
	}
}