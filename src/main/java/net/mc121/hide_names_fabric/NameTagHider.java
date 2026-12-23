package net.mc121.hide_names_fabric;

import net.minecraft.network.packet.s2c.play.TeamS2CPacket;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hides and shows the names of players.
 *
 * <p>Minecraft can only hide a name through a team. To hide a name, this class tells a
 * player's game that the other player is in a hidden team. That team does not exist on the
 * server, so the real teams and the world save are never changed. Each game is told
 * separately, so one player can see a name that another player cannot.
 *
 * <p>Players who are in a real team are treated like everyone else. They are put back into
 * their own team when their name is shown.
 *
 * @author Mateusz Podeszwa
 * @see NameVisibility
 */
public final class NameTagHider {
	// For each player online, the names that are hidden in their game and the hidden team used
	// for each name. This must always match what their game knows, because it fails if told to
	// take a player out of the wrong team.
	private static final Map<UUID, Map<String, String>> HIDDEN_NAMES = new HashMap<>();

	// True until the names have been hidden from a player who has just joined
	private static boolean someoneJoined = false;

	private NameTagHider() {
	}

	/**
	 * Forgets everything. Use this when a server starts.
	 */
	public static void reset() {
		HIDDEN_NAMES.clear();
		someoneJoined = false;
	}

	/**
	 * Hides the new player from everyone. The next update shows the names that should be visible.
	 *
	 * <p>Minecraft sends the real teams to the new player just after this, which would undo any
	 * name hidden here. So the names they see are hidden at the end of the same tick.
	 *
	 * @param server the server the player joined
	 * @param newPlayer the player who joined
	 */
	public static void onPlayerJoin(MinecraftServer server, ServerPlayerEntity newPlayer) {
		HIDDEN_NAMES.put(newPlayer.getUuid(), new HashMap<>());
		someoneJoined = true;

		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			hideName(player, newPlayer);
		}
	}

	/**
	 * Checks if someone has just joined and still needs an update.
	 */
	public static boolean hasSomeoneJoined() {
		return someoneJoined;
	}

	/**
	 * Checks what every player can see, and hides or shows the names that have changed.
	 *
	 * @param server the server to update
	 */
	public static void update(MinecraftServer server) {
		// Forget players who have left. Doing it here keeps all the work on the server thread
		HIDDEN_NAMES.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
		someoneJoined = false;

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
			if (NameVisibility.canSeeName(world, viewer, target)) {
				showName(viewer, target.getNameForScoreboard(), target.getScoreboardTeam());
			} else {
				hideName(viewer, target);
			}
		}
	}

	/**
	 * Puts a player back into their real team in every game. Minecraft needs this before it
	 * takes the player out of that team.
	 *
	 * @param server the server the player is on
	 * @param playerName the name of the player
	 */
	public static void beforeLeavingTeam(MinecraftServer server, String playerName) {
		Team realTeam = server.getScoreboard().getScoreHolderTeam(playerName);

		for (UUID id : HIDDEN_NAMES.keySet()) {
			ServerPlayerEntity viewer = server.getPlayerManager().getPlayer(id);

			if (viewer != null) {
				showName(viewer, playerName, realTeam);
			}
		}
	}

	/**
	 * Hides a player again after something about their team has changed.
	 *
	 * @param server the server the player is on
	 * @param playerName the name of the player
	 */
	public static void afterTeamChange(MinecraftServer server, String playerName) {
		// Teams are also loaded before anyone is online, and there is nothing to do then
		if (HIDDEN_NAMES.isEmpty()) {
			return;
		}

		// The hidden team is a copy of the old team, so it has to go. This is also needed for
		// players who are offline, or their name would show when they come back.
		beforeLeavingTeam(server, playerName);

		if (server.getPlayerManager().getPlayer(playerName) == null) {
			return;
		}

		update(server);
	}

	/**
	 * Hides a name in the game of one player.
	 */
	private static void hideName(ServerPlayerEntity viewer, ServerPlayerEntity target) {
		Map<String, String> names = HIDDEN_NAMES.get(viewer.getUuid());
		String name = target.getNameForScoreboard();

		if (viewer == target || names == null || names.containsKey(name)) {
			return;
		}

		Team hiddenTeam = createHiddenTeam(target);
		names.put(name, hiddenTeam.getName());
		viewer.networkHandler.sendPacket(TeamS2CPacket.updateTeam(hiddenTeam, true));
	}

	/**
	 * Shows a name in the game of one player.
	 */
	private static void showName(ServerPlayerEntity viewer, String name, Team realTeam) {
		Map<String, String> names = HIDDEN_NAMES.get(viewer.getUuid());
		String hiddenTeamName = names == null ? null : names.remove(name);

		if (hiddenTeamName == null) {
			return;
		}

		if (realTeam != null) {
			viewer.networkHandler.sendPacket(TeamS2CPacket.changePlayerTeam(
					realTeam, name, TeamS2CPacket.Operation.ADD));
		}

		Team hiddenTeam = new Team(new Scoreboard(), hiddenTeamName);
		viewer.networkHandler.sendPacket(TeamS2CPacket.updateRemovedTeam(hiddenTeam));
	}

	/**
	 * Makes a hidden team with one player in it. It uses its own empty scoreboard so the real
	 * one is not touched.
	 *
	 * <p>If the player is in a real team, the hidden team looks the same. This keeps the colour
	 * and the order of the player list.
	 */
	private static Team createHiddenTeam(ServerPlayerEntity player) {
		String name = player.getNameForScoreboard();
		Team realTeam = player.getScoreboardTeam();
		String start = realTeam == null ? "" : realTeam.getName();

		Team team = new Team(new Scoreboard(), start + " hide-names " + name);
		team.getPlayerList().add(name);

		if (realTeam != null) {
			team.setDisplayName(realTeam.getDisplayName());
			team.setColor(realTeam.getColor());
			team.setPrefix(realTeam.getPrefix());
			team.setSuffix(realTeam.getSuffix());
			team.setCollisionRule(realTeam.getCollisionRule());
		}

		team.setNameTagVisibilityRule(AbstractTeam.VisibilityRule.NEVER);

		// Without this, players could see each other after drinking an invisibility potion
		team.setShowFriendlyInvisibles(false);

		return team;
	}
}