package net.mc121.hide_names_fabric;

import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Hides the names of players who are not in a team.
 *
 * <p>Minecraft can only hide a name through a team. This class tells each player's game
 * about a team that does not exist on the server, so the real scoreboard and the
 * world save are never changed.
 *
 * <p>Players who are in a real team are handled by
 * {@link net.mc121.hide_names_fabric.mixin.TeamParametersMixin}.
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
	public static void onPlayerJoin(MinecraftServer server, ServerPlayer newPlayer) {
		PlayerTeam hiddenTeam = createHiddenTeam();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			addIfHidden(hiddenTeam, player);
		}
		addIfHidden(hiddenTeam, newPlayer);

		// The new player does not know about the hidden team yet, so send all of it
		newPlayer.connection.send(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(hiddenTeam, true));

		hideFromEveryone(server, newPlayer);
	}

	/**
	 * Updates the names for everyone online. Use this after the settings change.
	 *
	 * @param server the server to update
	 */
	public static void refresh(MinecraftServer server) {
		PlayerTeam hiddenTeam = createHiddenTeam();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			addIfHidden(hiddenTeam, player);
		}

		// Start again with a new hidden team, so players who are no longer hidden are taken out
		server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createRemovePacket(hiddenTeam));
		server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(hiddenTeam, true));

		for (PlayerTeam team : server.getScoreboard().getPlayerTeams()) {
			server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, false));
		}
	}

	/**
	 * Hides a player who has just left a real team. Does nothing if the player is offline,
	 * is still in a team or should have a visible name.
	 *
	 * @param server the server the player is on
	 * @param playerName the name of the player
	 */
	public static void hideAgain(MinecraftServer server, String playerName) {
		ServerPlayer player = server.getPlayerList().getPlayerByName(playerName);

		if (player != null) {
			hideFromEveryone(server, player);
		}
	}

	/**
	 * Adds a player to the hidden team in the game of everyone online.
	 */
	private static void hideFromEveryone(MinecraftServer server, ServerPlayer player) {
		if (shouldBeInHiddenTeam(player)) {
			server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createPlayerPacket(
					createHiddenTeam(), player.getScoreboardName(), ClientboundSetPlayerTeamPacket.Action.ADD));
		}
	}

	/**
	 * Makes the hidden team. It uses its own empty scoreboard so the real one is not touched.
	 */
	private static PlayerTeam createHiddenTeam() {
		PlayerTeam team = new PlayerTeam(new Scoreboard(), HIDDEN_TEAM_NAME);
		team.setNameTagVisibility(Team.Visibility.NEVER);

		// Without this, players could see each other after drinking an invisibility potion
		team.setSeeFriendlyInvisibles(false);

		return team;
	}

	/**
	 * Adds a player to the hidden team if they belong there.
	 */
	private static void addIfHidden(PlayerTeam hiddenTeam, ServerPlayer player) {
		if (shouldBeInHiddenTeam(player)) {
			hiddenTeam.getPlayers().add(player.getScoreboardName());
		}
	}

	/**
	 * Checks if a player has a hidden name and is not in a real team.
	 */
	private static boolean shouldBeInHiddenTeam(ServerPlayer player) {
		return player.getTeam() == null && HideNamesSettings.get().isHidden(player.getUUID());
	}
}