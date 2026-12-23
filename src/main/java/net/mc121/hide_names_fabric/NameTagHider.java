package net.mc121.hide_names_fabric;

import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hides and shows the names of players who are not in a team.
 *
 * <p>Minecraft can only hide a name through a team. This class tells each player's game
 * about a team that does not exist on the server, so the real scoreboard and the
 * world save are never changed. Each player gets their own version of this team, so one
 * player can see a name that another player cannot.
 *
 * <p>Players who are in a real team are handled by
 * {@link net.mc121.hide_names_fabric.mixin.TeamParametersMixin}.
 *
 * @author Mateusz Podeszwa
 * @see NameVisibility
 */
public final class NameTagHider {
	private static final String HIDDEN_TEAM_NAME = "hide-names-fabric";

	// For each player online, the names that are hidden in their game. This must always match
	// what their game knows, because it fails if told to remove a name that is not there.
	private static final Map<UUID, Set<String>> HIDDEN_NAMES = new HashMap<>();

	private NameTagHider() {
	}

	/**
	 * Hides everyone from the new player, then hides the new player from everyone.
	 * The next update shows the names that should be visible.
	 *
	 * @param server the server the player joined
	 * @param newPlayer the player who joined
	 */
	public static void onPlayerJoin(MinecraftServer server, ServerPlayer newPlayer) {
		PlayerTeam hiddenTeam = createHiddenTeam();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getTeam() == null) {
				hiddenTeam.getPlayers().add(player.getScoreboardName());
			}
		}

		HIDDEN_NAMES.put(newPlayer.getUUID(), new HashSet<>(hiddenTeam.getPlayers()));
		newPlayer.connection.send(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(hiddenTeam, true));

		hideFromEveryone(server, newPlayer);
	}

	/**
	 * Checks what every player can see, and hides or shows the names that have changed.
	 *
	 * @param server the server to update
	 */
	public static void update(MinecraftServer server) {
		// Forget players who have left. Doing it here keeps all the work on the server thread
		HIDDEN_NAMES.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);

		for (ServerLevel world : server.getAllLevels()) {
			for (ServerPlayer viewer : world.players()) {
				updateViewer(server, world, viewer);
			}
		}
	}

	/**
	 * Hides or shows the names that one player can see.
	 */
	private static void updateViewer(MinecraftServer server, ServerLevel world, ServerPlayer viewer) {
		for (ServerPlayer target : server.getPlayerList().getPlayers()) {
			if (viewer == target || target.getTeam() != null) {
				continue;
			}

			if (NameVisibility.canSeeName(world, viewer, target)) {
				showName(viewer, target.getScoreboardName());
			} else {
				hideName(viewer, target.getScoreboardName());
			}
		}
	}

	/**
	 * Sends every real team again. Use this after the mode changes.
	 *
	 * @param server the server to update
	 */
	public static void updateRealTeams(MinecraftServer server) {
		for (PlayerTeam team : server.getScoreboard().getPlayerTeams()) {
			server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, false));
		}
	}

	/**
	 * Hides a player who has just left a real team. Does nothing if the player is offline
	 * or is still in a team.
	 *
	 * @param server the server the player is on
	 * @param playerName the name of the player
	 */
	public static void onLeaveTeam(MinecraftServer server, String playerName) {
		ServerPlayer player = server.getPlayerList().getPlayerByName(playerName);

		if (player != null) {
			hideFromEveryone(server, player);
		}
	}

	/**
	 * Notes that a player is now in a real team. Their game takes them out of the hidden team
	 * by itself, because a player can only be in one team.
	 *
	 * @param playerName the name of the player
	 */
	public static void onJoinTeam(String playerName) {
		for (Set<String> names : HIDDEN_NAMES.values()) {
			names.remove(playerName);
		}
	}

	/**
	 * Hides a player from everyone online, unless the player is in a real team.
	 */
	private static void hideFromEveryone(MinecraftServer server, ServerPlayer player) {
		if (player.getTeam() != null) {
			return;
		}

		for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
			hideName(viewer, player.getScoreboardName());
		}
	}

	/**
	 * Hides a name in the game of one player.
	 */
	private static void hideName(ServerPlayer viewer, String name) {
		Set<String> names = HIDDEN_NAMES.get(viewer.getUUID());

		if (names != null && names.add(name)) {
			viewer.connection.send(ClientboundSetPlayerTeamPacket.createPlayerPacket(
					createHiddenTeam(), name, ClientboundSetPlayerTeamPacket.Action.ADD));
		}
	}

	/**
	 * Shows a name in the game of one player.
	 */
	private static void showName(ServerPlayer viewer, String name) {
		Set<String> names = HIDDEN_NAMES.get(viewer.getUUID());

		if (names != null && names.remove(name)) {
			viewer.connection.send(ClientboundSetPlayerTeamPacket.createPlayerPacket(
					createHiddenTeam(), name, ClientboundSetPlayerTeamPacket.Action.REMOVE));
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
}