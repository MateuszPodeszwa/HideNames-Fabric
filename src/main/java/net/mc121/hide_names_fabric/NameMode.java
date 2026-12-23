package net.mc121.hide_names_fabric;

/**
 * The ways the mod can treat player names. An admin picks one for the whole server.
 *
 * @author Mateusz Podeszwa
 * @see NameVisibility
 */
public enum NameMode {
	/** Names are never shown. */
	HIDDEN("Player names are now hidden"),

	/** Names are shown like in the normal game. */
	NORMAL("Player names are now visible"),

	/** Names are shown when nothing is in the way. */
	SIGHT("Player names now show only when nothing is in the way"),

	/** Names are shown when nothing is in the way and you look straight at the player. */
	LOOK("Player names now show only when you look straight at a player");

	private final String message;

	NameMode(String message) {
		this.message = message;
	}

	/**
	 * Gets the text an admin sees after picking this mode.
	 */
	public String getMessage() {
		return message;
	}
}