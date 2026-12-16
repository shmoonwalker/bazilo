#!/usr/bin/env python3
"""Frames the raw app screens into store screenshots and draws the Play feature graphic.

Raw screens come from `./gradlew :composeApp:storeShots` (docs/store/screenshots/raw).
Run from the repository root: `python3 scripts/store-screenshots.py` (needs Pillow).
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
STORE = ROOT / "docs/store"
RAW = STORE / "screenshots/raw"
FONTS = ROOT / "ui/src/commonMain/composeResources/font"
ICON = ROOT / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon.png"

# Brand colours (docs/design/brand-identity.md).
LAVENDER = (194, 180, 237)
PLUM = (146, 67, 110)
INK = (52, 35, 60)
PINK = (232, 171, 200)
LIME = (211, 236, 162)
WHITE = (255, 250, 255)

# Raw file name (without .png) -> caption. Keep in sync with docs/store/listing.md.
CAPTIONS = {
    "01-home": "Four party games.\nOne phone.",
    "02-pantomime-details": "Act it out.\nBeat the clock.",
    "03-pantomime-setup": "Make teams\nor shuffle us",
    "04-time-bomb-setup": "Pass the bomb\nbefore it goes BOOM",
    "05-outsider-setup": "Who is the\noutsider?",
    "06-bussen-setup": "Flip cards.\nClimb the pyramid.",
    "07-settings": "Sound, music and\nvibration: your call",
}

# Output folder -> (size, raw folder).
TARGETS = {
    "iphone-6.9": ((1320, 2868), "phone"),
    "ipad-13": ((2064, 2752), "tablet"),
    "play-phone": ((1080, 1920), "phone"),
}


def font(name, size):
    return ImageFont.truetype(str(FONTS / name), size)


def blobs(img, seed):
    """Soft pink and lime circles in the corners, so the set feels like one family."""
    w, h = img.size
    d = ImageDraw.Draw(img)
    r = int(w * 0.28)
    corners = [(-r // 2, -r // 3), (w - r * 3 // 2, -r // 2)]
    for i, (x, y) in enumerate(corners):
        d.ellipse((x, y, x + r * 2, y + r * 2), fill=PINK if (i + seed) % 2 else LIME)


def rounded(img, radius):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, *img.size), radius, fill=255)
    return mask


def frame(raw, size, caption, seed):
    w, h = size
    out = Image.new("RGB", size, LAVENDER)
    blobs(out, seed)

    # Caption: Outfit Bold, centred, top ~18%.
    d = ImageDraw.Draw(out)
    fs = int(min(w * 0.082, h * 0.042))
    f = font("outfit_bold.ttf", fs)
    top = int(h * 0.045)
    d.multiline_text((w / 2, top), caption, font=f, fill=INK, anchor="ma", align="center", spacing=int(fs * 0.12))
    text_bottom = d.multiline_textbbox((w / 2, top), caption, font=f, anchor="ma", align="center", spacing=int(fs * 0.12))[3]

    # Screen: as large as fits below the caption, rounded, with a soft plum shadow.
    gap = int(h * 0.03)
    avail_h = h - text_bottom - gap - int(h * 0.035)
    avail_w = int(w * 0.86)
    scale = min(avail_w / raw.width, avail_h / raw.height)
    sw, sh = int(raw.width * scale), int(raw.height * scale)
    screen = raw.convert("RGB").resize((sw, sh), Image.LANCZOS)
    x, y = (w - sw) // 2, text_bottom + gap
    radius = int(sw * 0.06)

    blur = int(w * 0.02)
    shadow = Image.new("RGBA", size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + blur // 2, x + sw, y + sh + blur // 2), radius, fill=(*INK, 90))
    out.paste(shadow.filter(ImageFilter.GaussianBlur(blur)), (0, 0), shadow.filter(ImageFilter.GaussianBlur(blur)))
    # Thin plum border reads as a device edge without drawing a specific phone.
    border = max(4, sw // 120)
    ImageDraw.Draw(out).rounded_rectangle((x - border, y - border, x + sw + border, y + sh + border), radius + border, fill=PLUM)
    out.paste(screen, (x, y), rounded(screen, radius))
    return out


def feature_graphic():
    w, h = 1024, 500
    out = Image.new("RGB", (w, h), PLUM)
    d = ImageDraw.Draw(out)
    d.ellipse((-140, 330, 200, 670), fill=LIME)
    d.ellipse((860, -160, 1180, 160), fill=PINK)

    icon_size = 300
    icon = Image.open(ICON).convert("RGB").resize((icon_size, icon_size), Image.LANCZOS)
    ix, iy = 70, (h - icon_size) // 2
    out.paste(icon, (ix, iy), rounded(icon, 70))

    tx = ix + icon_size + 60
    d.text((tx, 250), "bazilo", font=font("outfit_extrabold.ttf", 150), fill=WHITE, anchor="ls")
    d.multiline_text((tx + 4, 290), "The best stories\nhappen between turns.", font=font("dm_sans_medium.ttf", 38), fill=WHITE, spacing=8)
    return out


def main():
    for folder, (size, raw_dir) in TARGETS.items():
        dest = STORE / "screenshots" / folder
        dest.mkdir(parents=True, exist_ok=True)
        for i, (name, caption) in enumerate(CAPTIONS.items()):
            img = frame(Image.open(RAW / raw_dir / f"{name}.png"), size, caption, i)
            img.save(dest / f"{name}.png", optimize=True)
    feature_graphic().save(STORE / "feature-graphic.png", optimize=True)

    # Self-check: every output has the exact store size and no alpha channel.
    for folder, (size, _) in TARGETS.items():
        files = sorted((STORE / "screenshots" / folder).glob("*.png"))
        assert len(files) == len(CAPTIONS), folder
        for f in files:
            im = Image.open(f)
            assert im.size == size and im.mode == "RGB", (f, im.size, im.mode)
    fg = Image.open(STORE / "feature-graphic.png")
    assert fg.size == (1024, 500) and fg.mode == "RGB"
    print("ok")


if __name__ == "__main__":
    main()
