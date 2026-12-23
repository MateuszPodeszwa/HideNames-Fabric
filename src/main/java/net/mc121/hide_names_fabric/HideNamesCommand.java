package net.mc121.hide_names_fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Adds the hidenames command, which lets admins hide or show names while the server is running.
 *
 * <pre>
 * /hidenames toggle all true
 * /hidenames toggle Steve false
 * /hidenames mode sight
 * /hidenames distance 40
 * /hidenames locator true
 * </pre>
 *
 * @author Mateusz Podeszwa
 * @see HideNamesSettings
 */
public final class HideNamesCommand {
	private HideNamesCommand() {
	}

	/**
	 * Adds the command to the server.
	 */
	public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
		// Whoever can use the team command can use this one. The way to check for
		// admins is not the same in every Minecraft version, but this is.
		Predicate<ServerCommandSource> isAdmin = dispatcher.getRoot().getChild("team").getRequirement();

		LiteralArgumentBuilder<ServerCommandSource> modes = CommandManager.literal("mode");
		for (NameMode mode : NameMode.values()) {
			modes.then(CommandManager.literal(mode.name().toLowerCase(Locale.ROOT))
					.executes(context -> setMode(context, mode)));
		}

		if (LocatorBarHider.hasLocatorBar()) {
			dispatcher.register(CommandManager.literal("hidenames")
					.requires(isAdmin)
					.then(CommandManager.literal("locator")
							.then(CommandManager.literal("true").executes(context -> setLocatorBar(context, true)))
							.then(CommandManager.literal("false").executes(context -> setLocatorBar(context, false)))));
		}

		dispatcher.register(CommandManager.literal("hidenames")
				.requires(isAdmin)
				.then(modes)
				.then(CommandManager.literal("distance")
						.then(CommandManager.argument("blocks", IntegerArgumentType.integer(1, HideNamesSettings.LARGEST_DISTANCE))
								.executes(HideNamesCommand::setDistance)))
				.then(CommandManager.literal("toggle")
						.then(CommandManager.literal("all")
								.then(CommandManager.literal("true").executes(context -> setMode(context, NameMode.HIDDEN)))
								.then(CommandManager.literal("false").executes(context -> setMode(context, NameMode.NORMAL))))
						.then(CommandManager.argument("players", EntityArgumentType.players())
								.then(CommandManager.literal("true").executes(context -> togglePlayers(context, true)))
								.then(CommandManager.literal("false").executes(context -> togglePlayers(context, false))))));
	}

	/**
	 * Changes how the names of everyone are treated.
	 */
	private static int setMode(CommandContext<ServerCommandSource> context, NameMode mode) {
		HideNamesSettings.get().setMode(mode);
		NameTagHider.update(context.getSource().getServer());
		NameTagHider.updateRealTeams(context.getSource().getServer());

		sendMessage(context, mode.getMessage());
		return 1;
	}

	/**
	 * Changes how far away names can be seen.
	 */
	private static int setDistance(CommandContext<ServerCommandSource> context) {
		int blocks = IntegerArgumentType.getInteger(context, "blocks");

		HideNamesSettings.get().setMaxDistance(blocks);
		NameTagHider.update(context.getSource().getServer());

		sendMessage(context, "Player names can now be seen from up to " + blocks + " blocks away");
		return blocks;
	}

	/**
	 * Turns the normal locator bar on or off.
	 */
	private static int setLocatorBar(CommandContext<ServerCommandSource> context, boolean normal) {
		HideNamesSettings.get().setNormalLocatorBar(normal);
		LocatorBarHider.update(context.getSource().getServer());

		sendMessage(context, normal
				? "The locator bar now shows players like in the normal game"
				: "The locator bar no longer shows players with hidden names");
		return 1;
	}

	/**
	 * Hides or shows the names of the chosen players.
	 */
	private static int togglePlayers(CommandContext<ServerCommandSource> context, boolean hidden) throws CommandSyntaxException {
		Collection<ServerPlayerEntity> players = EntityArgumentType.getPlayers(context, "players");

		for (ServerPlayerEntity player : players) {
			HideNamesSettings.get().setPlayer(player.getUuid(), hidden);

			String name = player.getNameForScoreboard();
			if (player.getScoreboardTeam() != null) {
				sendMessage(context, name + " is in a team, so this will only work after they leave it");
			} else {
				sendMessage(context, hidden ? name + " now has a hidden name" : name + " now has a visible name");
			}
		}

		NameTagHider.update(context.getSource().getServer());
		return players.size();
	}

	/**
	 * Replies to the person who used the command and tells the other admins.
	 */
	private static void sendMessage(CommandContext<ServerCommandSource> context, String message) {
		context.getSource().sendFeedback(() -> Text.literal(message), true);
	}
}