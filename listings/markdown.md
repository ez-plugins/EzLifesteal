**Current release (1.6.1):** Paper, Purpur or Folia on Minecraft **1.21–1.21.11** (Java 21) or **26.1–26.4.1** (Java 25). Older Minecraft versions listed on this project belong to old releases.

**EzLifesteal is a free, open-source Minecraft Lifesteal plugin** for Paper, Purpur and Folia servers. Kill a player and you take their heart; die and you lose one; run out and you are eliminated until a teammate revives you. Players need no client mods.

## What you get in one Lifesteal SMP plugin

- **Heart stealing** with your own start, minimum and maximum hearts, per world
- **Elimination and revives** with revive beacons and a craftable revive voucher
- **Heart items and shop**: withdraw, trade, craft and buy hearts
- **Events**: Blood Moon, heart bounties and newcomer protection
- **Anti-abuse**: smurf and kill-farm detection, combat logout protection
- **Ready-made presets**: lifesteal, casual and hardcore
- **In-game setup menu**: `/lifesteal setup` changes hearts, bans, PvP rules and presets
- **PvP rules**: switch off end crystal damage, anchor and bed damage, or totems
- **No escaping by logging out**: the combat logger's heart goes to their opponent (combat logout protection)
- **Storage and translations**: YAML, SQLite or MySQL, eight languages, PlaceholderAPI

![Live heart display](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/heart-overlay.jpg)

## Pick your play style in one command

| Preset | Start | Lowest | Per kill / death | Losing your last heart |
|---|---|---|---|---|
| **lifesteal** (default) | 10 | 1 | +1 / -1 | Banned until revived |
| **casual** | 12 | 6 | +1 / -1 | No bans |
| **hardcore** | 8 | 1 | +0.5 / -2 | Banned until revived |

1. `/lifesteal preset` lists the presets.
2. `/lifesteal preset casual` shows what would change.
3. `/lifesteal preset casual confirm` applies it, with a backup and no restart.

Edit presets.yml to tune them or add your own. [Preset guide](https://github.com/ez-plugins/EzLifesteal/blob/main/docs/presets.md)

## Configure your gameplay

Set starting, minimum and maximum hearts, heart gain on kills and loss on death. Use lifesteal-worlds.yml for per-world overrides, configure mob heart drops and choose whether losing the last heart bans the player (on by default).

Combat logout protection uses a configurable tag window. Kill streak milestones can grant items, run commands, broadcast rewards or pay through Vault.

![Kill streak broadcast](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/kill-streak.jpg)

## Heart items and shop

![Heart shop with price tooltip](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/heart-shop.jpg)

Define custom heart tiers in hearts.yml and configure shop icons, quantities, prices and lore in shop.yml. Players can trade or consume vouchers, withdraw heart items and, if you enable it, transfer hearts. Shop purchases require Vault and an economy provider.

![Heart voucher tooltip](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/heart-voucher.jpg)

## Blood Moon events

Start them on a timer, at fixed times or by command. The sky turns to night, PvP hearts are doubled, mobs hit harder, every kill is announced and the top hunters win prizes. Titles, sounds, particles, boss bar, multipliers and rewards are all set in blood-moon.yml, with optional EzCountdown timers.

## Bounties and newcomer protection

Players put their own hearts on a target with `/lifesteal bounty <player> <hearts>`, and the killer collects them. Newcomer protection keeps new players out of PvP and safe from heart loss until they have played long enough. All three features are off until you enable them. [Feature guide](https://github.com/ez-plugins/EzLifesteal/blob/main/docs/features/growth-features.md)

## Revive beacons

![Revive voucher workflow](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/revive-beacon.jpg)

![Beacon warm-up and interaction menu](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/beacon-controls.jpg)

Whitelist existing beacons or spawn them at specified or random locations. Configure warm-up, expiry, announcements and visual effects in revive-beacon.yml. Players can select a banned target with /revive <player> and use a revive voucher at a beacon. WorldGuard can protect spawned regions and EzCountdown can display the timer.

Let players craft the Revive Voucher with an optional, deliberately expensive recipe. It is off by default: set recipes.revive.enabled in hearts.yml. While revive beacons are enabled, a right-click no longer spends the voucher on a heart.

![Revive Voucher crafting recipe](https://cdn.modrinth.com/data/wPNdCkBA/images/620943c174751e31c2833e88062ab1627c4c79a7.jpeg)

## Staff investigations

![Smurf alert review](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/smurf-review.jpg)

![Smurf management controls](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/staff-controls.jpg)

Use /lifesteal smurf to review alerts and kill logs and manage trusted-player exemptions. Tune detection thresholds and staff access to fit your server. Configure admin bypass behavior in admin.yml.

## Displays and rankings

![In-world leaderboard](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/leaderboard.jpg)

![Heart boss bar](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2/listings/images/heart-bossbar.jpg)

Choose an action bar or boss bar in features.yml. Place a refreshing leaderboard with /lifesteal hologram place, view rankings with /lifesteal top, or add heart values to scoreboards using PlaceholderAPI.

## Optional integrations

| Integration | Purpose |
|---|---|
| [Vault](https://modrinth.com/plugin/vault) | Economy rewards and shop purchases with an economy provider |
| [EzEconomy](https://modrinth.com/plugin/ezeconomy) | Vault economy provider |
| [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi) | Heart and ranking placeholders |
| [EzSeasons](https://modrinth.com/plugin/ezseasons) | Seasonal heart resets |
| [EzCountdown](https://modrinth.com/plugin/ezcountdown) | Beacon warm-up displays |
| [WorldGuard](https://modrinth.com/plugin/worldguard) | Spawned beacon protection |
| [Teams API](https://modrinth.com/plugin/teams-api) | Team kill bypass and team bank features |
| [PvPIndex Factions](https://modrinth.com/plugin/pvpindex-factions) | Faction membership through Teams API |

EzLifesteal starts without these integrations. Enable team kill bypass in lifesteal-core.yml to skip heart changes between teammates.

## Getting started

1. Place the JAR in plugins/ and restart the server.
2. Review lifesteal-core.yml, storage.yml, features.yml and the generated templates. YAML, SQLite and MySQL storage are supported.
3. Assign lifesteal.player, lifesteal.mod and lifesteal.admin to the appropriate groups.
4. Use /lifesteal reload after configuration changes. Test your settings on a staging server.

Eight editable language translations are included. PlaceholderAPI supports %ezlifesteal_hearts%, %ezlifesteal_default_hearts% and ranked placeholders such as %ezlifesteal_top_1_name%.

## Lifesteal plugin FAQ

### What is a Lifesteal SMP?

A survival multiplayer server where PvP kills move hearts from the victim to the killer. Players who lose their last heart are eliminated until revived.

### Is EzLifesteal free?

Yes. It is free and open source under the MIT license.

### Which server software and Minecraft versions are supported?

Paper, Purpur and Folia on Minecraft 1.21–1.21.11 (Java 21) or 26.1–26.4.1 (Java 25).

### Can eliminated players come back?

Yes. A teammate uses a revive voucher at a beacon.

### Can I run Lifesteal without bans?

Yes. Apply the casual preset with `/lifesteal preset casual confirm`, or turn bans off in lifesteal-core.yml.

[Commands](https://github.com/ez-plugins/EzLifesteal/blob/main/docs/commands.md) · [Permissions](https://github.com/ez-plugins/EzLifesteal/blob/main/docs/permissions.md) · [Configuration](https://github.com/ez-plugins/EzLifesteal/blob/main/docs/configuration.md) · [Discord](https://discord.gg/yWP95XfmBS)

[![Get EzLifesteal release pings on Discord](https://raw.githubusercontent.com/ez-plugins/EzLifesteal/main/listings/images/discord-pings-button.png)](https://discord.gg/yWP95XfmBS)

Only want EzLifesteal release news? Join the Discord and pick the EzLifesteal role under Channels & Roles. Releases ping that role instead of everyone.
