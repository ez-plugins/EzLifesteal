---
title: Lifesteal Core
nav_order: 5
parent: Configuration
description: "Reference for lifesteal-core.yml — heart bounds, gain/loss math, team settings, ban policy, combat-logout protection, and consumption effects"
---

# Lifesteal Core Configuration (`lifesteal-core.yml`)
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

`lifesteal-core.yml` controls the fundamental heart system: starting values, gain/loss amounts, team-related behavior, the zero-heart ban or kick policy, health scaling, combat-logout protection, and item-consumption visual effects.

Settings for heart drops, world scoping, mob rewards, kill streaks, and revive beacon are in their own dedicated files:

- Heart drops → [`lifesteal-drops.yml`](./drops.md)
- World overrides → [`lifesteal-worlds.yml`](./worlds.md)
- Mob rewards → [`lifesteal-mobs.yml`](./mobs.md)
- Kill streaks → [`lifesteal-killstreaks.yml`](./killstreaks.md)
- Revive beacon → [`revive-beacon.yml`](./revive-beacon.md)

---

## Global Switch

### `global-enabled`

- Type: boolean
- Default: `true`
- Master switch. When `false`, all lifesteal gain/loss processing stops.

---

## Core Bounds

### `default-hearts`

- Type: number
- Default: `10.0`
- Heart count assigned to new players and used when resetting a profile.

### `min-hearts`

- Type: number
- Default: `1.0`
- Lower clamp. A player's stored hearts will never fall below this value through normal gameplay. Set to `0` to allow elimination.

### `max-hearts`

- Type: number
- Default: `40.0`
- Upper clamp. Hearts gained beyond this value are discarded.

---

## Health Scaling

### `apply-health-scale`

- Type: boolean
- Default: `false`
- When `true`, the plugin applies a fixed health scale to all players. Use this to normalise the displayed heart row to a fixed UI size regardless of actual max health.

### `health-scale`

- Type: number
- Default: `20.0`
- The health value used for Bukkit's `setHealthScale`. Only used when `apply-health-scale` is `true`.

---

## Gain / Loss Math

### `hearts-per-kill`

- Type: number
- Default: `1.0`
- Hearts added to the killer after a PvP kill. Supports decimals.

### `hearts-lost-on-death`

- Type: number
- Default: `1.0`
- Hearts removed from the victim on a PvP death. Supports decimals.

### `team-kill-bypass-with-teams-api`

- Type: boolean
- Default: `false`
- When `true`, PvP heart transfer is skipped when killer and victim are in the same TeamsAPI team.
- Requires TeamsAPI to be installed and active.

---

## Team Heart Bank

Shared bank storage tied to a TeamsAPI team UUID. Any member of the same team can use the bank.

### `team-bank.enabled`

- Type: boolean
- Default: `false`
- Enables `/lifesteal teambank` commands (`balance`, `deposit`, `withdraw`).
- If disabled, team bank commands return a disabled message.

### `team-bank.max-hearts`

- Type: number
- Default: `200.0`
- Maximum total hearts allowed in one team bank.
- Deposits that would exceed this value are rejected.

```yaml
team-bank:
  enabled: true
  max-hearts: 200.0
```

---

## Zero-heart Policy

### `ban-when-zero-hearts`

- Type: boolean
- Default: `true` in the generated file (`false` if the key is removed)
- When `true`, a player who loses their last heart is banned until revived, even if `min-hearts` is above zero.
  When `false`, the player stays at `min-hearts` and keeps playing.
- Existing installations keep the value already in `lifesteal-core.yml`.
- **Casual preset:** `/lifesteal preset casual confirm`. See [Presets](../presets.md).

### `zero-heart-ban-message`

- Type: string
- Default: `"You have run out of hearts."`
- Message shown in the ban screen. Supports colour codes.

### `zero-heart-kick-message`

- Type: string
- Default: `"You have run out of hearts."`
- Message sent when kicking a player as the zero-heart ban is applied.

### `zero-heart-commands`

- Type: list of strings
- Default: `[]` (disabled)
- Console commands executed when a player reaches zero hearts and `ban-when-zero-hearts` is `false`.
  They do not run when the player is banned. Supports placeholders:
  - `%player%` / `%player_uuid%` — the eliminated player
  - `%killer%` / `%killer_uuid%` — the killer (empty for non-PvP deaths)
  - `%hearts%` / `%remaining_hearts%`

```yaml
zero-heart-commands:
  - "broadcast &c%player% has been eliminated!"
  - "title %player% title {\"text\":\"Eliminated\",\"color\":\"red\"}"
```

---

## Combat-logout Protection

Prevents players from logging out mid-fight to avoid heart loss.

### `combat-logout-protection.enabled`

- Type: boolean
- Default: `false`

### `combat-logout-protection.tag-duration-seconds`

- Type: number
- Default: `15.0`
- Seconds a player remains "combat-tagged" after their last PvP hit. Logging out during this window applies the full heart loss.

```yaml
combat-logout-protection:
  enabled: true
  tag-duration-seconds: 15.0
```

---

## Timed eliminations

### `elimination.duration`

- Type: duration (`30m`, `24h`, `7d`, `1d12h`)
- Default: `0` (banned until revived)
- How long the zero-heart ban lasts when `ban-when-zero-hearts` is on. Use `%duration%` in the ban and kick messages.

### `elimination.hearts-after-expiry`

- Type: number
- Default: `0` (the starting hearts)

---

## PvP rules

Set a value to `false` to switch the mechanic off in lifesteal worlds. All default to `true`.

| Key | When `false` |
| --- | --- |
| `pvp-rules.crystal-damage` | End crystal explosions do not damage players |
| `pvp-rules.anchor-and-bed-damage` | Exploding respawn anchors and beds do not damage players |
| `pvp-rules.totems` | Totems of undying do not save players |

`combat-logout-protection.reward-attacker` (default `true`) gives the heart of a combat logger to the player they
were fighting.

---

## Kill credit

### `kill-credit.window-seconds`

- Type: number
- Default: `15.0`
- A death within this many seconds of being hit by another player counts as that player's kill, even when the final blow was a fall, lava, fire or a bed or respawn anchor explosion. The attacker must still be online. `0` turns this off, leaving the server's own kill attribution.

```yaml
kill-credit:
  window-seconds: 15.0
```

---

## Heart Consumption Effects

Visual effects played when a player uses (right-clicks) a heart voucher item.

### `heart-consumption-effects.enabled`

- Type: boolean
- Default: `true`

### `heart-consumption-effects.stacking-particles`

- Type: boolean
- Default: `true`
- When `true`, particles are layered in sequence over `stacking-duration-ticks`.

### `heart-consumption-effects.stacking-duration-ticks`

- Type: integer
- Default: `40`
- Total duration of the stacked particle sequence.

### `heart-consumption-effects.particles`

- Type: list of particle definitions
- Each entry supports:
  - `type` — Bukkit particle name (e.g. `DUST`, `HEART`, `END_ROD`)
  - `count` — number of particles per burst
  - `speed` — particle speed/spread modifier
  - `color` — hex colour string; only used by `DUST` type (e.g. `"#8B0000"`)

```yaml
heart-consumption-effects:
  enabled: true
  stacking-particles: true
  stacking-duration-ticks: 40
  particles:
    - type: DUST
      count: 50
      speed: 0.1
      color: "#8B0000"
    - type: HEART
      count: 20
      speed: 0.05
```
