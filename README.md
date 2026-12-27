# Beastwright

Clockwork and glass bosses for Minecraft 1.21.1, on NeoForge and Fabric. Each one waits in its own lair somewhere in the Overworld, except for two marionettes who share an opera house. Some of them can be tamed. You can ride the dragon and the wyvern, and a few others have rooms inside that you can live in.

![The Victorian Dragon roaring in the forge cavern](.github/images/dragon.jpg)

## Bosses and lairs

| Boss | Lair | Where | Can be tamed |
|---|---|---|---|
| Victorian Dragon | Forge cavern | Underground | Yes, rideable |
| Pneumatic Wyvern | Pumpworks mooring | Mountain peaks and windswept hills | Yes, rideable |
| Lighthouse Bastion | Lighthouse rock | Beaches and stony shores | Yes, has rooms |
| Cupola Orbweaver | Glass rotunda | Underground | Yes, has rooms |
| Chandelier Medusa | Flooded ballroom | Underground | Yes, has rooms |
| Bathysphere Angler | Bathysphere station | Deep ocean floor | Yes, has rooms |
| Orrery Leviathan | Planetarium | Underground | No |
| Kintsugi Serpent | Kiln works | Underground | No |
| Belfry Colossus | Ruined belfry | Underground | No |
| Cathedral Colossus | Sunken cathedral | Underground | No |
| Colossus Marionette | Drill hall | Underground | No |
| Prima and Harlequin Marionettes | Opera house | Plains, meadows and forests | No |
| Conservatory Stag | Conservatory ruin | Forests and meadows | Yes, has rooms |
| Stained Glass Moth | Glass chapel | Dark forests and taigas | No |

Lairs are rare, so look for a map. Journeyman cartographers sell maps to the ones above ground and master cartographers sell maps to the underground ones. They also turn up in chests: dungeons, mineshafts and stronghold libraries for the underground lairs, shipwrecks, pillager outposts and village cartographers for the rest. A map to an underground lair tells you how deep it is.

Every map leads to a different lair. If you have JourneyMap, the lair shows up on it for as long as you carry the map.

With cheats on, `/locate structure beastwright:lair/` and Tab lists them all.

![The Orrery Leviathan firing its beam in the planetarium](.github/images/lair.jpg)

Every lair has a reward vault that stays sealed until you beat its boss or tame it. In the opera house you have to beat both marionettes. If everyone leaves the arena for a minute, the fight starts over.

The flooded ballroom and the bathysphere station are full of water. You get Water Breathing and Dolphin's Grace while you're in there, and you keep them after the fight so you can loot the vault.

On some nights a Stained Glass Moth also turns up near lit places. That one drops less.

## Settings

`config/beastwright.json5` is written the first time you start the game, with a note on every setting. In there you can change:

- boss health, damage and armour, for all of them or one at a time, and extra health for each extra player in the fight
- how weak a boss has to be before you can tame it, and how long a tamed one takes to repair
- how long a lair has to be empty before its boss heals up
- how far apart lairs are, how many of each a world can have, and which biomes they generate in
- where wild moths turn up and how often
- whether tamed bosses can travel while you're inside, and how far they wander
- what cartographers charge for maps, or whether they sell them at all

Restart the game or server after editing it. Tamed bosses always keep their normal strength. Drops are ordinary loot tables, so a datapack can change those.

## Taming

You need a Binding Locket, and there's one in every vault. Moths sometimes drop one too. You can't craft it.

Get a tameable boss down to a quarter of its health, then use the locket on it. The locket is now bound to that boss.

- Use an empty hand on the boss to tell it to stay or follow. It fights whatever you fight, and its attacks don't hurt other players, pets or villagers unless one of them is the target.
- Sneak and use the locket on the boss to put it away. Use the locket on the ground to let it out.
- Iron and copper ingots heal it, 25 health each.
- At 0 health it goes back into its locket and needs 10 minutes to repair. You don't lose it.
- If you lose the locket, take a new one to the lair you tamed the boss in, then sneak and use it on the vault. The old locket stops working.

### Riding

![Riding a tamed dragon](.github/images/riding.jpg)

The dragon and the wyvern take a normal saddle. Hold jump and let go to take off, then hold forward to fly where you look. Fly into the ground to land.

Left click fires one attack where you're looking, steam breath for the dragon and an air lance for the wyvern. It has a 4 second cooldown. If you get off in mid-air you get Slow Falling until you land.

Once it has a saddle on, sneak when you want to tell it to stay or follow. Sneak and use shears to take the saddle off.

### Living in one

The lighthouse, orbweaver, medusa and angler each have a door with a ladder under it. Use either one to go inside.

The stag has no door. Tell it to stay and it lies down, then use either side of it and the whole side opens up. To get it back on its feet, use an empty hand on its head, neck or legs.

![The treehouse inside the Conservatory Stag](.github/images/treehouse.jpg)

The outer walls can't be broken, but everything inside is yours to change. Beds work and monsters don't spawn there. When you leave, you come out wherever the boss is now. Only you can open the door until you sneak and use it from inside with empty hands. Do that again to lock it.

Each room has a wheel that moves the boss while you're inside. Use the middle to pick stop, wander or walk, and the left or right side to turn it. The map table next to it shows the land around the boss. Use the spyglass to climb onto its back. You can steer from up there with your movement keys, forward to walk, back to stop, left and right to turn. Sneak to come back in. It stops once everyone has stepped out.

![The wheel, the map table and the spyglass](.github/images/wheel.jpg)

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.150 or newer, or Fabric Loader 0.18.4 or newer with Fabric API
- [GeckoLib](https://modrinth.com/mod/geckolib) 4.8.4 or newer

If you have Create, Quark, Supplementaries, or Macaw's Roofs, Windows or Lights, new lairs use some of their blocks. With Create, the mooring, chapel, conservatory and opera house also get a gate that goes up and down. Pull the lever next to it.

If you have Farmer's Delight, Crate Delight or Quark, food stores in the lairs and walk-in bosses are stacked with their crates and sacks instead of barrels and hay bales. None of them are required.

If you have [Reactive Music](https://modrinth.com/mod/reactive-music), the fights get their own tracks. It only has to be on your side, not the server's.

## Building

`./gradlew build` puts the jars in `neoforge/build/libs` and `fabric/build/libs`.

## Credits

The fight music is by Scott Buckley and Kevin MacLeod, under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The tracks are listed in [`credits.txt`](common/src/main/resources/assets/beastwright/music/credits.txt).

## License

Code is MIT. Models, animations, textures, structures and the rest of the art are All Rights Reserved, except the music. See `LICENSE`.
