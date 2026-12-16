#!/usr/bin/env python3
"""Generates the UI clicks (tap, tap_soft, back) as soft bubble pops: a sine whose pitch falls fast,
a 5 ms fade in and out, no noise and no tail. Usage: python3 scripts/ui-clicks.py OUT_DIR (writes WAV;
encode with ffmpeg -c:a aac -b:a 96k -ac 1). Needs numpy."""
import sys
import wave

import numpy as np

RATE = 48000
FADE_S = 0.005

# name: (start Hz, end Hz, length s, decay s, peak dBFS)
CLICKS = {
    "tap": (1500, 820, 0.040, 0.012, -18.0),
    "tap_soft": (1700, 1150, 0.028, 0.008, -22.0),
    "back": (1050, 560, 0.050, 0.015, -19.0),
}


def pop(start, end, length, decay, peak_db):
    t = np.arange(int(RATE * length)) / RATE
    # Exponential pitch fall reads as a "bubble", not a beep.
    freq = end + (start - end) * np.exp(-t / (length / 4))
    phase = 2 * np.pi * np.cumsum(freq) / RATE
    tone = np.sin(phase) + 0.15 * np.sin(2 * phase)
    env = np.exp(-t / decay)
    fade = int(RATE * FADE_S)
    env[:fade] *= 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, fade))
    env[-fade:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, fade))
    out = tone * env
    return out / np.abs(out).max() * 10 ** (peak_db / 20)


def main(out_dir):
    for name, spec in CLICKS.items():
        pcm = (pop(*spec) * 32767).astype("<i2")
        with wave.open(f"{out_dir}/{name}.wav", "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes(pcm.tobytes())


if __name__ == "__main__":
    main(sys.argv[1])
