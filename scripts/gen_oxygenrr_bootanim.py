#!/usr/bin/env python3
"""Generate crisp FHD+-scaled 60fps AMOLED Pitch Black x OnePlus Red (#EB0028) bootanimation.zip."""
import math
import os
import tempfile
import zipfile
from PIL import Image, ImageDraw

SIZE = 840  # ~78% of 1080px FHD+ width — bold flagship proportion
SS = 2      # 2x supersampling for razor-sharp anti-aliased edges
W = SIZE * SS
CX = CY = W // 2
S = W / 800.0  # Scale factor relative to original 800px supersampled canvas

BG = (0, 0, 0)
RED = (0xEB, 0x00, 0x28)
WHITE = (255, 255, 255)


def ease_out_cubic(t: float) -> float:
    return 1.0 - (1.0 - t) ** 3


def blend(c1, c2, alpha):
    return tuple(int(c1[i] * (1.0 - alpha) + c2[i] * alpha) for i in range(3))


def render_intro(frame_idx: int, total: int) -> Image.Image:
    t = frame_idx / max(1, total - 1)
    e = ease_out_cubic(t)
    img = Image.new("RGB", (W, W), BG)
    draw = ImageDraw.Draw(img)

    # Expanding OnePlus Red precision ring
    r_outer = int(124 * S * e)
    ring_w = max(6, int(10 * S * e))
    if r_outer > ring_w:
        draw.ellipse(
            (CX - r_outer, CY - r_outer, CX + r_outer, CY + r_outer),
            outline=blend(BG, RED, min(1.0, t * 1.4)),
            width=ring_w,
        )

    # Crisp central white dot fading in
    dot_r = int(18 * S * ease_out_cubic(max(0.0, (t - 0.25) / 0.75)))
    if dot_r > 0:
        draw.ellipse(
            (CX - dot_r, CY - dot_r, CX + dot_r, CY + dot_r),
            fill=WHITE,
        )

    return img.resize((SIZE, SIZE), Image.Resampling.LANCZOS)


def render_loop(frame_idx: int, total: int) -> Image.Image:
    t = frame_idx / total  # [0, 1)
    angle = t * 2.0 * math.pi
    pulse = 0.5 + 0.5 * math.sin(angle)

    img = Image.new("RGB", (W, W), BG)
    draw = ImageDraw.Draw(img)

    # Subtle outer carbon precision track
    r_orbit = 160 * S
    draw.ellipse(
        (CX - r_orbit, CY - r_orbit, CX + r_orbit, CY + r_orbit),
        outline=(30, 30, 30),
        width=max(4, int(4 * S)),
    )

    # Core OnePlus Red ring with gentle breathing pulse
    r_core = int((120 + 6 * pulse) * S)
    draw.ellipse(
        (CX - r_core, CY - r_core, CX + r_core, CY + r_core),
        outline=RED,
        width=max(8, int(10 * S)),
    )

    # Central crisp white dot
    r_dot = int((18 + 3 * (1.0 - pulse)) * S)
    draw.ellipse(
        (CX - r_dot, CY - r_dot, CX + r_dot, CY + r_dot),
        fill=WHITE,
    )

    # Twin OxygenOS-style orbiting precision dots (white + OnePlus Red)
    orb_r = 14 * S
    for offset, color in [(0.0, WHITE), (math.pi, RED)]:
        a = angle + offset
        ox = CX + r_orbit * math.cos(a)
        oy = CY + r_orbit * math.sin(a)
        for k in (3, 2, 1):
            ta = a - k * 0.14
            tx = CX + r_orbit * math.cos(ta)
            ty = CY + r_orbit * math.sin(ta)
            tr = orb_r * (1.0 - k * 0.22)
            tc = blend(BG, color, 1.0 - k * 0.28)
            draw.ellipse((tx - tr, ty - tr, tx + tr, ty + tr), fill=tc)
        draw.ellipse((ox - orb_r, oy - orb_r, ox + orb_r, oy + orb_r), fill=color)

    return img.resize((SIZE, SIZE), Image.Resampling.LANCZOS)


def main():
    out_zip = "/home/cobainsport/android/lineage/device/samsung/r11s/configs/media/bootanimation.zip"
    preview_png = "/home/cobainsport/.gemini/antigravity/brain/95f1c537-b11b-4a4d-a234-315093d0dd6a/scratch/bootanim_preview_840.png"
    os.makedirs(os.path.dirname(out_zip), exist_ok=True)

    with tempfile.TemporaryDirectory() as tmp:
        p0 = os.path.join(tmp, "part0")
        p1 = os.path.join(tmp, "part1")
        os.makedirs(p0)
        os.makedirs(p1)

        for i in range(30):
            render_intro(i, 30).save(os.path.join(p0, f"{i:04d}.png"), optimize=True)

        for i in range(60):
            im = render_loop(i, 60)
            im.save(os.path.join(p1, f"{i:04d}.png"), optimize=True)
            if i == 10:
                im.save(preview_png)

        desc = f"{SIZE} {SIZE} 60\nc 1 0 part0 #000000\nc 0 0 part1 #000000\n"
        with zipfile.ZipFile(out_zip, "w", compression=zipfile.ZIP_STORED) as zf:
            zf.writestr("desc.txt", desc)
            for part in ("part0", "part1"):
                pdir = os.path.join(tmp, part)
                for fn in sorted(os.listdir(pdir)):
                    zf.write(os.path.join(pdir, fn), f"{part}/{fn}")

    print(f"Generated {out_zip} ({os.path.getsize(out_zip)} bytes)")


if __name__ == "__main__":
    main()
