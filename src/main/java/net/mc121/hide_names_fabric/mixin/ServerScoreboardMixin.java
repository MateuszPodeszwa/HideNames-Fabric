package net.mc121.hide_names_fabric.mixin;

import net.mc121.hide_names_fabric.NameTagHider;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Tells the mod when a team changes, so hidden names stay right.
 *
 * <p>This class only listens. It never changes a team.
 *
 * @author Mateusz Podeszwa
 * @see NameTagHider
 */
@Mixin(ServerScoreboard.class)
public abstract class ServerScoreboardMixin {
	@Shadow
	@Final
	private MinecraftServer server;

	/**
	 * Runs after a player joins a team.
	 */
	@Inject(method = "addPlayerToTeam", at = @At("RETURN"))
	private void afterPlayerJoinsTeam(String playerName, PlayerTeam team, CallbackInfoReturnable<Boolean> cir) {
		NameTagHider.afterTeamChange(server, playerName);
	}

	/**
	 * Runs before a player leaves a team.
	 */
	@Inject(method = "removePlayerFromTeam", at = @At("HEAD"))
	private void beforePlayerLeavesTeam(String playerName, PlayerTeam team, CallbackInfo ci) {
		NameTagHider.beforeLeavingTeam(server, playerName);
	}

	/**
	 * Runs after a player leaves a team.
	 */
	@Inject(method = "removePlayerFromTeam", at = @At("TAIL"))
	private void afterPlayerLeavesTeam(String playerName, PlayerTeam team, CallbackInfo ci) {
		NameTagHider.afterTeamChange(server, playerName);
	}

	/**
	 * Runs after the settings of a team change, such as its colour.
	 */
	@Inject(method = "onTeamChanged", at = @At("TAIL"))
	private void afterTeamSettingsChange(PlayerTeam team, CallbackInfo ci) {
		for (String playerName : List.copyOf(team.getPlayers())) {
			NameTagHider.afterTeamChange(server, playerName);
		}
	}

	/**
	 * Runs after a team is deleted.
	 */
	@Inject(method = "onTeamRemoved", at = @At("TAIL"))
	private void afterTeamIsDeleted(PlayerTeam team, CallbackInfo ci) {
		for (String playerName : List.copyOf(team.getPlayers())) {
			NameTagHider.afterTeamChange(server, playerName);
		}
	}
}