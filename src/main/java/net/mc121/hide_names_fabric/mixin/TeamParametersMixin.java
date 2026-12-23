package net.mc121.hide_names_fabric.mixin;

import net.mc121.hide_names_fabric.HideNamesSettings;
import net.mc121.hide_names_fabric.NameMode;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hides the names of players who are in a real team.
 *
 * <p>This only changes what is sent to players. The setting saved on the server stays
 * the same, so it works as before if the mod is removed.
 *
 * @author Mateusz Podeszwa
 */
@Mixin(ClientboundSetPlayerTeamPacket.Parameters.class)
public abstract class TeamParametersMixin {

	/**
	 * Tells players that the names in this team are never shown, unless an admin has
	 * picked the normal mode.
	 */
	@Redirect(
			method = "<init>(Lnet/minecraft/world/scores/PlayerTeam;)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/scores/PlayerTeam;getNameTagVisibility()Lnet/minecraft/world/scores/Team$Visibility;"
			)
	)
	private static Team.Visibility hideTeamNames(PlayerTeam team) {
		// The hidden team also goes through here and must keep its own setting
		if (HideNamesSettings.get().getMode() != NameMode.NORMAL) {
			return Team.Visibility.NEVER;
		}
		return team.getNameTagVisibility();
	}
}
