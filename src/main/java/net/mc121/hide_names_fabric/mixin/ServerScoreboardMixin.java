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

/**
 * Keeps names hidden when players leave a team or when a team is deleted.
 *
 * @author Mateusz Podeszwa
 * @see NameTagHider#hideAgain(MinecraftServer, String)
 */
@Mixin(ServerScoreboard.class)
public abstract class ServerScoreboardMixin {
	@Shadow
	@Final
	private MinecraftServer server;

	/**
	 * Hides a player again after they leave a team.
	 */
	@Inject(method = "removePlayerFromTeam", at = @At("TAIL"))
	private void hidePlayerWhoLeftTeam(String playerName, PlayerTeam team, CallbackInfo ci) {
		NameTagHider.hideAgain(server, playerName);
	}

	/**
	 * Hides every member again after their team is deleted.
	 */
	@Inject(method = "onTeamRemoved", at = @At("TAIL"))
	private void hidePlayersOfDeletedTeam(PlayerTeam team, CallbackInfo ci) {
		for (String playerName : team.getPlayers()) {
			NameTagHider.hideAgain(server, playerName);
		}
	}
}
