package net.mc121.hide_names_fabric;

import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;

import java.lang.reflect.Method;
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
	public static void onPlayerJoin(MinecraftServer server, ServerPlayer newPlayer) {
		HIDDEN_NAMES.put(newPlayer.getUUID(), new HashMap<>());
		someoneJoined = true;

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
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
		HIDDEN_NAMES.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
		someoneJoined = false;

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
			if (NameVisibility.canSeeName(world, viewer, target)) {
				showName(viewer, target.getScoreboardName(), target.getTeam());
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
		PlayerTeam realTeam = server.getScoreboard().getPlayersTeam(playerName);

		for (UUID id : HIDDEN_NAMES.keySet()) {
			ServerPlayer viewer = server.getPlayerList().getPlayer(id);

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

		if (server.getPlayerList().getPlayerByName(playerName) == null) {
			return;
		}

		update(server);
	}

	/**
	 * Hides a name in the game of one player.
	 */
	private static void hideName(ServerPlayer viewer, ServerPlayer target) {
		Map<String, String> names = HIDDEN_NAMES.get(viewer.getUUID());
		String name = target.getScoreboardName();

		if (viewer == target || names == null || names.containsKey(name)) {
			return;
		}

		PlayerTeam hiddenTeam = createHiddenTeam(target);
		names.put(name, hiddenTeam.getName());
		viewer.connection.send(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(hiddenTeam, true));
	}

	/**
	 * Shows a name in the game of one player.
	 */
	private static void showName(ServerPlayer viewer, String name, PlayerTeam realTeam) {
		Map<String, String> names = HIDDEN_NAMES.get(viewer.getUUID());
		String hiddenTeamName = names == null ? null : names.remove(name);

		if (hiddenTeamName == null) {
			return;
		}

		if (realTeam != null) {
			viewer.connection.send(ClientboundSetPlayerTeamPacket.createPlayerPacket(
					realTeam, name, ClientboundSetPlayerTeamPacket.Action.ADD));
		}

		PlayerTeam hiddenTeam = new PlayerTeam(new Scoreboard(), hiddenTeamName);
		viewer.connection.send(ClientboundSetPlayerTeamPacket.createRemovePacket(hiddenTeam));
	}

	/**
	 * Makes a hidden team with one player in it. It uses its own empty scoreboard so the real
	 * one is not touched.
	 *
	 * <p>If the player is in a real team, the hidden team looks the same. This keeps the colour
	 * and the order of the player list.
	 */
	private static PlayerTeam createHiddenTeam(ServerPlayer player) {
		String name = player.getScoreboardName();
		PlayerTeam realTeam = player.getTeam();
		String start = realTeam == null ? "" : realTeam.getName();

		PlayerTeam team = new PlayerTeam(new Scoreboard(), start + " hide-names " + name);
		team.getPlayers().add(name);

		if (realTeam != null) {
			team.setDisplayName(realTeam.getDisplayName());
			copyColour(realTeam, team);
			team.setPlayerPrefix(realTeam.getPlayerPrefix());
			team.setPlayerSuffix(realTeam.getPlayerSuffix());
			team.setCollisionRule(realTeam.getCollisionRule());
		}

		team.setNameTagVisibility(Team.Visibility.NEVER);

		// Without this, players could see each other after drinking an invisibility potion
		team.setSeeFriendlyInvisibles(false);

		return team;
	}

	/**
	 * Copies the colour of a team.
	 *
	 * <p>Minecraft 26.2 changed the type of the colour, so code made for 26.1 cannot use it
	 * directly there. Finding the methods by name works on both.
	 */
	private static void copyColour(PlayerTeam from, PlayerTeam to) {
		try {
			Method getColour = PlayerTeam.class.getMethod("getColor");
			Method setColour = PlayerTeam.class.getMethod("setColor", getColour.getReturnType());
			setColour.invoke(to, getColour.invoke(from));
		} catch (ReflectiveOperationException e) {
			// The name is still hidden, it only loses its colour
			HideNamesFabric.LOGGER.warn("Could not copy the colour of team {}", from.getName(), e);
		}
	}
}