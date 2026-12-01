#!/usr/bin/env python3
"""Draw the two reader-bounty (poidh #45) figures from docs/fieldtest/reader/bounty-45-results.json.

    python3 tools/charts/make_bounty45.py --out /absolute/path [--scale 2] [--gif]

Uses the chart kit's palette, type and renderer, so the figures match the README images.
"""

import argparse
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_charts as kit  # noqa: E402
from make_charts import AMBER, DIM, FAINT, GRID, INK, RAISED, RULE, SAGE_1, SAGE_2, SAGE_3, X0, X1, text  # noqa: E402

RESULTS = kit.REPO / "docs" / "fieldtest" / "reader" / "bounty-45-results.json"
SOURCE = "Poidh bounty #45, judged 1 December 2026. Every score: docs/fieldtest/reader/bounty-45-results.md"


def reveal(t):
    """Eased 0..1 progress of a mark that starts at `start` seconds and takes `length`; always 1 for the still figure."""
    def shown(start, length):
        if t is None:
            return 1.0
        k = min(max((t - start) / length, 0.0), 1.0)
        return 1 - (1 - k) ** 3
    return shown


def judging(data, t=None, fade=1.0):
    claims = data["claims"]
    with_model = [c for c in claims if "sealedCorrectPct" in c]
    newer = [c for c in with_model if c["runtime"] == "b12900"]
    gate = [c for c in with_model if c["beatsStock2B"]]
    stages = [
        (str(len(claims)), "claims", "posted on poidh before the deadline"),
        (str(len(with_model)), "models", "one claim had no model file"),
        (str(len(with_model)), "run", f"{len(with_model) - len(newer)} in the app's llama.cpp, {len(newer)} in current llama.cpp"),
        (str(len(gate)), "pass the gate", "beat the stock 2B on 68 sealed questions, official strict script"),
        ("3", "blind panels", "answers shuffled under letters, each graded twice"),
        ("7", "rule checks", "size, licence, quantisation, training script, data, leaks, copying"),
        ("401", "chosen", "tied for best quality, every rule met, small and fast"),
    ]
    body = kit.heading((f"{len(claims)} claims, one reader.", " How bounty 45 was judged."),
                       "Each step follows the bounty post. A claim moves right only if it passes the step before.")
    gap = 26
    w = (X1 - X0 - gap * (len(stages) - 1)) / len(stages)
    # t (seconds) draws one frame of the animated version: the cards stay in place and fill in one step at a time.
    shown = reveal(t)
    top, h = 300, 330
    for i, (count, label, detail) in enumerate(stages):
        x = X0 + i * (w + gap)
        last = i == len(stages) - 1
        on = fade * shown(0.3 + 0.5 * i, 0.4)
        body += f'<rect x="{x:.1f}" y="{top}" width="{w:.1f}" height="{h}" rx="6" fill="{RAISED}" stroke="{RULE}" stroke-width="1.5"/>'
        body += f'<g opacity="{on:.3f}">'
        if last:
            body += f'<rect x="{x:.1f}" y="{top}" width="{w:.1f}" height="{h}" rx="6" fill="none" stroke="{AMBER}" stroke-width="2"/>'
        body += text(x + 18, top + 52, f"{i + 1:02d}", 16, AMBER if last else SAGE_3, 700, track=1)
        body += kit.statement(x + 16, top + 128, (count, ""), 64 if len(count) < 3 else 56)
        body += text(x + 18, top + 168, label, 20, AMBER if last else INK, 700)
        body += kit.lines(x + 18, top + 206, kit.wrap(detail, w - 36, 16), 16, 22, fill=DIM)
        if not last:
            body += kit.arrow(x + w + 3, top + h / 2, x + w + gap - 3, top + h / 2, SAGE_2)
        body += "</g>"
    body += text(X0, top + h + 64, "The strict score is the gate; the blind read ranks; speed breaks a tie between models of close quality.", 19, DIM)
    return kit.frame(body, "How poidh bounty 45 was judged", SOURCE)


def results(data, t=None, fade=1.0, title=None):
    # Bars are the blind read because it is what ranks the claims; the strict score only decides who is read blind,
    # so it sits in a quiet column on the right and cannot be mistaken for the ranking.
    # One row per builder: a claim replaced by the same builder's later claim is left out of the figure.
    rows = []
    for c in data["claims"]:
        if "sealedCorrectPct" not in c or c.get("replacedBy"):
            continue
        blind = c.get("blind") or {}
        latest = blind.get("B", blind.get("C", blind.get("A")))
        rows.append((f"Claim {c['claim']}", c["base"], c["sealedCorrectPct"], latest, c["claim"] == 401))
    rows.sort(key=lambda r: (-(r[3] if r[3] is not None else -1), -r[2]))
    stock = {r["model"].split(" (")[0]: r for r in data["reference"]}
    rows.append(("Our 2B today", "Qwen3.5 2B, stock", stock["Qwen3.5 2B"]["sealedCorrectPct"], stock["Qwen3.5 2B"]["blind"]["B"], False))
    rows.append(("Our 4B today", "Qwen3.5 4B, stock", stock["Qwen3.5 4B"]["sealedCorrectPct"], None, False))
    # t (seconds) draws one frame of the animated version: bars grow in row by row, then the tie bracket appears.
    # None draws the finished figure. fade dims every animated mark, so a loop can end without a jump.
    shown = reveal(t)
    body = kit.heading(title or ("The top four tie, read blind.", " 401 meets every rule."),
                       "Mean score 0 to 10 from blind graders on the 68 sealed questions. Right: the strict score, which is only the gate.")
    top, step, bar_h = 262, 32, 19
    scale_x, scale_w = X0 + 330, 700
    strict_x = X1

    def x_of(v):
        return scale_x + scale_w * v / 10

    base_y = top + step * len(rows) + 4
    for v in range(0, 11, 2):
        x = x_of(v)
        body += f'<line x1="{x:.1f}" y1="{top - 10}" x2="{x:.1f}" y2="{base_y}" stroke="{RULE if v == 0 else GRID}" stroke-width="{2 if v == 0 else 1}"/>'
        body += text(x, base_y + 24, str(v), 16, FAINT, 500, anchor="middle")
    body += text(strict_x, top - 22, "strict (gate)", 16, FAINT, 600, anchor="end")
    tied = 0
    for i, (name, base, sealed, blind, chosen) in enumerate(rows):
        y = top + i * step
        ours = name.startswith("Our")
        if ours and not rows[i - 1][0].startswith("Our"):
            body += f'<line x1="{X0}" y1="{y - 8}" x2="{X1}" y2="{y - 8}" stroke="{RULE}" stroke-width="1" stroke-dasharray="4 6"/>'
        colour = AMBER if chosen else (SAGE_1 if ours else SAGE_2)
        body += text(X0, y + 16, name, 19, AMBER if chosen else INK, 700)
        body += text(X0 + 132, y + 16, base, 16, DIM)
        if blind is not None:
            start = 0.3 + 0.12 * i
            width = max((x_of(blind) - scale_x) * shown(start, 0.8), 3)
            body += f'<g opacity="{fade:.3f}"><rect x="{scale_x}" y="{y}" width="{width:.1f}" height="{bar_h}" rx="2" fill="{colour}"/>'
            body += f'<g opacity="{shown(start + 0.6, 0.3):.3f}">'
            body += text(scale_x + x_of(blind) - scale_x + 10, y + 16, f"{blind:.2f}", 17, AMBER if chosen else INK, 700) + "</g></g>"
        else:
            reason = "did not beat the stock 2B, so not read blind" if not ours else "not read blind"
            body += text(scale_x + 4, y + 16, reason, 16, FAINT, 500, italic=False)
        body += text(strict_x, y + 16, f"{sealed:.1f}%", 16, DIM, 500, anchor="end")
        if i < 4 and not ours:
            tied += 1
    # The four rows within half a point of each other: a bracket says they are one group, not a ladder.
    bx = scale_x + scale_w + 110
    y0, y1 = top - 2, top + (tied - 1) * step + bar_h + 2
    body += f'<g opacity="{fade * shown(0.3 + 0.12 * len(rows) + 0.6, 0.4):.3f}">'
    body += f'<path d="M {bx - 10} {y0} L {bx} {y0} L {bx} {y1} L {bx - 10} {y1}" fill="none" stroke="{SAGE_3}" stroke-width="2"/>'
    body += text(bx + 14, (y0 + y1) / 2 - 4, "a tie:", 17, SAGE_3, 700)
    body += text(bx + 14, (y0 + y1) / 2 + 18, "within half a point", 16, DIM) + "</g>"
    body += text(X0, base_y + 56, "Ordered by blind read, latest panel each claim was in (panels differ by up to 0.35 on the same model). The strict score is the gate;", 16, FAINT)
    body += text(X0, base_y + 78, "the blind read ranks; within a tie, speed decides. 401 is the 2B in the top four that meets every rule in the bounty post.", 16, FAINT)
    replaced = [c for c in data["claims"] if c.get("replacedBy")]
    if replaced:
        pairs = ", ".join(f"{c['claim']} by {c['replacedBy']}" for c in replaced)
        body += text(X0, base_y + 100, f"One row per builder, showing their latest claim ({pairs} replaced). Every claim's scores are on the results page.", 16, FAINT)
    return kit.frame(body, "Blind-read scores for poidh bounty 45", SOURCE)


FPS = 20
# Seconds for each figure to fill in; then it holds, fades its marks, and loops without a jump.
GROW = {"bounty45-judging": 3.8, "bounty45-results": 2.8}
HOLD, FADE, REST = 6.0, 0.5, 0.3


def animate(name, draw, out, scale):
    """Write out/name.gif: render only the distinct frames, then repeat the grown frame for the hold."""
    import shutil
    import subprocess
    import tempfile
    tmp = Path(tempfile.mkdtemp())
    try:
        grow = GROW[name]
        plan = [(k / FPS, 1.0) for k in range(int(grow * FPS) + 1)]
        plan += [(grow, 1 - (k + 1) / (FADE * FPS)) for k in range(int(FADE * FPS))]
        pairs = []
        for n, (t, fade) in enumerate(plan):
            svg = tmp / f"u{n:03d}.svg"
            svg.write_text(draw(t, max(fade, 0.0)))
            pairs.append((svg, tmp / f"u{n:03d}.png"))
        if not kit.render_chrome(pairs, scale):
            sys.exit("Playwright with Chrome is needed to render these figures")
        grown = int(grow * FPS) + 1
        order = (list(range(grown)) + [grown - 1] * int(HOLD * FPS) + list(range(grown, len(plan)))
                 + [len(plan) - 1] * int(REST * FPS))
        for i, n in enumerate(order):
            shutil.copyfile(tmp / f"u{n:03d}.png", tmp / f"f{i:04d}.png")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-framerate", str(FPS), "-i", str(tmp / "f%04d.png"), "-vf",
                        "split[a][b];[a]palettegen=max_colors=96:stats_mode=diff[p];[b][p]paletteuse=dither=none:diff_mode=rectangle",
                        "-loop", "0", str(out / f"{name}.gif")], check=True)
    finally:
        shutil.rmtree(tmp, ignore_errors=True)
    return out / f"{name}.gif"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True, help="absolute output directory")
    ap.add_argument("--scale", type=float, default=2.0)
    ap.add_argument("--gif", action="store_true", help="write looping animated GIFs instead of still PNGs (needs ffmpeg)")
    args = ap.parse_args()
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    data = json.loads(RESULTS.read_text())
    if args.gif:
        print(animate("bounty45-judging", lambda t, f: judging(data, t, f), out, args.scale))
        print(animate("bounty45-results", lambda t, f: results(data, t, f), out, args.scale))
        return
    pairs = []
    for name, svg in (("bounty45-judging", judging(data)), ("bounty45-results", results(data))):
        path = out / f"{name}.svg"
        path.write_text(svg)
        pairs.append((path, out / f"{name}.png"))
    if not kit.render_chrome(pairs, args.scale):
        sys.exit("Playwright with Chrome is needed to render these figures")
    for _, png in pairs:
        print(png)


if __name__ == "__main__":
    main()
