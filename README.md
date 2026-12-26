# Life Series Mix

Use the commands and features of any Life Series season in any other season. An add-on for Mat0u5's
[Life Series](https://modrinth.com/mod/life-series) mod. Unofficial, not affiliated with Mat0u5.

## Install

On the server (Fabric, Minecraft 26.3 or newer, Java 25), next to:

- Life Series 1.5.11 or newer
- MatLib
- Fabric API

Players don't need this add-on.

It's made for Minecraft 26.3 and Life Series 1.5.11. Newer versions are allowed but not guaranteed, because this hooks into Life
Series' internals. On an untested version the server log says so at startup, and hooks that no longer fit are skipped where
possible. Back up your world before updating.

## Use

Pick your main season as usual with `/lifeseries setSeries`. Then, as an admin and with no session running:

| Command | What it does |
|---|---|
| `/lsmix list` | Shows what is on |
| `/lsmix enable <season>` | Adds a season to the mix. `all` adds all but Limited Life and the April Fools seasons |
| `/lsmix disable <season>` | Takes it out again, or `all` |
| `/lsmix config <season> <key> [value]` | Reads or changes an added season's own setting |
| `/lsmix visuals <season>` | Which season's visuals players with Life Series see. They can show one at a time. `auto` picks |
| `/lsmix players-without-mod <allow/block>` | Lets players without Life Series in when the main season is Wild Life or Nice Life |

An added season brings everything: its commands, session events and rules. The mix is saved.

Some seasons need shared settings, such as 60 max health for Secret Life. Those are changed in the main season's config while
the season is in, and put back when it leaves.

## Players without the Life Series mod

They can join and play along, with stand-ins for what needs the mod:

- Snails look like armadillos, trivia bots like wandering traders, and angry snowmen like snow golems.
- Trivia and Nice Life votes open as normal Minecraft dialogs.
- Superpower key: sneak and press swap hands (F).
- Size Shifting and Triple Jump use the normal jump key.

Effects that only exist in the mod's client, such as another player's disguise, its sky and its timers, don't show for them.

## Good to know

- **Limited Life** counts lives in time, so it always becomes the main season. Everyone's lives are reset when that happens.
- **Secret Life** won't start a session until its Secret Keeper buttons are set up, as in the normal mod.
- **Past Life** asks an admin to pick a twist each session (`/pastlife`). With Last Life or Limited Life in the mix the Boogeyman
  comes anyway, and only the Society is left to pick.
- **Last Life** rolls lives about a minute into the session. Until then players have none, and dying can put them out.
- **Nice Life** snow and time apply to everyone.
- Blacklists and which teams may kill come from the main season.

## Build

`./gradlew build`. The tests run against the real Life Series jar, so run them first when moving to a new version.

Nothing from Life Series is included here. It is source-available and may not be redistributed.
