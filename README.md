# Hide Names

Hide Names is a Fabric mod that hides the name tags above players. It is made for games like hide and seek, where a name tag would give you away.

Only the server, or the player who opens a LAN world, needs the mod and [Fabric API](https://modrinth.com/mod/fabric-api). Players can join with a normal Minecraft client.

## Where does it work?

| Where you play | Does it work? | Who needs the mod? |
|---|---|---|
| Dedicated server | Yes | Only the server |
| LAN world | Yes | Only the player who opens the world |
| Single player | It loads, but there are no other players to hide | You |

On LAN, the world must have cheats turned on before the host can use the commands.

## Which file do I need?

Pick the file that ends with the right number for your Minecraft version.

| Minecraft version | File ends with | Java | Branch |
|---|---|---|---|
| 1.21 to 1.21.11 | `+1.21` | 21 | `1.21` |
| 26.1 to 26.3 | `+26.1` | 25 | `26.1` |
| 26.4 to 26.4.1 | `+26.4` | 25 | `26.4` |

## Install on a server

1. Set up a [Fabric server](https://fabricmc.net/use/server/).
2. Download Hide Names from [Modrinth](https://modrinth.com/mod/hide-names-fabric) or from the [releases page](https://github.com/MateuszPodeszwa/HideNames-Fabric/releases).
3. Put Hide Names and Fabric API in the `mods` folder of the server.
4. Start the server. All names are hidden at first.

Players who still have version 1.0.0 in their own game can remove it.

## Commands

| Command | What it does |
|---|---|
| `/hidenames mode hidden` | Hides every name. This is the mode at first |
| `/hidenames mode normal` | Shows names like in the normal game |
| `/hidenames mode sight` | Shows a name only when nothing is in the way |
| `/hidenames mode look` | Shows a name only when nothing is in the way and you look straight at the player |
| `/hidenames distance 40` | Sets how far away names can be seen, from 1 to 64 blocks |
| `/hidenames toggle Steve true` | Hides the name of one player who is online |
| `/hidenames toggle Steve false` | Stops hiding the name of one player who is online |
| `/hidenames toggle all true` | The same as hidden mode |
| `/hidenames toggle all false` | The same as normal mode |
| `/hidenames locator true` | Turns the normal locator bar back on |
| `/hidenames locator false` | Keeps players with a hidden name off the locator bar |

Anyone who can use the Minecraft `/team` command can use these. Choices are saved and stay after a restart. Changing the mode also clears the choices made for single players. The locator commands need Minecraft 1.21.6 or newer.

## Good to know

- In sight and look mode, players can hide their own name by holding shift. Everyone can still see the player.
- Glass, plants and water count as being in the way.
- Names can be seen from up to 40 blocks away unless an admin changes it. This also applies in normal mode.
- Players only show on the locator bar in normal mode, unless an admin turns the normal bar back on.
- Players in a team are treated the same as everyone else.
- Names in chat and in the player list are still shown.
- Normal compasses and maps are not changed.

## Working with other mods

The mod has not been tested together with other mods yet. This is what to expect from the way it works.

- Mods that add blocks, items, mobs or world generation should work as normal, because the mod only changes player names and the locator bar.
- Minecraft teams work, and so do data packs that use them. The mod never changes a real team.
- Server mods that also change name tags, or send their own team messages to players, may show a hidden name again.
- Mods that players install in their own game are not controlled by the server. A minimap that shows players, or a mod that draws its own name tags, can still give someone away.
- Forge and NeoForge are not supported.

If you find a mod that does not work with Hide Names, please open an [issue](https://github.com/MateuszPodeszwa/HideNames-Fabric/issues).

These are the Fabric API versions it was tested with.

| Minecraft | Fabric API used in testing |
|---|---|
| 1.21 | `0.102.0+1.21` |
| 1.21.1 | `0.116.19+1.21.1` |
| 1.21.2 | `0.106.1+1.21.2` |
| 1.21.3 | `0.114.1+1.21.3` |
| 1.21.4 | `0.119.4+1.21.4` |
| 1.21.5 | `0.128.2+1.21.5` |
| 1.21.6 | `0.128.2+1.21.6` |
| 1.21.7 | `0.129.0+1.21.7` |
| 1.21.8 | `0.136.1+1.21.8` |
| 1.21.9 | `0.134.1+1.21.9` |
| 1.21.10 | `0.138.4+1.21.10` |
| 1.21.11 | `0.141.7+1.21.11` |
| 26.1, 26.1.1 and 26.1.2 | `0.155.5+26.1.2` |
| 26.2 | `0.161.2+26.2` |
| 26.3 | `0.170.0+26.3` |
| 26.4 and 26.4.1 | `0.170.1+26.4.1` |

## For developers

1. Clone the repository and switch to the branch for your Minecraft version.
2. Install the Java version from the table above.
3. Run `./gradlew build`. You do not need to install Gradle.
4. The finished file is in `build/libs`.

To learn how the mod works, read [How it works](docs/how-it-works.md). All changes are in the [changelog](CHANGELOG.md).

## Error Troubleshooting

Those are some common errors and their solutions that I encountered while developing this mod. To add more, please create an issue on GitHub.

```
net.fabricmc.loom.util.download.DownloadException: Failed download after 3 attempts
```

- **Check if you have a stable internet connection.**
- **Delete** the **.gradle** folder in your project's root directory. 
- Navigate to **C:\%USERPROFILE%\.gradle\caches\fabric-loom** and delete its contents.
- Check for Antivirus or Firewall Interference
  Security software can sometimes block Gradle from accessing external servers. Temporarily disable your antivirus or firewall and attempt to rebuild the project.

```
dev-launch-injector in pass-through mode, missing or unreadable config file
```
- **Regenerate** the launch.cfg file by running this command `./gradlew genSources`. You can also select the `genSources` task in your IDE and run it.
- **Delete and reimport project** **configuration** (InteliJ IDEA).
  - Close IntelliJ IDEA. 
  - Navigate to your project's root directory. 
  - Delete the .idea folder and all .iml files. 
  - Reopen IntelliJ IDEA and select Open. 
  - Choose your project's **build.gradle** file to reimport the project.
- **Check Run Configurations**: Ensure that the Main class is set to `net.fabricmc.devlaunchinjector.Main` and Verify that the Module classpath is correctly set to your project's main module.
- **Clean and Refresh Gradle Project**: You can run `./gradlew clean` or use the clean task in your IDE to clean the project. After that, refresh the Gradle project to ensure all dependencies are correctly resolved. 
- **Manually Delete loom-cache**. If the issue persists, manually deleting the loom-cache directory can help:
  - Navigate to your project's .gradle directory. 
  - Delete the loom-cache folder. 
  - Rebuild your project using Gradle to regenerate the cache.

## Status

Version 1.1.0 is a beta. It works as intended, but you may still run into a problem now and then. There are no plans for Forge or for Minecraft versions older than 1.21.

## Contact and support

- [GitHub Issues](https://github.com/MateuszPodeszwa/HideNames-Fabric/issues) is the best place for bugs and ideas
- [Patreon](https://www.patreon.com/c/mateuszpodeszwa) if you want to support the mod

## Licence

Hide Names uses the [MIT licence](LICENSE).
