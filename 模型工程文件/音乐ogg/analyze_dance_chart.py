#!/usr/bin/env python3
"""Offline dance-chart analyzer. Human-run, not Gradle."""

from __future__ import annotations

import argparse
import json
import math
import sys
from pathlib import Path

import numpy as np

try:
    import librosa
except ImportError:
    print("Need librosa + soundfile: pip install librosa soundfile", file=sys.stderr)
    sys.exit(1)


REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT_ROOT = REPO_ROOT / "src" / "main" / "resources" / "assets" / "bcs_furnishings" / "dance_chart"


def parse_song_id(song_id: str) -> tuple[str, str]:
    if ":" not in song_id:
        raise ValueError(f"song-id must be namespace:path, got {song_id}")
    ns, path = song_id.split(":", 1)
    if not ns or not path:
        raise ValueError(f"bad song-id {song_id}")
    return ns, path


def robust_norm(values: np.ndarray) -> np.ndarray:
    if values.size == 0:
        return values
    lo, hi = np.percentile(values, 5), np.percentile(values, 95)
    if hi <= lo:
        return np.clip(values, 0.0, 1.0)
    return np.clip((values - lo) / (hi - lo), 0.0, 1.0)


def guess_meter(y: np.ndarray, sr: int, beats: np.ndarray) -> tuple[int, float]:
    onset = librosa.onset.onset_strength(y=y, sr=sr)
    times = librosa.times_like(onset, sr=sr)
    beat_onsets = np.interp(beats, times, onset, left=0.0, right=0.0)
    scores = {}
    for meter in (3, 4):
        if beat_onsets.size < meter * 2:
            scores[meter] = 0.0
            continue
        n = (beat_onsets.size // meter) * meter
        stacked = beat_onsets[:n].reshape(-1, meter)
        mean = stacked.mean(axis=0)
        scores[meter] = float(mean[0] / (mean.mean() + 1e-8))
    best = max(scores, key=scores.get)
    total = scores[3] + scores[4]
    conf = scores[best] / total if total else 0.5
    return best, conf


def bar_energy(y: np.ndarray, sr: int, beats: np.ndarray, beats_per_bar: int) -> np.ndarray:
    rms = librosa.feature.rms(y=y)[0]
    rms_times = librosa.times_like(rms, sr=sr)
    n_bars = max(1, int(math.floor((len(beats) - 1) / beats_per_bar)))
    energies = []
    for bar in range(n_bars):
        i0 = bar * beats_per_bar
        i1 = min((bar + 1) * beats_per_bar, len(beats) - 1)
        t0, t1 = beats[i0], beats[i1]
        mask = (rms_times >= t0) & (rms_times < t1)
        energies.append(float(rms[mask].mean()) if np.any(mask) else 0.0)
    return robust_norm(np.asarray(energies, dtype=float))


def merge_short_sections(sections: list[dict], min_bars: int = 2) -> list[dict]:
    if not sections:
        return sections
    out = [dict(sections[0])]
    for sec in sections[1:]:
        prev = out[-1]
        if sec["end_bar"] - sec["start_bar"] < min_bars:
            prev["end_bar"] = sec["end_bar"]
            continue
        if prev["end_bar"] - prev["start_bar"] < min_bars:
            prev["end_bar"] = sec["end_bar"]
            prev["label"] = sec["label"]
            prev["style"] = sec["style"]
            continue
        if sec["style"] == prev["style"] and sec["start_bar"] == prev["end_bar"]:
            prev["end_bar"] = sec["end_bar"]
            continue
        out.append(dict(sec))
    return out


def sections_from_energy(energy: np.ndarray) -> list[dict]:
    n = len(energy)
    if n == 0:
        return []
    mean = float(energy.mean())
    intro_end = 0
    while intro_end < n and energy[intro_end] < mean * 0.75:
        intro_end += 1
    outro_start = n
    while outro_start > intro_end and energy[outro_start - 1] < mean * 0.75:
        outro_start -= 1
    chorus_start = int(np.argmax(energy))
    chorus_end = chorus_start + 1
    while chorus_start > intro_end and energy[chorus_start - 1] >= mean:
        chorus_start -= 1
    while chorus_end < outro_start and energy[chorus_end] >= mean:
        chorus_end += 1
    raw = []
    if intro_end > 0:
        raw.append({"start_bar": 0, "end_bar": intro_end, "label": "intro", "style": "gentle_sway"})
    if chorus_start > intro_end:
        raw.append({"start_bar": intro_end, "end_bar": chorus_start, "label": "verse", "style": "light_bounce"})
    if chorus_end > chorus_start:
        raw.append({"start_bar": chorus_start, "end_bar": chorus_end, "label": "chorus", "style": "campfire_ring"})
    if outro_start > chorus_end:
        raw.append({"start_bar": chorus_end, "end_bar": outro_start, "label": "verse", "style": "light_bounce"})
    if n > outro_start:
        raw.append({"start_bar": outro_start, "end_bar": n, "label": "outro", "style": "gentle_sway"})
    return merge_short_sections(raw)


def librosa_analyze(path: Path, start_bpm: float) -> dict:
    y, sr = librosa.load(path, sr=None, mono=True)
    duration = float(librosa.get_duration(y=y, sr=sr))
    tempo, beat_frames = librosa.beat.beat_track(y=y, sr=sr, start_bpm=start_bpm, units="frames")
    beats = librosa.frames_to_time(beat_frames, sr=sr)
    bpm = float(np.atleast_1d(tempo)[0])
    if beats.size >= 2:
        ioi = np.diff(beats)
        bpm = float(60.0 / np.median(ioi))
    meter, conf = guess_meter(y, sr, beats)
    energy = bar_energy(y, sr, beats, meter)
    sections = sections_from_energy(energy)
    first = float(beats[0]) if beats.size else 0.0
    return {
        "y": y,
        "sr": sr,
        "duration": duration,
        "bpm": bpm,
        "beats": beats,
        "meter": meter,
        "conf": conf,
        "energy": energy,
        "sections": sections,
        "first": first,
        "downbeat_offset": 0,
        "channels": 1,
    }


def allin1_analyze(path: Path, start_bpm: float) -> dict:
    try:
        from allin1 import analyze
    except ImportError as exc:
        raise RuntimeError("allin1 is not installed") from exc
    result = analyze(str(path))
    beats = np.asarray(getattr(result, "beats", []), dtype=float)
    downbeats = np.asarray(getattr(result, "downbeats", []), dtype=float)
    base = librosa_analyze(path, start_bpm)
    if beats.size:
        base["beats"] = beats
        ioi = np.diff(beats)
        if ioi.size:
            base["bpm"] = float(60.0 / np.median(ioi))
        base["first"] = float(beats[0])
    offset = 0
    if downbeats.size and base["beats"].size:
        first_down = float(downbeats[0])
        offset = int(np.argmin(np.abs(base["beats"] - first_down)))
        base["downbeat_offset"] = offset
        aligned = np.clip(base["beats"][offset:] if offset < base["beats"].size else base["beats"], 0, None)
        if aligned.size:
            base["beats"] = aligned
            base["first"] = float(aligned[0])
    meter, conf = guess_meter(base["y"], base["sr"], base["beats"])
    base["meter"] = meter
    base["conf"] = conf
    base["energy"] = bar_energy(base["y"], base["sr"], base["beats"], meter)
    segs = getattr(result, "segments", None) or getattr(result, "sections", None)
    if segs:
        mapped = []
        for seg in segs:
            label = str(getattr(seg, "label", getattr(seg, "type", "verse"))).lower()
            start = float(getattr(seg, "start", 0.0))
            end = float(getattr(seg, "end", start))
            start_bar = int(np.searchsorted(base["beats"], start) // meter)
            end_bar = int(math.ceil(np.searchsorted(base["beats"], end) / meter))
            style = "campfire_ring"
            mapped_label = "verse"
            if "intro" in label:
                style, mapped_label = "gentle_sway", "intro"
            elif "outro" in label or "ending" in label:
                style, mapped_label = "gentle_sway", "outro"
            elif "chorus" in label or "refrain" in label:
                style, mapped_label = "campfire_ring", "chorus"
            else:
                style, mapped_label = "light_bounce", "verse"
            mapped.append({"start_bar": start_bar, "end_bar": max(end_bar, start_bar + 1), "label": mapped_label, "style": style})
        if mapped:
            base["sections"] = merge_short_sections(mapped)
        else:
            base["sections"] = sections_from_energy(base["energy"])
    else:
        base["sections"] = sections_from_energy(base["energy"])
    return base


def probe_channels(path: Path) -> int:
    try:
        import soundfile as sf

        info = sf.info(str(path))
        return int(info.channels)
    except Exception:
        return 1


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", required=True)
    parser.add_argument("--song-id", required=True)
    parser.add_argument("--start-bpm", type=float, default=120.0)
    parser.add_argument("--backend", choices=("librosa", "allin1"), default="librosa")
    parser.add_argument("--beats-per-bar", type=int, default=0, help="0 = guess 3 or 4")
    parser.add_argument("--out-root", default=str(DEFAULT_OUT_ROOT))
    args = parser.parse_args()

    src = Path(args.input)
    ns, song_path = parse_song_id(args.song_id)
    if args.backend == "allin1":
        data = allin1_analyze(src, args.start_bpm)
    else:
        data = librosa_analyze(src, args.start_bpm)
    if args.beats_per_bar >= 2:
        data["meter"] = args.beats_per_bar
        data["energy"] = bar_energy(data["y"], data["sr"], data["beats"], args.beats_per_bar)
        data["sections"] = sections_from_energy(data["energy"])
        data["conf"] = 1.0

    channels = probe_channels(src)
    chart = {
        "default_style": "campfire_ring",
        "bpm": round(float(data["bpm"]), 4),
        "first_beat_offset_sec": round(float(data["first"]), 6),
        "beats_per_bar": int(data["meter"]),
        "beat_unit": 4,
        "downbeat_offset": int(data.get("downbeat_offset", 0)),
        "beats": [round(float(t), 6) for t in np.asarray(data["beats"]).tolist()],
        "bar_energy": [round(float(e), 4) for e in np.asarray(data["energy"]).tolist()],
        "sections": data["sections"],
    }
    out = Path(args.out_root) / ns / f"{song_path}.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(chart, indent=2) + "\n", encoding="utf-8")

    print(f"channels={channels} (need 1 for jukebox 3D)")
    print(f"length_in_seconds={data['duration']:.6f}")
    print(f"bpm={chart['bpm']}")
    print(f"beats_per_bar={chart['beats_per_bar']} confidence={data['conf']:.3f}")
    print(f"downbeat_offset={chart['downbeat_offset']}")
    print("first_8_beats=" + ", ".join(f"{t:.4f}" for t in chart["beats"][:8]))
    print("sections:")
    for sec in chart["sections"]:
        print(f"  bars [{sec['start_bar']}, {sec['end_bar']}) {sec['label']} -> {sec['style']}")
    print(f"wrote {out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
