package net.mc121.hide_names_fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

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
	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		// Whoever can use the team command can use this one. The way to check for
		// admins is not the same in every Minecraft version, but this is.
		Predicate<CommandSourceStack> isAdmin = dispatcher.getRoot().getChild("team").getRequirement();

		LiteralArgumentBuilder<CommandSourceStack> modes = Commands.literal("mode");
		for (NameMode mode : NameMode.values()) {
			modes.then(Commands.literal(mode.name().toLowerCase(Locale.ROOT))
					.executes(context -> setMode(context, mode)));
		}

		if (LocatorBarHider.hasLocatorBar()) {
			dispatcher.register(Commands.literal("hidenames")
					.requires(isAdmin)
					.then(Commands.literal("locator")
							.then(Commands.literal("true").executes(context -> setLocatorBar(context, true)))
							.then(Commands.literal("false").executes(context -> setLocatorBar(context, false)))));
		}

		dispatcher.register(Commands.literal("hidenames")
				.requires(isAdmin)
				.then(modes)
				.then(Commands.literal("distance")
						.then(Commands.argument("blocks", IntegerArgumentType.integer(1, HideNamesSettings.LARGEST_DISTANCE))
								.executes(HideNamesCommand::setDistance)))
				.then(Commands.literal("toggle")
						.then(Commands.literal("all")
								.then(Commands.literal("true").executes(context -> setMode(context, NameMode.HIDDEN)))
								.then(Commands.literal("false").executes(context -> setMode(context, NameMode.NORMAL))))
						.then(Commands.argument("players", EntityArgument.players())
								.then(Commands.literal("true").executes(context -> togglePlayers(context, true)))
								.then(Commands.literal("false").executes(context -> togglePlayers(context, false))))));
	}

	/**
	 * Changes how the names of everyone are treated.
	 */
	private static int setMode(CommandContext<CommandSourceStack> context, NameMode mode) {
		HideNamesSettings.get().setMode(mode);
		NameTagHider.update(context.getSource().getServer());
		NameTagHider.updateRealTeams(context.getSource().getServer());

		sendMessage(context, mode.getMessage());
		return 1;
	}

	/**
	 * Changes how far away names can be seen.
	 */
	private static int setDistance(CommandContext<CommandSourceStack> context) {
		int blocks = IntegerArgumentType.getInteger(context, "blocks");

		HideNamesSettings.get().setMaxDistance(blocks);
		NameTagHider.update(context.getSource().getServer());

		sendMessage(context, "Player names can now be seen from up to " + blocks + " blocks away");
		return blocks;
	}

	/**
	 * Turns the normal locator bar on or off.
	 */
	private static int setLocatorBar(CommandContext<CommandSourceStack> context, boolean normal) {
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
	private static int togglePlayers(CommandContext<CommandSourceStack> context, boolean hidden) throws CommandSyntaxException {
		Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");

		for (ServerPlayer player : players) {
			HideNamesSettings.get().setPlayer(player.getUUID(), hidden);

			String name = player.getScoreboardName();
			if (player.getTeam() != null) {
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
	private static void sendMessage(CommandContext<CommandSourceStack> context, String message) {
		context.getSource().sendSuccess(() -> Component.literal(message), true);
	}
}