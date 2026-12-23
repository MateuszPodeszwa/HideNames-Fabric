package net.mc121.hide_names_fabric;

import net.minecraft.network.packet.s2c.play.TeamS2CPacket;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Hides the names of players who are not in a team.
 *
 * <p>Minecraft can only hide a name through a team. This class tells each player's game
 * about a team that does not exist on the server, so the real scoreboard and the
 * world save are never changed.
 *
 * <p>Players who are in a real team are handled by
 * {@link net.mc121.hide_names_fabric.mixin.SerializableTeamMixin}.
 *
 * @author Mateusz Podeszwa
 */
public final class NameTagHider {
	private static final String HIDDEN_TEAM_NAME = "hide-names-fabric";

	private NameTagHider() {
	}

	/**
	 * Hides everyone from the new player, then hides the new player from everyone.
	 *
	 * @param server the server the player joined
	 * @param newPlayer the player who joined
	 */
	public static void onPlayerJoin(MinecraftServer server, ServerPlayerEntity newPlayer) {
		Team hiddenTeam = createHiddenTeam();

		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			addIfNotInTeam(hiddenTeam, player);
		}
		addIfNotInTeam(hiddenTeam, newPlayer);

		// The new player does not know about the hidden team yet, so send all of it
		newPlayer.networkHandler.sendPacket(TeamS2CPacket.updateTeam(hiddenTeam, true));

		hideFromEveryone(server, newPlayer);
	}

	/**
	 * Hides a player who has just left a real team. Does nothing if the player is offline
	 * or is still in a team.
	 *
	 * @param server the server the player is on
	 * @param playerName the name of the player
	 */
	public static void hideAgain(MinecraftServer server, String playerName) {
		ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerName);

		if (player != null) {
			hideFromEveryone(server, player);
		}
	}

	/**
	 * Adds a player to the hidden team in the game of everyone online.
	 */
	private static void hideFromEveryone(MinecraftServer server, ServerPlayerEntity player) {
		if (player.getScoreboardTeam() == null) {
			server.getPlayerManager().sendToAll(TeamS2CPacket.changePlayerTeam(
					createHiddenTeam(), player.getNameForScoreboard(), TeamS2CPacket.Operation.ADD));
		}
	}

	/**
	 * Makes the hidden team. It uses its own empty scoreboard so the real one is not touched.
	 */
	private static Team createHiddenTeam() {
		Team team = new Team(new Scoreboard(), HIDDEN_TEAM_NAME);
		team.setNameTagVisibilityRule(AbstractTeam.VisibilityRule.NEVER);

		// Without this, players could see each other after drinking an invisibility potion
		team.setShowFriendlyInvisibles(false);

		return team;
	}

	/**
	 * Adds a player to the hidden team, unless they are already in a real one.
	 */
	private static void addIfNotInTeam(Team hiddenTeam, ServerPlayerEntity player) {
		if (player.getScoreboardTeam() == null) {
			hiddenTeam.getPlayerList().add(player.getNameForScoreboard());
		}
	}
}