package net.mc121.hide_names_fabric;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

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
	public static boolean canSeeName(ServerWorld world, ServerPlayerEntity viewer, ServerPlayerEntity target) {
		HideNamesSettings settings = HideNamesSettings.get();

		if (settings.isHidden(target.getUuid()) || !isCloseEnough(world, viewer, target)) {
			return false;
		}

		// In sight and look mode a player can hide their own name by holding shift
		boolean isHiding = target.isSneaking();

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
	private static boolean isCloseEnough(ServerWorld world, ServerPlayerEntity viewer, ServerPlayerEntity target) {
		int maxDistance = HideNamesSettings.get().getMaxDistance();

		return viewer.squaredDistanceTo(target) <= maxDistance * maxDistance
				&& world.getPlayers().contains(target);
	}

	/**
	 * Checks if there is only air between the eyes of both players. Glass, plants and water
	 * all count as being in the way.
	 */
	private static boolean isNothingBetween(ServerWorld world, ServerPlayerEntity viewer, ServerPlayerEntity target) {
		HitResult hit = world.raycast(new RaycastContext(
				viewer.getEyePos(),
				target.getEyePos(),
				RaycastContext.ShapeType.OUTLINE,
				RaycastContext.FluidHandling.ANY,
				viewer));

		return hit.getType() == HitResult.Type.MISS;
	}

	/**
	 * Checks if the viewer has the middle of the screen on the target.
	 */
	private static boolean isLookingAt(ServerPlayerEntity viewer, ServerPlayerEntity target) {
		Vec3d start = viewer.getEyePos();
		Vec3d end = start.add(viewer.getRotationVec(1).multiply(HideNamesSettings.get().getMaxDistance() + 1));

		return target.getBoundingBox().expand(EXTRA_AIM_SPACE).raycast(start, end).isPresent();
	}
}