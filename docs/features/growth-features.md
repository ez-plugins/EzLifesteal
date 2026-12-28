---
title: Protection, Bounties and Blood Moon
nav_order: 10
parent: Features
description: "Newcomer protection, heart bounties and Blood Moon events"
---

# Newcomer protection, bounties and Blood Moons

Three features that give new players time to settle in and give everyone a reason to fight. Each has its own file
in `plugins/EzLifesteal/`, created on first start and switched off. Edit it, then run `/lifesteal reload`. Every
message and title is in `languages/<locale>.yml`.

## Newcomer protection (`newcomer-protection.yml`)

Protected players take no part in PvP and keep their hearts on death until they reach a total playtime (the
vanilla "time played" statistic, so existing players below the threshold are covered too).

| Key | Default | Meaning |
| ----- | --------- | --------- |
| `enabled` | `false` | Turns the feature on. |
| `duration-minutes` | `60` | Protected playtime. |
| `block-attacking` / `block-being-attacked` | `true` | Which direction of PvP is blocked. |
| `prevent-heart-loss` | `true` | Keep hearts on death. |
| `allow-opt-out` | `true` | Allow `/lifesteal protection off`. |
| `messages.on-join` / `messages.on-expiry` | `true` | Reminders. |
| `messages.blocked-cooldown-seconds` | `3` | Spacing of "attack blocked" messages. |

## Bounties (`bounty.yml`)

| Command | Effect |
| --------- | -------- |
| `/lifesteal bounty` | Lists the largest bounties. |
| `/lifesteal bounty <player>` | Shows the bounty on an online player. |
| `/lifesteal bounty <player> <hearts>` | Moves your hearts onto that player's bounty. |

| Key | Default | Meaning |
| ----- | --------- | --------- |
| `enabled` | `false` | Allows new bounties. |
| `min-hearts` / `max-hearts` | `1` / `20` | Per placement minimum and per target maximum. |
| `keep-hearts` | `1` | Hearts the placer must keep. |
| `cooldown-seconds` | `0` | Wait between placements. |
| `list-size` | `10` | Entries in the list. |
| `protect-newcomers` | `true` | No bounties on protected players. |
| `announce.placed` / `announce.claimed` | `true` | Broadcast to everyone. |
| `effects.*` | | Lightning and sounds. |

- Placing is final. The bounty is paid when the target loses hearts to another player; teammate kills skipped by
  the team bypass do not count.
- Hearts above the killer's `max-hearts` stay on the bounty.
- Disabling the feature stops new placements; open bounties can still be claimed.
- `/lifesteal resetall` and season resets clear all bounties.
- Bounties are stored in `bounties.yml`, also with MySQL, so each server in a network keeps its own list.

## Blood Moon (`blood-moon.yml`)

When the moon rises the sky turns to night, players get a title, a wither roar, a heartbeat, drifting crimson
spores and a countdown bar, hostile mobs hit harder, and PvP hearts are multiplied. Each kill brings lightning and
a broadcast. When it sets, the top hunters are listed and rewarded.

| Command | Effect | Permission |
| --------- | -------- | ------------ |
| `/lifesteal bloodmoon` (or `bm`) | Time left or next event. | `lifesteal.command.base` |
| `/lifesteal bloodmoon top` | Kills in the current or last event. | `lifesteal.command.base` |
| `/lifesteal bloodmoon start [minutes]` | Start now. | `lifesteal.bloodmoon.manage` |
| `/lifesteal bloodmoon stop` | End now, paying prizes. | `lifesteal.bloodmoon.manage` |

| Section | Controls |
| --------- | ---------- |
| `schedule` | Automatic start: interval or fixed `times` with `days` and `timezone`, warnings, `min-players`. |
| `hearts` | Gain and loss multipliers, and whether combat logouts are affected. |
| `worlds` | Which worlds take part (empty = all). |
| `presentation` | Chat, titles, boss bar colour and style, lightning, kill broadcasts, sounds. |
| `atmosphere` | Forced night, storm, particles, ambient sound, potion effects, mob damage. |
| `rewards` | Leaderboard size, minimum kills, prizes (hearts and console commands) per position. |
| `commands` | Console commands on start and end. |
| `ezcountdown` | Optional EzCountdown timers, see below. |

### EzCountdown

Set `ezcountdown.enabled: true` with [EzCountdown](https://modrinth.com/plugin/ezcountdown) installed. A "rises
in" timer appears before automatic events (`next-lead-minutes`) and a second timer counts down the running one,
replacing the built-in boss bar unless `replace-boss-bar` is `false`. Each timer has its own display types, text,
bar colour and style, and visibility permission.

- Without EzCountdown, or if a timer cannot start, the built-in boss bar is used.
- EzCountdown timers are server-wide: the `worlds` list does not limit who sees them.
- The timers are named `ezls-bloodmoon-next` and `ezls-bloodmoon-active`; the plugin creates and removes them.

- Prizes are new hearts, capped at `max-hearts`. By default repeat kills of one player count once.
- With heart item drops, the number of items is multiplied by the gain multiplier and rounded.
- The previous world time and weather return when the event ends or the plugin is disabled. A server crash during
  an event leaves the world at night until time passes.
- The interval schedule restarts when the server does; fixed times do not drift.
