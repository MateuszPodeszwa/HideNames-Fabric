package net.mc121.hide_names_fabric.mixin;

import net.mc121.hide_names_fabric.NameTagHider;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells the mod when players join or leave a team, or when a team is deleted.
 *
 * @author Mateusz Podeszwa
 * @see NameTagHider#onLeaveTeam(MinecraftServer, String)
 */
@Mixin(ServerScoreboard.class)
public abstract class ServerScoreboardMixin {
	@Shadow
	@Final
	private MinecraftServer server;

	/**
	 * Notes that a player is now in a team.
	 */
	@Inject(method = "addScoreHolderToTeam", at = @At("RETURN"))
	private void notePlayerWhoJoinedTeam(String playerName, Team team, CallbackInfoReturnable<Boolean> cir) {
		// This is false if the player was not added
		if (cir.getReturnValue()) {
			NameTagHider.onJoinTeam(playerName);
		}
	}

	/**
	 * Hides a player again after they leave a team.
	 */
	@Inject(method = "removeScoreHolderFromTeam", at = @At("TAIL"))
	private void hidePlayerWhoLeftTeam(String playerName, Team team, CallbackInfo ci) {
		NameTagHider.onLeaveTeam(server, playerName);
	}

	/**
	 * Hides every member again after their team is deleted.
	 */
	@Inject(method = "updateRemovedTeam", at = @At("TAIL"))
	private void hidePlayersOfDeletedTeam(Team team, CallbackInfo ci) {
		for (String playerName : team.getPlayerList()) {
			NameTagHider.onLeaveTeam(server, playerName);
		}
	}
}
