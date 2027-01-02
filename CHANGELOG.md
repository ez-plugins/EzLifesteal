# Changelog

All notable changes to EzLifesteal are documented here.

Format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).
Versions follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
Release tags use the `v` prefix (e.g. `v1.1.0`).

---

## [Unreleased]

---

## [1.6.1] - 2027-01-02

### Security

- The heart shop only sells what `shop.yml` lists, by slot. Update as soon as possible: 1.6.0 and earlier are affected.

### Fixed

- Team bank transfers no longer give back hearts the player lost while the transfer was being saved.
- A team bank withdrawal that does not fit under the player's heart limit is refused instead of destroying the rest
  (new message key `team-bank-player-full`).
- YAML and MySQL storage no longer cap stored hearts at 40, so `max-hearts` above 40 survives a relog. Hearts already
  cut to 40 cannot be recovered.
- Revive beacons ignore items other than the revive voucher, so `consume-on-fail` can no longer consume them. This also
  means other items open a non-whitelisted or not-yet-available beacon as usual.
- MySQL storage starts on MySQL servers (the ban index used MariaDB-only syntax).

---

## [1.6.0] - 2026-12-29

### Changed

- **Heart transfers are now off by default.** Set `transfer.enabled: true` in `lifesteal-core.yml` to keep them; upgraded
  servers have to add the section.
- Transfers need both players online, out of combat and without newcomer protection, and are limited by
  `cooldown-seconds`, `max-amount` and `min-playtime-minutes`. A transfer that would overfill the recipient is refused
  instead of destroying hearts. Both health bars update and the recipient is told.
- `revive` only works on eliminated players and never lowers their hearts. `set`, `add`, `remove`, `reset` and
  `revive` refuse names that have never joined.
- `giveheart` is limited to 2304 per command and drops what does not fit; `bloodmoon start` is limited to 1440 minutes.
- Heart vouchers can no longer be used in vanilla crafting, anvils or villager trades.
- Right-clicking a chest, door or workstation with a voucher opens it; sneak to use the voucher instead.
- Kicks during combat no longer count as combat logouts.
- New installs only: scheduled beacon spawning is off, and shop prices are lower with no purchase broadcasts.
- Help hides disabled features, and `/lifesteal shop` says up front when there is no economy.

### Added

- `/lifesteal withdraw [amount]`.
- Message keys for usage lines, shop errors and other previously hard-coded text in all languages.
- Timed eliminations: `elimination.duration` in `lifesteal-core.yml` (for example `24h`) ends a zero-heart ban on its
  own and gives the player their starting hearts back.
- `/lifesteal setup`: a menu for hearts, bans, elimination length, PvP rules and presets (`lifesteal.setup`).
- `pvp-rules` in `lifesteal-core.yml` to switch off end crystal damage, anchor and bed damage, or totems.
- SQLite storage (`type: SQLITE` in `storage.yml`); existing YAML data is copied into a new database.
- Combat loggers now hand the heart to the player they were fighting
  (`combat-logout-protection.reward-attacker`, on by default).
- `/lifesteal import lifestealz [confirm]` copies hearts and eliminations from LifeStealZ (SQLite or MySQL).
- `kill-credit.window-seconds` in `lifesteal-core.yml` (default 15): a death shortly after a player's hit counts as
  that player's kill, including bed and respawn anchor explosions, lava, fire and falls.

### Fixed

- `/lifesteal transfer` and `/lifesteal teambank deposit` can no longer create hearts from a player at `min-hearts`; the
  amount must leave the sender at or above the minimum.
- `/lifesteal transfer <player> NaN` (or `Infinity`) is rejected instead of corrupting both profiles.
- Server bans from staff or other plugins are no longer imported as eliminations, and reviving a player no longer
  lifts them. Records imported this way by earlier versions are dropped on startup; the server ban stays.
- Killing a player who loses no heart (exempt admin, or already at `min-hearts` with bans off) no longer gives the
  killer a heart or heart item.
- `set`, `add` and `remove` reject `NaN` and `Infinity`, and `add` updates an online player's health bar.
- Command results are handled on the server thread instead of storage threads.
- A profile that is not loaded is read from storage instead of being replaced by a default one, and rejoining quickly no
  longer unloads the profile in use.
- Ban records are saved off the main thread; the YAML leaderboard only re-reads changed files.
- Leaderboard hologram lines are no longer saved with the world, which left duplicates behind, and unknown players show
  as `Unknown` instead of a UUID.
- `/lifesteal hearts` shows your own hearts without an admin permission.
- Heart consumption particles spawn at the feet instead of in front of the camera.
- End crystal hits now start combat tags and are blocked by newcomer protection.

---

## [1.5.0] - 2026-12-28

### Added

- Newcomer protection: new players cannot take part in PvP or lose hearts until they reach a playtime threshold.
  `/lifesteal protection [off]`. Configured in `newcomer-protection.yml`.
- Heart bounties: `/lifesteal bounty <player> <hearts>` puts your hearts on a player for their killer to collect, with cooldowns, announcements and effects set in `bounty.yml`.
- Blood Moon events: interval, fixed-time or admin-started events with night sky, titles, sounds, particles,
  boss bar, tougher mobs, multiplied PvP hearts, first-blood and kill announcements, and a hunters' leaderboard
  with prizes. `/lifesteal bloodmoon [top|start [minutes]|stop]`, configured in `blood-moon.yml`, with optional EzCountdown timers.
- Permissions `lifesteal.bounty` (default: everyone) and `lifesteal.bloodmoon.manage` (admins).

### Fixed

- `/lifesteal teambank` and `/lifesteal teambank-admin` were reported as unknown subcommands on a running server.
- Messages added by an update were blank when the language file on disk did not have them yet; they now show in
  English.
- A preset that changes one nested setting, such as `team-bank.enabled`, no longer removes the other settings in
  that section ([#82](https://github.com/ez-plugins/EzLifesteal/pull/82), thanks [nickdoa](https://github.com/nickdoa)).

> **Upgrading:** all three features are off by default. Their files are created on the first start.

---

## [1.4.0] - 2026-12-27

### Added

- Opt-in crafting recipe for the Revive Voucher in `hearts.yml` (`recipes.revive.enabled`, off by default).
- Each entry under `recipes` accepts `enabled` (default `true`).

### Changed

- While revive beacons are enabled, the revive voucher can no longer be right-clicked for hearts.

> **Upgrading:** existing `hearts.yml` files are not changed. Copy the `recipes.revive` block from the plugin jar.
> Existing language files show the new `revive-voucher-reserved` message in English until you add the key.

---

## [1.3.0] - 2026-12-26

### Added

- `/lifesteal preset` lists, previews and applies the `lifesteal`, `casual` and `hardcore` presets from the new
  `presets.yml`. Applying keeps a `lifesteal-core.yml.bak` backup and needs `lifesteal.preset`.

> **Upgrading:** existing `lifesteal-core.yml` files are not changed. To turn elimination on, set
> `ban-when-zero-hearts: true`.

### Changed

- New installations eliminate players by default: `ban-when-zero-hearts` now ships as `true`. Existing
  `lifesteal-core.yml` files keep their value. Use `/lifesteal preset casual` for a server without elimination.

### Fixed

- Combat logging on the last heart now triggers elimination when `min-hearts` is above zero.
- Declare permissions in `paper-plugin.yml`, so regular players on Paper get the player commands by default.

## [1.2.3] - 2026-12-21

### Fixed

- Register standalone heart shop, revive and beacon commands on Paper.
- Preserve loaded heart profiles and display managers across configuration reloads.
- Allow command-selected offline banned players to be revived at a beacon.
- Resolve current and legacy TeamsAPI entry points for team bypass and bank integrations.
- Respect custom EzCountdown prefixes when finishing beacon warm-ups.
- Prevent duplicate season resets and correct staff menu and withdrawal command handling.

### Changed

- Add illustrated listings for heart displays, shop offers, beacon controls and staff tools.
- Update Maven Compiler to 3.16.0, Surefire to 3.7.0, Awaitility to 4.4.0 and SLF4J Simple to 2.0.20.
- Update CI actions for Java setup and Markdown linting.
- Pin the Paper smoke test to 26.4.1 and retain the Java 21 / Paper 1.21.11 build baseline for compatibility.


---

## [1.2.2] - 2026-12-15

### Fixed

- Plugin failed to enable on Folia forks such as Canvas (`UnsupportedOperationException` from `CraftScheduler.runTaskTimer`). Folia detection now also checks for the `RegionizedServer` class instead of relying only on the server name.

### Changed

- Bumped plugin/module version to `1.2.2`.

## [1.2.1] - 2026-12-14

### Changed

- Bumped plugin/module version to `1.2.1`.
- CI, unit-test, feature-test and smoke-test lanes now target Minecraft 26.4: Paper API `26.4.build.67-alpha` with MockBukkit built from the `upgrade/v26.4` branch (Java 25 lanes). The default build remains on the Paper 1.21.11 API at Java 21 so a single jar keeps loading on 1.21 and 26.x servers.
- Updated dependencies: WorldGuard `7.0.22`, WorldEdit `7.4.6`, Mockito `5.25.0` (`mockito-inline` replaced by `mockito-core`) and JaCoCo `0.8.16`.

## [1.2.0] - 2026-07-14

### Added

- Added adapter resolution support for the MC 26.2 line and Spigot runtime IDs (`spigot.26.2.x`) so runtime adapter selection remains deterministic on newer server versions.
- Added/updated compatibility tests around adapter ID resolution and scheduler fallback behavior for mixed Paper/Folia/Spigot execution environments.

### Changed

- Bumped plugin/module version to `1.2.0`.
- Updated CI/test workflows to use the valid MockBukkit branch `upgrade/v26.2` for local MockBukkit publishing in Java 25 / Paper 26.2 lanes.
- Kept local default MockBukkit coordinates aligned with currently publishable local artifacts to avoid local package resolution failures while preserving CI lane overrides.

### Fixed

- Fixed runtime version-line normalization for Bukkit strings like `1.26.x` so they map to the 26.2 adapter family instead of producing `1.26.x` adapter IDs.
- Fixed scheduler compatibility tests that were relying on typed Folia scheduler stubs and could fail with Mockito return-type mismatches.

## [1.1.2] - 2026-05-31

### Added

- **Hologram orphan cleanup command**: `/lifesteal hologram cleanup [radius]` (player-only, requires `lifesteal.scoreboard.remove` or `lifesteal.hologram` or `lifesteal.admin`). Scans nearby entities within the given radius (default 10, clamped to 1–64) and removes armor stands that look like EzLifesteal hologram lines but are no longer tracked by the manager. Useful after unexpected server crashes that leave ghost stands in the world.
- **PersistentDataContainer tagging** — every armor stand spawned by `TopHologramManager` is now tagged with a `NamespacedKey("hologram_line")` PDC entry. This makes orphan detection reliable across server restarts. Pre-existing untagged stands are identified via a heuristic (marker, invisible, no gravity, small, custom-name-visible, no base-plate, no arms).
- Language keys `hologram-cleanup-removed` and `hologram-cleanup-none` added to all 8 locale files (en, de, es, fr, nl, pt, ru, zh).
- **EzCountdown 2.0.1: richer countdown configuration** — bumped the EzCountdown dependency to 2.0.1 and exposed six new `CountdownBuilder` fields through `revive-beacon.yml` under `spawn.countdown`:
  - `start-message`: server-wide broadcast sent when the countdown starts (leave blank to disable).
  - `end-message`: server-wide broadcast sent when the countdown ends (leave blank to disable).
  - `end-commands`: list of console commands dispatched when the countdown ends; supports `{name}` placeholder for the countdown ID.
  - `update-interval-seconds`: how often EzCountdown refreshes the display in seconds (default `1`; increase to reduce load on high-player-count servers).
  - `visibility-permission`: permission node required to see the countdown overlay; leave blank to show to all players.
  - `ephemeral`: when `true` (default) the countdown lives only in memory and is never written to EzCountdown's `countdowns.yml`, preventing orphaned entries after a server restart.

### Changed

- `EzCountdownBeaconHook` now catches `DuplicateCountdownException` separately (reuses an existing countdown by name rather than silently dropping it) and catches the base `EzCountdownException` for all other EzCountdown errors, with distinct log messages for easier diagnosis.

---

## [1.1.1] - 2026-05-24

### Added

- Bumped project version to 1.1.1.
- Short-term fix for team-bank persistence: perform a compensating rollback of a player's profile when a subsequent team-bank save fails, preventing inconsistent state between player hearts and the team bank.
- Added focused unit tests that exercise team-bank rollback and atomicity paths to address patch-level coverage requirements; JaCoCo checks pass locally.

### Changed

- Bumped dependency versions (WorldEdit, WorldGuard, EzCountdown, Testcontainers, JUnit, Awaitility, SLF4J and others) per dependabot updates.

### Fixed

- Resolved a patch-coverage failure by adding targeted tests for `TeamBankService` and `TeamBankAdminService`; coverage for modified lines now meets project rules.

---

## [1.1.0] - 2026-05-17

> **What's new in 1.1.0:** shared Team Heart Bank (requires TeamsAPI), automated revive beacon
> placement with scheduling and random regions, WorldGuard protection for auto-spawned beacons,
> EzCountdown support for beacon warm-up timers, and an expanded interactive beacon GUI.
> Several bug fixes for bans, beacons, and the team bank.

### Added

#### Team Heart Bank *(requires [TeamsAPI](https://modrinth.com/plugin/teams-api))*

Teams can now pool hearts into a shared bank. Players deposit and withdraw hearts; admins can
inspect or adjust any team's balance directly from the console or in-game.

**Player commands:**

| Command | Permission |
|---|---|
| `/lifesteal teambank balance` | `lifesteal.teambank.balance` |
| `/lifesteal teambank deposit <amount>` | `lifesteal.teambank.deposit` |
| `/lifesteal teambank withdraw <amount>` | `lifesteal.teambank.withdraw` |

**Admin commands** — operate on any team by name or UUID:

| Command | Permission |
|---|---|
| `/lifesteal teambank admin balance <team>` | `lifesteal.teambank.admin.balance` |
| `/lifesteal teambank admin deposit <team> <amount>` | `lifesteal.teambank.admin.deposit` |
| `/lifesteal teambank admin withdraw <team> <amount>` | `lifesteal.teambank.admin.withdraw` |
| `/lifesteal teambank admin reset <team>` | `lifesteal.teambank.admin.reset` |
| `/lifesteal teambank admin transfer <from> <to> <amount>` | `lifesteal.teambank.admin.transfer` |

The bank uses YAML or MySQL storage, matching your existing storage setting.

**New `lifesteal-core.yml` keys:**

```yaml
team-bank:
  enabled: true
  max-hearts: 100           # global cap on a team bank balance
  per-team-overrides:       # optional per-team cap (overrides max-hearts for that team)
    MyTeam: 50              # key: team name or UUID
```

**Team-kill bypass** — heart transfers are skipped when killer and victim share a team.
Replaces the old flat `team-kill-bypass-with-teams-api` boolean with a richer section
(old key still works as a fallback — see [Migration notes](#migration-notes) below):

```yaml
team-kill-bypass:
  enabled: true
  exempt-worlds:            # worlds where the bypass does NOT apply
    - pvp-arena
  min-team-size: 2          # bypass only activates when the team has at least N members
```

#### Beacon Auto-Spawn

The plugin can now place revive beacons in the world automatically — on a recurring timer,
on demand via command, or at a random location within a configured bounding box or weighted
region list.

**[EzCountdown](https://modrinth.com/plugin/ezcountdown) Bossbar countdown**

![EzCountdown Beacon Countdown](https://i.ibb.co/60VcQ6Z1/image.png)

**Warming up time**

![Minecraft Lifesteal Revive Beacon Warming Up](https://i.ibb.co/wZshsy8b/image.png)

**Player selection**

![Beacon Player selection Revive](https://i.ibb.co/KRpjZw0/image.png)

**New `/beacon` command** — top-level alias for `/lifesteal beacon` — with three new subcommands:

| Command | Description |
|---|---|
| `/beacon spawn [world x y z]` | Place a beacon at explicit coordinates, or a random location |
| `/beacon despawn <id\|all>` | Remove one or all active plugin-spawned beacons |
| `/beacon spawns` | List all active plugin-spawned beacons and their status |

**New `revive-beacon.yml` keys under `spawn`:**

```yaml
spawn:
  max-concurrent: 1           # maximum simultaneously active plugin-spawned beacons
  expiry-minutes: 60          # auto-remove after N minutes (0 = never expire)
  cooldown-minutes: 30        # minimum time between consecutive spawns (0 = no cooldown)
  schedule:
    interval-minutes: 120     # auto-spawn every N minutes (0 = disabled)
  random-spawn:
    world: world
    min-x: -1000
    max-x:  1000
    min-z: -1000
    max-z:  1000
    min-y: 0                  # 0 = use world surface height (getHighestBlockY)
    max-y: 0
  random-spawn-regions:       # optional: named weighted regions replace the single bounding box
    spawn-area:
      weight: 3
      min-x: -200
      max-x:  200
      min-z: -200
      max-z:  200
  availability-event:         # announcements/effects when beacon becomes usable
    broadcast: true
    title: true
    particles: true
    fireworks: true
  countdown:
    name-prefix: "beacon-"    # EzCountdown timer name prefix
    per-type-messages: {}     # per-display-type message overrides
```

#### WorldGuard integration *(optional)*

A WorldGuard region is automatically created around each plugin-spawned beacon to prevent
players from breaking or tampering with it. The region is removed when the beacon despawns.
Configurable radius and flag overrides: `deny-build`, `deny-pvp`, `deny-mob-damage`,
`deny-explosions`. Silently skipped when WorldGuard is not installed.

#### EzCountdown integration *(optional)*

An EzCountdown timer is shown while a beacon warms up before becoming available. Supports
`ACTION_BAR`, `BOSS_BAR`, `CHAT`, `TITLE`, and `SCOREBOARD` display types. Falls back to
an internal timer when EzCountdown is not installed.

#### Soft dependencies

`WorldGuard`, `EzCountdown`, and `TeamsAPI` are now listed as `softdepend` in `plugin.yml`.
The plugin loads and works fully without any of them — each integration is silently skipped
when its dependency is absent.

#### Translations

All new messages (team bank player/admin commands, beacon auto-spawn announcements) are
translated in all eight bundled locales: `en`, `de`, `es`, `fr`, `nl`, `pt`, `ru`, `zh`.

### Fixed

- **Players were not banned at zero hearts when using the default `min-hearts` setting** —
  the zero-heart ban check ran against an already-floored value, so players reaching zero
  hearts were never banned under the default `min-hearts: 1.0`. Ban now fires correctly.
- **`/pardon <player>` was reversed on server restart** — manually pardoning a player (via
  `/pardon` or by editing `banned-players.json`) was undone the next time the server started,
  because the plugin re-applied the stored ban. Bukkit's ban list is now treated as
  authoritative: if a ban is missing there, it is removed from storage too.
- **Crash on Paper 26.1.2 when banning players** — an incompatibility with the Paper 26.1.2
  ban API caused a `ClassCastException` whenever the plugin tried to issue a ban. Fixed.
- **Revive beacon GUI opened when holding a revive voucher** — right-clicking a beacon with a
  valid voucher in hand should trigger a revive, not open the info GUI. The GUI was opening
  anyway due to listener priority ordering. Fixed.
- **Beacon availability broadcast and effects not fired for instant-availability beacons** —
  beacons with no countdown (immediate availability) skipped the availability event entirely,
  so no server broadcast, title overlay, particles, or fireworks were shown. Fixed.
- **Team bank returned "invalid amount" instead of "feature disabled"** — when the team bank
  was turned off, `deposit`/`withdraw` validated the heart amount before checking whether the
  feature was enabled, returning a misleading error. Corrected to check enabled-state first.
- **Overflow heart items dropped at the victim's respawn point instead of the kill location**
  — when a killer's inventory was full, the extra heart item spawned at the victim's new
  respawn position rather than at the kill site. Now dropped at the killer's location.
- **Team-bank messages missing from non-English locales** — `de`, `es`, `fr`, `nl`, `pt`,
  `ru`, and `zh` locale files were missing the team-bank message keys introduced in earlier
  builds. All locale files are now complete.

### Changed

- **Beacon info GUI** expanded from 27 to 54 slots: rows 4–5 now list eliminated players
  (click to select a revive target); row 6 has pagination and a direct "Use Beacon" button
  — players no longer need to close and reopen the beacon to perform a revive.
- **`team-kill-bypass-with-teams-api`** flat key superseded by the new `team-kill-bypass`
  section (see Added above). The old flat key is still read as a fallback — no immediate
  action required.

### Migration notes

No breaking changes. Existing configs continue to work without modification.
One key is superseded but remains backward-compatible:

| Old key (`lifesteal-core.yml`) | Replacement | Notes |
|---|---|---|
| `team-kill-bypass-with-teams-api: true/false` | `team-kill-bypass.enabled: true/false` | Old key still works as a fallback |

### Developer API

Four Bukkit events are fired during the plugin-spawned beacon lifecycle
(package `com.skyblockexp.ezlifesteal.api.event`):

| Event | Cancellable | Fires when |
|---|---|---|
| `BeaconSpawnEvent` | ✓ | Before the beacon block is placed in the world |
| `BeaconAvailableEvent` | | Beacon transitions from warm-up to available |
| `BeaconUsedEvent` | | A player successfully uses a beacon to revive someone |
| `BeaconExpiredEvent` | | Beacon expires naturally or is forcibly despawned |