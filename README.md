# RokueQuest

A real-time dungeon game in Java and JavaFX. Design four halls, then race the clock to find the rune hidden in each one while monsters keep spawning around you.

Built by a team of seven for COMP 302 (Software Engineering) at Koç University, Fall 2024.

<p align="center">
  <img src="docs/screenshot.jpg" width="75%" alt="A dungeon hall with the hero, a wizard, crates and a chest. The timer, lives and inventory are on the right">
</p>

## How a game goes

1. **Build.** Fill the halls of Earth, Air, Water and Fire with pillars, crates, chests and other objects, or let the game place them at random. The halls need at least 6, 9, 13 and 17 objects.
2. **Search.** The rune is hidden under one of the objects. Walk next to an object and click it to look.
3. **Escape.** Find the rune and the door to the next hall opens. Clear all four to win.

Each hall gives you 5 seconds per object. You start with 3 lives, and the game ends when you run out of time or lives.

## Monsters

A new monster appears every 8 seconds.

| Monster | What it does |
|---|---|
| Archer | Hits you from up to 2 tiles away |
| Fighter | Hits you when it is right next to you |
| Wizard | Changes its behavior with the time left |

The wizard has three moods:

- **More than 70% of the time left:** it keeps moving the rune to another object.
- **Between 30% and 70%:** it can't decide, and soon disappears.
- **Less than 30%:** it teleports you to a random tile, then disappears.

## Enchantments

One appears every 12 seconds and stays for 6. Click it to collect it.

| Enchantment | Effect | Use |
|---|---|---|
| Extra Time | Adds 5 seconds | Right away |
| Extra Life | Adds a life, up to 4 | Right away |
| Reveal | Marks a 4x4 area around the rune for 10 seconds | `R` |
| Cloak of Protection | Archers can't hurt you for 20 seconds | `P` |
| Luring Gem | Pulls the nearest fighter one tile in the direction you choose | `B`, then a direction |

The last three go into your inventory, which has 6 slots.

## Controls

| Input | Action |
|---|---|
| Arrow keys or `WASD` | Move |
| Mouse click | Search an object or collect an enchantment |
| `Esc` | Pause |

You can also save a game and load it later, and set the volume of the music and the main effects separately.

## Running it

You need **JDK 21 or newer** and the [JavaFX SDK](https://openjfx.io) for your system. There is no Maven or Gradle build.

**In an IDE:** mark `src` as the sources folder, add the JavaFX SDK as a library, and run `main.Main` with these VM options:

```
--module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.media
```

**From a terminal** (macOS, Linux or Git Bash), in the root of the repository:

```bash
FX=/path/to/javafx-sdk/lib
javac --module-path "$FX" --add-modules javafx.controls,javafx.media -d out $(find src/main -name "*.java")
java --module-path "$FX" --add-modules javafx.controls,javafx.media -cp out:src main.Main
```

On Windows, use `"out;src"` instead of `out:src`. Run the game from the root of the repository, because it loads sounds and save files from `src/`.

The JUnit 4 tests are in `src/test`.

## Code layout

```
src/
├── main/
│   ├── Main.java       # Entry point
│   ├── controller/     # Build mode, play mode (game loop, save and load), monsters
│   ├── model/          # Hero, monsters, wizard behaviors, enchantments, inventory
│   ├── utils/          # Tile grid, sound effects, dialogs
│   ├── view/           # JavaFX screens
│   └── sounds/
├── rokue-like_assets/  # Sprites
├── saveFiles/          # Saved games, as plain text
└── test/               # JUnit tests
Requirements/           # Vision, use cases, operation contracts, glossary
uml-diagrams/           # Class, interaction and architecture diagrams
```

The wizard's moods use the Strategy pattern: [`WizardMonster`](src/main/model/WizardMonster.java) picks a [`WizardBehavior`](src/main/model/WizardBehavior.java) from the time left. Sound goes through one shared [`SoundEffects`](src/main/utils/SoundEffects.java) instance (Singleton).

## Team

[@cagribilginer](https://github.com/cagribilginer), [@raliyev22](https://github.com/raliyev22), [@TuranBerkeYakarer](https://github.com/TuranBerkeYakarer), [@hnadirov22](https://github.com/hnadirov22), [@EmirhanS](https://github.com/EmirhanS), [@Ialiyev22](https://github.com/Ialiyev22) and [@Osmangulen](https://github.com/Osmangulen).

This is my fork of the [team repository](https://github.com/raliyev22/RokueQuest-A-Roguelike-Adventure-with-Java). I worked mostly on play mode, saving and loading, the sound system and its settings screen.

## Credits

The art comes from three CC0 asset packs: [16x16 Dungeon Tileset](https://0x72.itch.io/16x16-dungeon-tileset) by 0x72, [16-Bit RPG Icons](https://randallcurtis.itch.io/16-bit-rpg-icons) by RandallCurtis and [UI Inventory Assets Mini Pack](https://srtoasty.itch.io/ui-inventory-assets-mini-pack) by Sr.Toasty.
