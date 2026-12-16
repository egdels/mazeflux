#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Synthesises all MazeFlux sound effects into assets/sounds/.

Every sound is made here from plain waveforms, so the game ships no
third-party audio. Run: tools/sfxgen.py
"""

import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / 'assets' / 'sounds'


def note(name):
    names = {'C': -9, 'D': -7, 'E': -5, 'F': -4, 'G': -2, 'A': 0, 'B': 2}
    semitone = names[name[0]]
    rest = name[1:]
    if rest.startswith('#'):
        semitone += 1
        rest = rest[1:]
    elif rest.startswith('b'):
        semitone -= 1
        rest = rest[1:]
    octave = int(rest)
    return 440.0 * 2 ** ((semitone + (octave - 4) * 12) / 12)


def tone(freq_fn, seconds, wave_fn, attack=0.004, release=0.05, volume=0.6):
    n = int(RATE * seconds)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / RATE
        f = freq_fn(t) if callable(freq_fn) else freq_fn
        phase += 2 * math.pi * f / RATE
        env = min(1.0, t / attack) if attack > 0 else 1.0
        env *= min(1.0, (seconds - t) / release) if release > 0 else 1.0
        out.append(wave_fn(phase) * env * volume)
    return out


def sine(p):
    return math.sin(p)


def soft_square(p):
    # A square wave with rounded edges: bright but not harsh.
    return math.tanh(3.0 * math.sin(p)) * 0.8


def bell(p):
    return math.sin(p) * 0.7 + math.sin(2 * p) * 0.2 + math.sin(3.01 * p) * 0.1


def decay(samples, rate):
    return [s * math.exp(-rate * i / RATE) for i, s in enumerate(samples)]


def mix(*tracks):
    n = max(len(t) for t in tracks)
    return [sum(t[i] for t in tracks if i < len(t)) for i in range(n)]


def delay(samples, seconds):
    return [0.0] * int(RATE * seconds) + samples


def seq(notes, length, wave_fn=bell, gap=0.0, volume=0.5, decay_rate=6.0):
    track = []
    for name in notes:
        s = decay(tone(note(name), length, wave_fn, release=0.03, volume=volume), decay_rate)
        track += s + [0.0] * int(RATE * gap)
    return track


def noise(seconds, volume, decay_rate):
    rnd = random.Random(3)
    return decay([rnd.uniform(-1, 1) * volume for _ in range(int(RATE * seconds))], decay_rate)


def save(name, samples):
    peak = max(1e-9, max(abs(s) for s in samples))
    scale = min(1.0, 0.92 / peak)
    OUT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT / name), 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b''.join(struct.pack('<h', int(max(-1, min(1, s * scale)) * 32767))
                               for s in samples))


def main():
    # A short, round blip; the game raises its pitch with the flow level.
    save('dot.wav', decay(tone(lambda t: 660 + 2400 * t, 0.06, soft_square,
                               release=0.02, volume=0.4), 30))
    # Energy orb: a bright upward sweep with vibrato.
    save('orb.wav', mix(
        decay(tone(lambda t: 280 + 2200 * t * t + 30 * math.sin(t * 60), 0.45, soft_square,
                   release=0.1, volume=0.35), 3),
        delay(seq(['E6', 'B6'], 0.08, volume=0.3), 0.18)))
    # Chaser eaten: a quick rising gulp.
    save('eat_enemy.wav', mix(
        decay(tone(lambda t: 220 + 1800 * t, 0.22, soft_square, release=0.05, volume=0.4), 6),
        delay(seq(['G5', 'C6', 'G6'], 0.05, volume=0.35, decay_rate=10), 0.08)))
    # Caught: a crunch, then a wobbling fall.
    save('caught.wav', mix(
        noise(0.15, 0.35, 18),
        decay(tone(lambda t: 760 * math.exp(-2.4 * t) + 25 * math.sin(t * 50), 0.95, soft_square,
                   release=0.2, volume=0.45), 1.2)))
    # Level cleared: a rising run that ends on a chord.
    run = seq(['C5', 'E5', 'G5', 'C6', 'E6'], 0.08, volume=0.4, decay_rate=5)
    chord = mix(*[decay(tone(note(n), 0.7, bell, volume=0.3), 3) for n in ('C6', 'E6', 'G6')])
    save('level_clear.wav', run + chord)
    # Ready: a short three-note call.
    save('ready.wav', seq(['G4', 'D5'], 0.12, gap=0.03, volume=0.4)
         + decay(tone(note('G5'), 0.35, bell, volume=0.45), 5))
    # Gem eaten: a sparkling twinkle.
    save('gem.wav', mix(seq(['A6', 'E7', 'A7'], 0.06, volume=0.3, decay_rate=8),
                        delay(decay(tone(note('E7'), 0.3, sine, volume=0.2), 8), 0.1)))
    save('gem_appears.wav', mix(decay(tone(note('E6'), 0.4, bell, volume=0.3), 7),
                                delay(decay(tone(note('B6'), 0.35, bell, volume=0.25), 7), 0.07)))
    save('extra_life.wav', seq(['C6', 'G6', 'C7'], 0.09, volume=0.35, decay_rate=4))
    save('flow_up.wav', decay(tone(lambda t: 500 + 4000 * t, 0.16, sine, release=0.04,
                                   volume=0.35), 8))
    save('game_over.wav', seq(['E5', 'C5', 'A4'], 0.18, gap=0.02, volume=0.4, decay_rate=3)
         + decay(tone(lambda t: note('E4') - 20 * t, 0.7, soft_square, volume=0.3), 3))
    save('menu.wav', decay(tone(note('A5'), 0.05, sine, release=0.02, volume=0.4), 40))


if __name__ == '__main__':
    main()
