---
title: Presets
nav_order: 4
description: "Switch between lifesteal, casual and hardcore rules with one command"
---

# Gameplay presets

Presets set the main heart rules in one step. Available from version 1.3.0.

| Preset | Start | Floor | Max | Per kill | Per death | Losing the last heart |
| --- | --- | --- | --- | --- | --- | --- |
| `lifesteal` (default) | 10 | 1 | 40 | +1 | -1 | Banned until revived |
| `casual` | 12 | 6 | 40 | +1 | -1 | Cannot happen; no bans |
| `hardcore` | 8 | 1 | 40 | +0.5 | -2 | Banned until revived |

## Use a preset

Run these in game or from the server console. No restart is needed.

1. List the presets: `/lifesteal preset`
2. See what would change: `/lifesteal preset casual`
3. Apply it: `/lifesteal preset casual confirm`

Applying a preset writes its values to `lifesteal-core.yml`, keeps the previous file as `lifesteal-core.yml.bak`
and reloads the plugin. The command needs `lifesteal.preset`, which `lifesteal.admin` includes.

## Before you switch on a running server

- Heart totals are not reset. Totals below the new floor are raised to it, and totals above the new maximum are
  lowered to it.
- Players who are already banned stay banned. Revive them with `/lifesteal revive <player>`.
- Per-world overrides in `lifesteal-worlds.yml` still take priority.
- The backup holds only the last change. Running `/lifesteal preset lifesteal` also restores the default rules.

## Make your own

Edit `presets.yml`, or add an entry. Settings use the same keys as `lifesteal-core.yml`:

```yaml
presets:
  weekend:
    description: "Double rewards."
    settings:
      hearts-per-kill: 2.0
```
