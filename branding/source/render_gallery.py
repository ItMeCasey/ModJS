"""Render ModJS 1920x1080 gallery cards, vertical reel slides, and MP4 videos.

Usage:
    python branding/source/render_gallery.py
"""
import pathlib
import shutil
import subprocess
import sys
from playwright.sync_api import sync_playwright

ROOT = pathlib.Path(__file__).resolve().parents[2]
HTML = ROOT / "branding" / "source" / "gallery.html"
GALLERY_DIR = ROOT / "branding" / "gallery"
SLIDES_DIR = ROOT / "branding" / "video" / "slides"
VIDEO_DIR = ROOT / "branding" / "video"

GALLERY_CARDS = [
    "01-custom-machines",
    "02-in-world-crafting",
    "03-block-info",
    "04-custom-menus",
    "05-recipe-viewers",
    "06-dev-tools",
]
WIDE_VIDEO_SLIDES = [
    ("00-intro", 3.5),
    ("01-custom-machines", 5.5),
    ("02-in-world-crafting", 5.5),
    ("03-block-info", 4.5),
    ("04-custom-menus", 4.5),
    ("05-recipe-viewers", 4.5),
    ("06-dev-tools", 5.0),
    ("07-outro", 3.5),
]
VERT_VIDEO_SLIDES = [
    ("v-00-intro", 3.0),
    ("v-01-machines", 5.0),
    ("v-02-recipes", 5.0),
    ("v-03-menus", 5.0),
    ("v-04-outro", 3.5),
]


def render_pngs():
    GALLERY_DIR.mkdir(parents=True, exist_ok=True)
    SLIDES_DIR.mkdir(parents=True, exist_ok=True)
    url = HTML.as_uri()
    with sync_playwright() as p:
        browser = p.chromium.launch(channel="chrome")
        page = browser.new_page(device_scale_factor=1)
        all_names = []
        for n, _ in WIDE_VIDEO_SLIDES + VERT_VIDEO_SLIDES:
            if n not in all_names:
                all_names.append(n)
        for name in all_names:
            w, h = (1080, 1920) if name.startswith("v-") else (1920, 1080)
            page.set_viewport_size({"width": w, "height": h})
            page.goto(f"{url}?slide={name}#{name}", wait_until="load")
            page.wait_for_timeout(120)
            out_slide = SLIDES_DIR / f"{name}.png"
            page.screenshot(path=str(out_slide), full_page=False)
            print(f"rendered {name} ({w}x{h})")
            if name in GALLERY_CARDS:
                shutil.copy2(out_slide, GALLERY_DIR / f"{name}.png")
        browser.close()


def build_video(slides, out_path, width, height):
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        print("ffmpeg not found on PATH; skipping video render", file=sys.stderr)
        return
    fps = 30
    fade = 0.45
    cmd = [ffmpeg, "-y"]
    filter_parts = []
    offsets = []
    acc = 0.0
    for i, (name, dur) in enumerate(slides):
        img = SLIDES_DIR / f"{name}.png"
        cmd += ["-i", str(img)]
        # Subtle smooth zoom-in (1.0 -> 1.035) on each slide for cinematic motion
        frames = int(round(dur * fps))
        filter_parts.append(
            f"[{i}:v]scale={width}:{height}:force_original_aspect_ratio=increase,"
            f"crop={width}:{height},setsar=1,"
            f"zoompan=z='min(zoom+0.00022,1.035)':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':"
            f"d={frames}:s={width}x{height}:fps={fps},"
            f"format=yuv420p[v{i}]"
        )
        if i > 0:
            offsets.append(acc - fade)
        acc += dur - (fade if i > 0 else 0.0)

    prev = "v0"
    for i in range(1, len(slides)):
        nxt = f"vx{i}" if i < len(slides) - 1 else "outv"
        filter_parts.append(
            f"[{prev}][v{i}]xfade=transition=fade:duration={fade:.2f}:offset={offsets[i-1]:.2f}[{nxt}]"
        )
        prev = nxt

    cmd += [
        "-filter_complex", ";".join(filter_parts),
        "-map", "[outv]",
        "-c:v", "libx264",
        "-preset", "medium",
        "-crf", "20",
        "-pix_fmt", "yuv420p",
        "-movflags", "+faststart",
        str(out_path),
    ]
    print(f"encoding {out_path.name} ({width}x{height})...")
    subprocess.run(cmd, check=True)
    print(f"wrote {out_path} ({out_path.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    if "--video-only" not in sys.argv:
        render_pngs()
    VIDEO_DIR.mkdir(parents=True, exist_ok=True)
    build_video(WIDE_VIDEO_SLIDES, VIDEO_DIR / "modjs-showcase-1080p.mp4", 1920, 1080)
    build_video(VERT_VIDEO_SLIDES, VIDEO_DIR / "modjs-reel-vertical-1080x1920.mp4", 1080, 1920)
