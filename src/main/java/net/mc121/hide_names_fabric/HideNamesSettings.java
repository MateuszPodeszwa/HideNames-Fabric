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
 * <p>There is one mode for everyone and a list of players who are treated differently.
 * In hidden mode the players in the list have a visible name. In every other mode the
 * players in the list have a hidden name.
 *
 * @author Mateusz Podeszwa
 * @see HideNamesCommand
 */
public final class HideNamesSettings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hide-names-fabric.json");

	// Minecraft never draws names further away than this
	public static final int LARGEST_DISTANCE = 64;
	private static final int DEFAULT_DISTANCE = 40;

	private static HideNamesSettings current = new HideNamesSettings();

	private NameMode mode = NameMode.HIDDEN;
	private int maxDistance = DEFAULT_DISTANCE;
	private boolean normalLocatorBar = false;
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

			if (saved != null && saved.isValid()) {
				current = saved;
			} else {
				HideNamesFabric.LOGGER.error("The settings in {} are not right, so all names are hidden", FILE);
			}
		} catch (IOException | JsonParseException e) {
			HideNamesFabric.LOGGER.error("Could not read {}, so all names are hidden", FILE, e);
		}
	}

	/**
	 * Checks that someone did not break the settings when editing the file.
	 */
	private boolean isValid() {
		return mode != null && exceptions != null && maxDistance >= 1 && maxDistance <= LARGEST_DISTANCE;
	}

	/**
	 * Gets the mode used for everyone.
	 */
	public NameMode getMode() {
		return mode;
	}

	/**
	 * Gets how far away a name can be seen, in blocks.
	 */
	public int getMaxDistance() {
		return maxDistance;
	}

	/**
	 * Checks if the name of one player is hidden from everyone, no matter where they are.
	 */
	public boolean isHidden(UUID player) {
		boolean hiddenForAll = mode == NameMode.HIDDEN;

		if (exceptions.contains(player)) {
			return !hiddenForAll;
		}
		return hiddenForAll;
	}

	/**
	 * Checks if a player can show on the locator bar. The bar would give away players with a
	 * hidden name, so only the normal mode shows them unless an admin has turned the bar on.
	 */
	public boolean isOnLocatorBar(UUID player) {
		return normalLocatorBar || (mode == NameMode.NORMAL && !isHidden(player));
	}

	/**
	 * Changes if the locator bar works like in the normal game.
	 */
	public void setNormalLocatorBar(boolean normal) {
		normalLocatorBar = normal;
		save();
	}

	/**
	 * Changes the mode for everyone. This also clears the choices made for single players.
	 */
	public void setMode(NameMode newMode) {
		mode = newMode;
		exceptions.clear();
		save();
	}

	/**
	 * Changes how far away a name can be seen, in blocks.
	 */
	public void setMaxDistance(int blocks) {
		maxDistance = blocks;
		save();
	}

	/**
	 * Hides or shows the name of one player.
	 */
	public void setPlayer(UUID player, boolean hidden) {
		if (hidden == (mode == NameMode.HIDDEN)) {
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