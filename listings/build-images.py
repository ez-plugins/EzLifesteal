"""Build listing graphics from unaltered Minecraft screenshots. Requires Pillow."""

from pathlib import Path
from textwrap import wrap

from PIL import Image, ImageDraw, ImageFont, ImageOps

ROOT = Path(__file__).resolve().parent / "images"
SOURCE = ROOT / "source"
WIDTH, HEIGHT = 1440, 900
BACKGROUND = "#111723"
ACCENT = "#ff5571"
TEXT = "#f4f6fb"
MUTED = "#a9b5c8"


def font(size, bold=False):
    names = (
        ["C:/Windows/Fonts/segoeuib.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]
        if bold else
        ["C:/Windows/Fonts/segoeui.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]
    )
    for name in names:
        if Path(name).exists():
            return ImageFont.truetype(name, size)
    raise RuntimeError("Install Segoe UI or DejaVu Sans to build the listing graphics.")


def canvas(label, title, subtitle):
    image = Image.new("RGB", (WIDTH, HEIGHT), BACKGROUND)
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, 12, HEIGHT), fill=ACCENT)
    draw.text((64, 34), label.upper(), font=font(20, True), fill=ACCENT)
    draw.text((64, 62), title, font=font(52, True), fill=TEXT)
    draw.text((66, 130), subtitle, font=font(25), fill=MUTED)
    return image, draw


def panoramic(name, label, title, subtitle, box=None):
    image, draw = canvas(label, title, subtitle)
    with Image.open(SOURCE / (name + ".png")) as screenshot:
        width, height = screenshot.size
        crop = screenshot.crop(box or (width // 2 - 1250, 80, width // 2 + 1250, height - 90))
        picture = ImageOps.fit(crop, (1312, 650), method=Image.Resampling.LANCZOS)
    image.paste(picture, (64, 198))
    draw.text((64, 862), "EZLIFESTEAL  /  IN-GAME CAPTURE", font=font(17, True), fill=MUTED)
    image.save(ROOT / (name + ".jpg"), quality=94, subsampling=0)


def shop():
    image, draw = canvas("Player experience", "Heart shop", "A configurable inventory for heart vouchers.")
    draw.rounded_rectangle((64, 206, 650, 846), radius=20, fill="#1b2535")
    draw.text((100, 250), "Configure the offer", font=font(35, True), fill=TEXT)
    for y, line in [
        (330, "Choose voucher tiers and icons."),
        (385, "Set prices and quantities."),
        (440, "Customize names and lore."),
    ]:
        draw.ellipse((102, y + 9, 114, y + 21), fill=ACCENT)
        draw.text((132, y), line, font=font(25), fill=MUTED)
    draw.text((100, 720), "/hearts", font=font(32, True), fill=ACCENT)
    with Image.open(SOURCE / "shop-offer.png") as screenshot:
        crop = screenshot.crop((1220, 260, 2470, 1130))
        picture = ImageOps.contain(crop, (650, 640), method=Image.Resampling.LANCZOS)
    image.paste(picture, (700 + (650 - picture.width) // 2, 206 + (640 - picture.height) // 2))
    draw.text((64, 862), "EZLIFESTEAL  /  IN-GAME CAPTURE", font=font(17, True), fill=MUTED)
    image.save(ROOT / "heart-shop.jpg", quality=94, subsampling=0)


def revive_beacon():
    image = Image.new("RGB", (WIDTH, 1160), BACKGROUND)
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, 12, 1160), fill=ACCENT)
    draw.text((64, 34), "WORLD FEATURES", font=font(20, True), fill=ACCENT)
    draw.text((64, 62), "Revive beacons", font=font(52, True), fill=TEXT)
    draw.text((66, 130), "Select a banned player and redeem a revive voucher.", font=font(25), fill=MUTED)

    def scene(name, box, size):
        with Image.open(SOURCE / (name + ".png")) as screenshot:
            return ImageOps.fit(screenshot.crop(box), size, method=Image.Resampling.LANCZOS)

    image.paste(scene("revive-beacon-player", (470, 80, 2970, 1100), (1312, 400)), (64, 190))
    cards = [
        (64, "revive-beacon-voucher", "01  Select and use a voucher"),
        (736, "revive-beacon-success", "02  Restore the player"),
    ]
    for x, name, title in cards:
        draw.rounded_rectangle((x, 620, x + 640, 1092), radius=16, fill="#1b2535")
        draw.text((x + 20, 636), title, font=font(26, True), fill=TEXT)
        box = (1050, 250, 2900, 1080) if x == 64 else (1050, 250, 2390, 1080)
        image.paste(scene(name, box, (600, 300)), (x + 20, 682))
        with Image.open(SOURCE / (name + ".png")) as screenshot:
            message = screenshot.crop((0, 1196, 1450 if x == 736 else 760, 1244))
            message = ImageOps.contain(message, (600, 65), method=Image.Resampling.LANCZOS)
            image.paste(message, (x + 20, 998))
    with Image.open(SOURCE / "revive-beacon-selection.png") as screenshot:
        selection = screenshot.crop((0, 1172, 1450, 1244))
        selection = ImageOps.contain(selection, (600, 24), method=Image.Resampling.LANCZOS)
        image.paste(selection, (84, 1050))
    draw.text((756, 1040), "The player regains hearts and can rejoin.", font=font(20), fill=MUTED)
    draw.text((64, 1122), "EZLIFESTEAL  /  IN-GAME CAPTURES", font=font(17, True), fill=MUTED)
    image.save(ROOT / "revive-beacon.jpg", quality=94, subsampling=0)


def feature_card(name, label, title, subtitle, source, box, heading, points, command):
    image, draw = canvas(label, title, subtitle)
    draw.rounded_rectangle((64, 198, 764, 840), radius=18, fill="#1b2535")
    with Image.open(SOURCE / (source + ".png")) as screenshot:
        picture = ImageOps.contain(screenshot.crop(box), (660, 602), method=Image.Resampling.LANCZOS)
        image.paste(picture, (84 + (660 - picture.width) // 2, 218 + (602 - picture.height) // 2))
    draw.text((808, 244), heading, font=font(32, True), fill=TEXT)
    y = 316
    for point in points:
        draw.ellipse((810, y + 9, 822, y + 21), fill=ACCENT)
        for line in wrap(point, width=34):
            draw.text((838, y), line, font=font(24), fill=MUTED)
            y += 34
        y += 24
    draw.text((808, 746), command, font=font(26, True), fill=ACCENT)
    draw.text((64, 862), "EZLIFESTEAL  /  IN-GAME CAPTURE", font=font(17, True), fill=MUTED)
    image.save(ROOT / (name + ".jpg"), quality=94, subsampling=0)


def streak_reward():
    image, draw = canvas("Gameplay controls", "Kill streak rewards",
                         "Reward milestones with configurable items and broadcasts.")
    with Image.open(SOURCE / "kill-streak.png") as screenshot:
        scene = ImageOps.fit(screenshot.crop((950, 450, 2550, 1200)), (800, 390),
                             method=Image.Resampling.LANCZOS)
        image.paste(scene, (64, 198))
        message = ImageOps.contain(screenshot.crop((0, 1196, 1050, 1244)), (800, 60),
                                   method=Image.Resampling.LANCZOS)
        image.paste(message, (64, 616))
    draw.text((64, 700), "A configured two-kill broadcast", font=font(27, True), fill=TEXT)
    draw.rounded_rectangle((900, 198, 1376, 820), radius=18, fill="#1b2535")
    draw.text((934, 245), "Configure milestones", font=font(29, True), fill=TEXT)
    for y, line in [(325, "Choose kill thresholds."), (390, "Grant items or commands."),
                    (455, "Add Vault payouts."), (520, "Send private messages.")]:
        draw.ellipse((936, y + 9, 948, y + 21), fill=ACCENT)
        draw.text((962, y), line, font=font(23), fill=MUTED)
    draw.text((934, 730), "lifesteal-killstreaks.yml", font=font(22, True), fill=ACCENT)
    draw.text((64, 862), "EZLIFESTEAL  /  IN-GAME CAPTURE", font=font(17, True), fill=MUTED)
    image.save(ROOT / "kill-streak.jpg", quality=94, subsampling=0)


def beacon_controls():
    image, draw = canvas("World features", "Beacon controls",
                         "See the warm-up in the world and inspect the interaction menu.")
    draw.rounded_rectangle((64, 198, 1376, 692), radius=18, fill="#1b2535")
    with Image.open(SOURCE / "beacon-countdown.png") as screenshot:
        scene = ImageOps.contain(screenshot.crop((780, 0, 2660, 1120)), (750, 440),
                                 method=Image.Resampling.LANCZOS)
        image.paste(scene, (88 + (750 - scene.width) // 2, 222 + (440 - scene.height) // 2))
    with Image.open(SOURCE / "beacon-controls.png") as screenshot:
        menu = ImageOps.contain(screenshot.crop((1220, 150, 2650, 1250)), (490, 440),
                                method=Image.Resampling.LANCZOS)
        image.paste(menu, (854 + (490 - menu.width) // 2, 222 + (440 - menu.height) // 2))
    draw.text((64, 724), "01  Warm-up countdown", font=font(28, True), fill=TEXT)
    draw.text((64, 768), "Configure timer displays in revive-beacon.yml.", font=font(23), fill=MUTED)
    draw.text((808, 724), "02  Interaction menu", font=font(28, True), fill=TEXT)
    draw.text((808, 768), "Inspect status, location and voucher actions.", font=font(23), fill=MUTED)
    draw.text((64, 862), "EZLIFESTEAL  /  IN-GAME CAPTURES", font=font(17, True), fill=MUTED)
    image.save(ROOT / "beacon-controls.jpg", quality=94, subsampling=0)


if __name__ == "__main__":
    panoramic("heart-overlay", "Player experience", "Live heart display",
              "Keep players informed with an action bar or boss bar.")
    revive_beacon()
    panoramic("leaderboard", "World features", "In-world leaderboard",
              "Display the highest heart totals with a placed hologram.")
    shop()
    beacon_controls()
    panoramic("heart-bossbar", "Player experience", "Heart boss bar",
              "Choose a persistent boss bar display for current hearts.", (470, 0, 2970, 1239))
    feature_card("staff-controls", "Staff tools", "Smurf management",
                 "Open staff tools for reviewing suspicious kill patterns.", "smurf-management",
                 (1220, 270, 2470, 1130), "Manage investigations",
                 ["Review recent smurf alerts and kill logs.",
                  "Add or remove trusted player exemptions.",
                  "Hover over each control for its purpose."], "/lifesteal smurf")
    feature_card("heart-voucher", "Player experience", "Portable heart vouchers",
                 "Withdraw a configured heart item for trading or later use.",
                 "heart-voucher", (1250, 300, 2180, 1190), "Inspect the item",
                 ["Voucher names and tiers are configurable.",
                  "The item tooltip shows its heart value.",
                  "Withdrawal respects the minimum heart limit."], "/lifesteal withdraw")
    feature_card("smurf-review", "Staff tools", "Smurf detection",
                 "Review repeated kills and investigate staff alerts.",
                 "smurf-details", (1220, 170, 2220, 1080), "Review activity",
                 ["Open alert history and the kill log.",
                  "Set a rolling window and kill threshold.",
                  "Manage trusted player exemptions."], "/lifesteal smurf")
    streak_reward()
