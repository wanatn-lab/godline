#!/usr/bin/env python3
"""Generate two original, temporary mono PCM sound effects for pilot testing."""
import math
import os
import random
import struct
import sys
import wave

RATE = 44100


def envelope(t, duration, attack, decay):
    fade_in = min(1.0, t / attack)
    fade_out = min(1.0, max(0.0, (duration - t) / decay))
    return fade_in * fade_out


def write(path, values):
    with wave.open(path, 'wb') as out:
        out.setnchannels(1); out.setsampwidth(2); out.setframerate(RATE)
        out.writeframes(b''.join(struct.pack('<h', max(-32767, min(32767, round(v * 32767)))) for v in values))
    print(path, f'{len(values)/RATE:.2f}s')


def main(outdir):
    os.makedirs(outdir, exist_ok=True)
    rng = random.Random(20261215)
    duration = 1.10
    prev = 0.0; values = []
    for i in range(round(RATE * duration)):
        t = i / RATE
        prev = .88 * prev + .12 * rng.uniform(-1, 1)
        swell = .75 + .25 * math.sin(2 * math.pi * 3.0 * t)
        values.append(.52 * prev * swell * envelope(t, duration, .07, .18))
    write(os.path.join(outdir, 'sfx_main_fire_pilot.wav'), values)

    duration = 1.20; values = []
    for i in range(round(RATE * duration)):
        t = i / RATE; sound = 0.0
        for onset, frequency in ((.02, 880), (.16, 1174.66), (.30, 1567.98)):
            dt = t-onset
            if dt >= 0:
                sound += math.sin(2*math.pi*frequency*dt) * math.exp(-4.2*dt) * min(1.0, dt/.012)
        values.append(.19 * sound * envelope(t, duration, .02, .18))
    write(os.path.join(outdir, 'sfx_crystal_pilot.wav'), values)


if __name__ == '__main__': main(sys.argv[1])
