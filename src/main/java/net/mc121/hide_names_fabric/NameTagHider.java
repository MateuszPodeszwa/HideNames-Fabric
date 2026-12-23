package net.mc121.hide_names_fabric;

import net.minecraft.network.packet.s2c.play.TeamS2CPacket;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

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
 * {@link net.mc121.hide_names_fabric.mixin.SerializableTeamMixin}.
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
	public static void onPlayerJoin(MinecraftServer server, ServerPlayerEntity newPlayer) {
		Team hiddenTeam = createHiddenTeam();

		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			if (player.getScoreboardTeam() == null) {
				hiddenTeam.getPlayerList().add(player.getNameForScoreboard());
			}
		}

		HIDDEN_NAMES.put(newPlayer.getUuid(), new HashSet<>(hiddenTeam.getPlayerList()));
		newPlayer.networkHandler.sendPacket(TeamS2CPacket.updateTeam(hiddenTeam, true));

		hideFromEveryone(server, newPlayer);
	}

	/**
	 * Checks what every player can see, and hides or shows the names that have changed.
	 *
	 * @param server the server to update
	 */
	public static void update(MinecraftServer server) {
		// Forget players who have left. Doing it here keeps all the work on the server thread
		HIDDEN_NAMES.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);

		for (ServerWorld world : server.getWorlds()) {
			for (ServerPlayerEntity viewer : world.getPlayers()) {
				updateViewer(server, world, viewer);
			}
		}
	}

	/**
	 * Hides or shows the names that one player can see.
	 */
	private static void updateViewer(MinecraftServer server, ServerWorld world, ServerPlayerEntity viewer) {
		for (ServerPlayerEntity target : server.getPlayerManager().getPlayerList()) {
			if (viewer == target || target.getScoreboardTeam() != null) {
				continue;
			}

			if (NameVisibility.canSeeName(world, viewer, target)) {
				showName(viewer, target.getNameForScoreboard());
			} else {
				hideName(viewer, target.getNameForScoreboard());
			}
		}
	}

	/**
	 * Sends every real team again. Use this after the mode changes.
	 *
	 * @param server the server to update
	 */
	public static void updateRealTeams(MinecraftServer server) {
		for (Team team : server.getScoreboard().getTeams()) {
			server.getPlayerManager().sendToAll(TeamS2CPacket.updateTeam(team, false));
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
		ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerName);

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
	private static void hideFromEveryone(MinecraftServer server, ServerPlayerEntity player) {
		if (player.getScoreboardTeam() != null) {
			return;
		}

		for (ServerPlayerEntity viewer : server.getPlayerManager().getPlayerList()) {
			hideName(viewer, player.getNameForScoreboard());
		}
	}

	/**
	 * Hides a name in the game of one player.
	 */
	private static void hideName(ServerPlayerEntity viewer, String name) {
		Set<String> names = HIDDEN_NAMES.get(viewer.getUuid());

		if (names != null && names.add(name)) {
			viewer.networkHandler.sendPacket(TeamS2CPacket.changePlayerTeam(
					createHiddenTeam(), name, TeamS2CPacket.Operation.ADD));
		}
	}

	/**
	 * Shows a name in the game of one player.
	 */
	private static void showName(ServerPlayerEntity viewer, String name) {
		Set<String> names = HIDDEN_NAMES.get(viewer.getUuid());

		if (names != null && names.remove(name)) {
			viewer.networkHandler.sendPacket(TeamS2CPacket.changePlayerTeam(
					createHiddenTeam(), name, TeamS2CPacket.Operation.REMOVE));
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
}