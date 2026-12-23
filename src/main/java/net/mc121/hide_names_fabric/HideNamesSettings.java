package net.mc121.hide_names_fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Remembers whose name is hidden and saves it in the config folder.
 *
 * <p>There is one setting for everyone and a list of players who use the opposite.
 * For example, if all names are hidden, the players in the list have a visible name.
 *
 * @author Mateusz Podeszwa
 * @see HideNamesCommand
 */
public final class HideNamesSettings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hide-names-fabric.json");

	private static HideNamesSettings current = new HideNamesSettings();

	private boolean hideAll = true;
	private Set<UUID> exceptions = new HashSet<>();

	private HideNamesSettings() {
	}

	/**
	 * Gets the settings in use.
	 */
	public static HideNamesSettings get() {
		return current;
	}

	/**
	 * Reads the settings file. If the file is missing or broken, all names are hidden.
	 */
	public static void load() {
		current = new HideNamesSettings();

		if (Files.notExists(FILE)) {
			return;
		}

		try {
			HideNamesSettings saved = GSON.fromJson(Files.readString(FILE), HideNamesSettings.class);

			if (saved != null && saved.exceptions != null) {
				current = saved;
			}
		} catch (IOException | JsonParseException e) {
			HideNamesFabric.LOGGER.error("Could not read {}, so all names are hidden", FILE, e);
		}
	}

	/**
	 * Checks if names are hidden for everyone.
	 */
	public boolean isHideAll() {
		return hideAll;
	}

	/**
	 * Checks if the name of one player is hidden.
	 */
	public boolean isHidden(UUID player) {
		if (exceptions.contains(player)) {
			return !hideAll;
		}
		return hideAll;
	}

	/**
	 * Hides or shows every name. This also clears the choices made for single players.
	 */
	public void setAll(boolean hidden) {
		hideAll = hidden;
		exceptions.clear();
		save();
	}

	/**
	 * Hides or shows the name of one player.
	 */
	public void setPlayer(UUID player, boolean hidden) {
		if (hidden == hideAll) {
			exceptions.remove(player);
		} else {
			exceptions.add(player);
		}
		save();
	}

	/**
	 * Writes the settings to the file.
	 */
	private void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			HideNamesFabric.LOGGER.error("Could not save {}", FILE, e);
		}
	}
}