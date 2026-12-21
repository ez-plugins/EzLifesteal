# Listing assets

`markdown.md` is formatted for Modrinth and `bbcode.txt` for Spigot-style forums.
Both use immutable GitHub image URLs for the published graphics in commit
`30af5eaf969c4e7b684bb1b24ffb05ab7bce27f2`. Update these URLs when publishing
new graphics. Preview the local images directly while reviewing changes.

The graphics use genuine Minecraft screenshots captured on a local Paper
26.4.1 server. The shop uses a demonstration configuration with different
icons and prices. The beacon scene uses a temporary platform. The leaderboard
shows four test players with configured heart totals. The voucher, kill streak,
and smurf review graphics show the in-game item tooltip, broadcast, and staff
alert history respectively.

Additional captures show the heart boss bar, the beacon warm-up and interaction
menu, staff management controls, and a shop offer with its price tooltip.

The revive beacon graphic includes a nearby test player, voucher selection and hold
messages, and the successful revive animation. The flow was tested with an offline
banned player on Paper 26.4.1. The test server used a five-second voucher hold.

Unedited captures are in `images/source/`. To rebuild the graphics, install
Pillow and run `python listings/build-images.py` from the repository root.
The script requires Segoe UI or DejaVu Sans.
