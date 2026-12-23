package net.mc121.hide_names_fabric.mixin;

import net.minecraft.network.packet.s2c.play.TeamS2CPacket;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Team;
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
@Mixin(TeamS2CPacket.SerializableTeam.class)
public abstract class SerializableTeamMixin {

	/**
	 * Tells players that the names in this team are never shown.
	 */
	@Redirect(
			method = "<init>(Lnet/minecraft/scoreboard/Team;)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/scoreboard/Team;getNameTagVisibilityRule()Lnet/minecraft/scoreboard/AbstractTeam$VisibilityRule;"
			)
	)
	private AbstractTeam.VisibilityRule neverShowNames(Team team) {
		return AbstractTeam.VisibilityRule.NEVER;
	}
}
