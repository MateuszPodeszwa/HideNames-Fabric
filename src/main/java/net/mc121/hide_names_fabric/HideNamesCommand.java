package net.mc121.hide_names_fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.function.Predicate;

/**
 * Adds the hidenames command, which lets admins hide or show names while the server is running.
 *
 * <pre>
 * /hidenames toggle all true
 * /hidenames toggle Steve false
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

		dispatcher.register(CommandManager.literal("hidenames")
				.requires(isAdmin)
				.then(CommandManager.literal("toggle")
						.then(CommandManager.literal("all")
								.then(CommandManager.argument("hidden", BoolArgumentType.bool())
										.executes(HideNamesCommand::toggleAll)))
						.then(CommandManager.argument("players", EntityArgumentType.players())
								.then(CommandManager.argument("hidden", BoolArgumentType.bool())
										.executes(HideNamesCommand::togglePlayers)))));
	}

	/**
	 * Hides or shows the names of everyone.
	 */
	private static int toggleAll(CommandContext<ServerCommandSource> context) {
		boolean hidden = BoolArgumentType.getBool(context, "hidden");

		HideNamesSettings.get().setAll(hidden);
		NameTagHider.refresh(context.getSource().getServer());

		sendMessage(context, hidden ? "All player names are now hidden" : "All player names are now visible");
		return 1;
	}

	/**
	 * Hides or shows the names of the chosen players.
	 */
	private static int togglePlayers(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
		boolean hidden = BoolArgumentType.getBool(context, "hidden");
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

		NameTagHider.refresh(context.getSource().getServer());
		return players.size();
	}

	/**
	 * Replies to the person who used the command and tells the other admins.
	 */
	private static void sendMessage(CommandContext<ServerCommandSource> context, String message) {
		context.getSource().sendFeedback(() -> Text.literal(message), true);
	}
}