# How it works

This version is for Minecraft 26.4 to 26.4.1 and needs Java 25.

Minecraft can hide a name tag if the player is in a team that hides names. The mod uses this, so players do not need to install anything.

## Hidden teams

To hide a name, the server tells one player's game that the other player is in a hidden team. This team is never added to the real scoreboard, so nothing is saved in the world. The code is in `NameTagHider`.

Each game is told separately. This is how one player can see a name while another player cannot.

## Modes

An admin picks one mode for the whole server.

| Mode | When a name can be seen |
|---|---|
| `hidden` | Never |
| `normal` | Like in the normal game |
| `sight` | When nothing is in the way |
| `look` | When nothing is in the way and you look straight at the player |

Glass, plants and water all count as being in the way. No name can be seen from further away than the distance limit, which is 40 blocks unless an admin changes it.

In the sight and look modes, players can hide their own name by holding shift. Everyone can still see the player. This does nothing in the other two modes.

The server checks this four times a second, so a name can appear or go away up to a quarter of a second late. `NameVisibility` decides who can see a name, and `NameTagHider` only sends a message when something has changed.

## Players in a real team

They follow the same rules as everyone else. A player can only be in one team at a time, so while their name is hidden the other game thinks they are in a hidden copy of their team. The copy has the same colour, prefix and suffix. When the name is shown they go back to their own team, and the settings of that team decide the rest.

The real team is never changed. `ServerScoreboardMixin` only listens for changes, so the copies stay right.

## The locator bar

Minecraft 1.21.6 and newer has a bar that shows where other players are. It would give away players with a hidden name, so a player only shows there in normal mode, and only if their own name is not hidden. `/hidenames locator true` turns the normal bar back on for everyone.

Minecraft has a value for how far away a player shows on the bar, and `LocatorBarHider` turns it down to zero. This change is never saved in the world.

A normal compass never points to players, so the mod does not change it.

## The command

`HideNamesCommand` adds `/hidenames`. Anyone who can use the Minecraft `/team` command can use it. The choices are kept by `HideNamesSettings` in `config/hide-names-fabric.json`. If this file is missing or broken, all names are hidden.

Names change straight away after a command.

## Known limits

- The distance limit does not change the locator bar.
- Teammates cannot see each other through an invisibility potion while their names are hidden, even if the team allows it.
- Mods that send their own team messages to players may show names again.
- Names in chat and in the player list are still shown.

## Test it by hand

You need three terminals in the project folder.

1. Open `run/server.properties` and set `online-mode=false`. This lets test players join without an account, so only use it for testing.
2. In the first terminal run `.\gradlew.bat runServer` and wait for the word Done.
3. In the second terminal run `.\gradlew.bat runClient --args="--username PlayerOne"`.
4. In the third terminal run `.\gradlew.bat runClient --args="--username PlayerTwo"`.
5. In both games choose Multiplayer, then Direct Connection, and type `localhost`.
6. Look at the other player. There should be no name above them.

To check teams, type these in the server terminal. The name should stay hidden each time.

```
team add red
team join red PlayerOne
team leave PlayerOne
```
