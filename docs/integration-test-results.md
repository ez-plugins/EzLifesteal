# Integration test results

The local Paper 26.4.1 test server ran Java 25 with the EzLifesteal 1.2.2 build.
The downloaded Modrinth JARs were checked against their SHA-512 hashes.
They remain in the local test server's `plugins/` directory.

| Integration | Version | Result |
| --- | --- | --- |
| VaultUnlocked | 2.21.1 | Loaded as Vault and connected to EzEconomy |
| EzEconomy | 3.4.0 | Vault deposit and withdrawal passed with a test account |
| PlaceholderAPI | 2.12.3 | EzLifesteal expansion registered and resolved the default-heart placeholder |
| WorldGuard | 7.0.22 | Beacon region created with build denied and removed on despawn |
| WorldEdit | 7.4.7-beta-01 | Loaded as WorldGuard's dependency using the 26.4 adapter |
| EzCountdown | 2.1.0 | A five-second countdown moved a beacon to AVAILABLE with a custom prefix |
| EzSeasons | 2.2.0 | Manual season reset completed and restored stored test profiles to default hearts |
| TeamsAPI | 2.5.0 | Team name and size resolved using PvPIndex Factions |
| PvPIndex Factions | 1.1.10 | Native provider registered, two-member faction resolved, same-team bypass returned true and outsider bypass returned false |

WorldEdit warned that its build had not been tested with this Minecraft version.
KingdomsX 1.17.28 failed to initialize on Paper 26.4.1 and was removed from the
test server's plugin directory. PvPIndex Factions supplied the working team provider.
The bypass test used real faction records and simulated player objects. A full
in-game combat event remains untested. The economy service was
tested directly, and a player purchase through the shop was not exercised in
this integration run.

The temporary test probe was removed from the plugin directory after testing.
The server was stopped cleanly. `mvn verify` passed after the fixes.
