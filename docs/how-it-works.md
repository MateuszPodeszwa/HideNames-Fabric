# How it works

This version is for Minecraft 26.4 to 26.4.1 and needs Java 25.

Minecraft can hide a name tag if the player is in a team that hides names. The mod uses this, so players do not need to install anything.

## Players without a team

When a player joins, the server tells every game about a hidden team and puts the players in it. This team is never added to the real scoreboard, so nothing is saved in the world. The code is in `NameTagHider`.

## Players in a real team

A player can only be in one team at a time, so these players stay in their own team. The server tells every game that the team hides names. The setting saved on the server does not change. The code is in `TeamParametersMixin`.

When a player leaves a team, or the team is deleted, they go back to the hidden team. The code is in `ServerScoreboardMixin`.

## The command

`HideNamesCommand` adds `/hidenames`. Anyone who can use the Minecraft `/team` command can use it. The choices are kept by `HideNamesSettings` in `config/hide-names-fabric.json`. If this file is missing or broken, all names are hidden.

After each change, `NameTagHider` sends the teams to everyone again so the names change straight away. If all names are set to visible, real teams go back to their own setting.

## Known limits

- One player in a real team cannot be shown or hidden alone, because the setting belongs to the whole team.

- A named mob in a real team has its name hidden too.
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
