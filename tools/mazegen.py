#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Generates the shipped MazeFlux mazes.

The maze is a lattice: corridors run along odd rows and columns, so
tiles with odd x and y are junction nodes and the tiles between two
neighbouring nodes are the edges. Starting from the full lattice the
generator closes edges at random while keeping the maze mirror
symmetric, connected and free of dead ends, and while no corridor runs
more than MAX_SEGMENT steps from one junction to the next. A pen for
the chasers (position and size vary per level) has its gate at the top;
a tunnel pair can connect the left and right border in any odd row.

Every level has its own layout: pen, tunnel row and player start are
given per level in LEVELS, so the mazes do not all look like the same
template. Among the candidate mazes the generator prefers few corridor
stretches holding a single dot between two junctions, as such stubs make
the last dots tedious to collect.

The four energy orbs are placed at random per maze (seeded, so the
output is stable), one in each quadrant: at least ORB_MIN_FROM_PLAYER
steps from the player's start and ORB_MIN_FROM_PEN from the pen's gate,
at least five steps from the outer corners and not on a spot an earlier maze already
uses. No maze mirrors its orbs: four orbs in mirrored spots near the
corners is the look of a classic of the genre, not ours.

Usage: tools/mazegen.py [--write]   (prints all levels, writes with --write)
"""

import random
import sys
from collections import deque
from pathlib import Path

W, H = 15, 27
NODES_X = list(range(1, W, 2))          # 1,3,...,13
NODES_Y = list(range(1, H, 2))          # 1,3,...,25
CX = W // 2                             # 7
STEPS = ((1, 0), (-1, 0), (0, 1), (0, -1))
# Longest corridor from one junction to the next, in steps.
MAX_SEGMENT = 7
CANDIDATES = 400
ORB_MIN_FROM_PLAYER = 8
ORB_MIN_FROM_PEN = 6
ORB_MIN_APART = 6


class Pen:
    """The chasers' pen: walls on even rows/columns, gate in the top wall."""

    def __init__(self, top, bottom, left):
        assert top % 2 == 0 and bottom % 2 == 0 and left % 2 == 0
        self.top, self.bottom, self.left, self.right = top, bottom, left, W - 1 - left
        self.door = (CX, top)
        self.inside = {(x, y) for x in range(left + 1, self.right)
                       for y in range(top + 1, bottom)}
        self.walls = set()
        for x in range(left, self.right + 1):
            self.walls.add((x, top))
            self.walls.add((x, bottom))
        for y in range(top, bottom + 1):
            self.walls.add((left, y))
            self.walls.add((self.right, y))
        self.walls.discard(self.door)
        self.all = self.walls | self.inside | {self.door}

    def ring(self):
        """Edge tiles of the corridor ring around the pen."""
        tiles = set()
        for x in range(self.left - 1, self.right + 2):
            tiles.add((x, self.top - 1))
            tiles.add((x, self.bottom + 1))
        for y in range(self.top - 1, self.bottom + 2):
            tiles.add((self.left - 1, y))
            tiles.add((self.right + 1, y))
        return tiles

    def starts(self):
        """Start 1 above the gate, the others inside, first interior row."""
        row = self.top + 1
        return [(CX, self.top - 1), (CX - 2, row), (CX + 2, row), (CX, row)]


def mirror(p):
    return (W - 1 - p[0], p[1])


def neighbours(t, tiles, tunnel_row):
    x, y = t
    for dx, dy in STEPS:
        n = (x + dx, y + dy)
        if tunnel_row is not None and y == tunnel_row and not 0 <= n[0] < W:
            n = (n[0] % W, y)
        if n in tiles:
            yield n


def longest_segment(tiles, tunnel_row):
    """Most steps between two junctions (3+ exits) along a corridor."""
    deg = {t: sum(1 for _ in neighbours(t, tiles, tunnel_row)) for t in tiles}
    longest = 0
    for start in tiles:
        if deg[start] < 3:
            continue
        for first in neighbours(start, tiles, tunnel_row):
            prev, cur, steps = start, first, 1
            while deg[cur] == 2:
                nxt = [n for n in neighbours(cur, tiles, tunnel_row) if n != prev]
                prev, cur = cur, nxt[0]
                steps += 1
                if cur == start or steps > 60:
                    break
            longest = max(longest, steps)
    return longest


def valid(tiles, tunnel_row):
    for t in tiles:
        if sum(1 for _ in neighbours(t, tiles, tunnel_row)) < 2:
            return False
    start = next(iter(tiles))
    seen = {start}
    q = deque([start])
    while q:
        t = q.popleft()
        for n in neighbours(t, tiles, tunnel_row):
            if n not in seen:
                seen.add(n)
                q.append(n)
    if len(seen) != len(tiles):
        return False
    return longest_segment(tiles, tunnel_row) <= MAX_SEGMENT


def tunnel_tiles(row):
    left = {(x, row) for x in range(0, 4)}
    return left | {mirror(t) for t in left}


def build(seed, close_ratio, pen, tunnel_row):
    rnd = random.Random(seed)
    nodes = {(x, y) for x in NODES_X for y in NODES_Y} - pen.all
    edges = set()
    for (x, y) in nodes:
        for dx, dy in ((2, 0), (0, 2)):
            n = (x + dx, y + dy)
            if n in nodes:
                edges.add(((x + n[0]) // 2, (y + n[1]) // 2))
    edges -= pen.all
    # Edges that must stay: the ring around the pen and the way up from the gate.
    keep = (pen.ring() | {(CX, pen.top - 2)}) & edges
    open_tiles = set(nodes) | set(edges) | {(CX, pen.top - 1), (CX, pen.top - 2)}
    if tunnel_row is not None:
        tunnel = tunnel_tiles(tunnel_row)
        keep |= tunnel & edges
        open_tiles |= tunnel
        keep |= tunnel
    open_tiles -= pen.all

    candidates = sorted(e for e in edges if e[0] <= CX and e not in keep)
    rnd.shuffle(candidates)
    target = int(len(candidates) * close_ratio)
    closed = 0
    for e in candidates:
        if closed >= target:
            break
        trial = set(open_tiles)
        trial.discard(e)
        trial.discard(mirror(e))
        # A node left with no corridor at all becomes wall as well.
        for n in list(trial):
            if n[0] % 2 == 1 and n[1] % 2 == 1 and not any(neighbours(n, trial, tunnel_row)):
                trial.discard(n)
        if valid(trial, tunnel_row):
            open_tiles = trial
            closed += 1
    return open_tiles


def junction_count(tiles, tunnel_row):
    return sum(1 for t in tiles if sum(1 for _ in neighbours(t, tiles, tunnel_row)) >= 3)


def bridges(tiles, tunnel_row):
    """Number of corridor steps whose loss would cut the maze in two.

    A part of the maze reachable through a single corridor is a trap: the
    chasers can close it from one side."""
    sys.setrecursionlimit(10000)
    order, low, count = {}, {}, [0, 0]

    def visit(t, parent):
        order[t] = low[t] = count[0]
        count[0] += 1
        for n in neighbours(t, tiles, tunnel_row):
            if n == parent:
                continue
            if n in order:
                low[t] = min(low[t], order[n])
            else:
                visit(n, t)
                low[t] = min(low[t], low[n])
                if low[n] > order[t]:
                    count[1] += 1

    visit(min(tiles), None)
    return count[1]


def walk(tiles, tunnel_row, start):
    dist = {start: 0}
    q = deque([start])
    while q:
        t = q.popleft()
        for n in neighbours(t, tiles, tunnel_row):
            if n not in dist:
                dist[n] = dist[t] + 1
                q.append(n)
    return dist


def render(tiles, pen, tunnel_row, enemies, player, orbs):
    grid = [['#'] * W for _ in range(H)]
    for (x, y) in tiles:
        grid[y][x] = '.'
    for (x, y) in pen.inside:
        grid[y][x] = '_'
    grid[pen.door[1]][pen.door[0]] = '='
    if tunnel_row is not None:
        for (x, y) in tunnel_tiles(tunnel_row):
            grid[y][x] = '_'
        grid[tunnel_row][0] = 'T'
        grid[tunnel_row][W - 1] = 'T'
    for i, (x, y) in enumerate(pen.starts()[:enemies]):
        grid[y][x] = str(i + 1)
    grid[player[1]][player[0]] = 'P'
    for (x, y) in orbs:
        grid[y][x] = 'o'
    return [''.join(r) for r in grid]


# Per level: seed, share of edges to close, pen (top wall, bottom wall,
# left wall), tunnel row or None, player start, whether the orbs are
# mirrored, chaser starts in the file. The order
# follows measured difficulty (look-ahead test player, all four chasers),
# easiest first; the share of closed edges alone says little about it.
LEVELS = [
    dict(seed=101, ratio=0.60, pen=(12, 14, 4), tunnel=21, player=(7, 19),
         mirrored=False, enemies=2),
    dict(seed=71, ratio=0.58, pen=(16, 18, 4), tunnel=11, player=(7, 25),
         mirrored=False, enemies=3),
    dict(seed=41, ratio=0.52, pen=(12, 16, 4), tunnel=19, player=(7, 23),
         mirrored=False, enemies=4),
    dict(seed=89, ratio=0.58, pen=(10, 14, 4), tunnel=None, player=(7, 21),
         mirrored=False, enemies=4),
    dict(seed=53, ratio=0.55, pen=(8, 10, 4), tunnel=15, player=(7, 19),
         mirrored=False, enemies=4),
    dict(seed=11, ratio=0.45, pen=(12, 14, 4), tunnel=13, player=(7, 23),
         mirrored=False, enemies=4),
    dict(seed=67, ratio=0.55, pen=(12, 14, 2), tunnel=5, player=(7, 21),
         mirrored=False, enemies=4),
    dict(seed=23, ratio=0.48, pen=(10, 12, 4), tunnel=17, player=(7, 21),
         mirrored=False, enemies=4),
    dict(seed=97, ratio=0.60, pen=(14, 16, 2), tunnel=9, player=(7, 21),
         mirrored=False, enemies=4),
    dict(seed=37, ratio=0.50, pen=(14, 16, 4), tunnel=7, player=(7, 23),
         mirrored=False, enemies=4),
]


def single_dot_stretches(tiles, tunnel_row):
    """Corridor tiles between two junctions: stretches of a single dot."""
    deg = {t: sum(1 for _ in neighbours(t, tiles, tunnel_row)) for t in tiles}
    return sum(1 for t in tiles if deg[t] == 2
               and all(deg[n] >= 3 for n in neighbours(t, tiles, tunnel_row)))


def quality(tiles, tunnel_row, target=30):
    return (-abs(junction_count(tiles, tunnel_row) - target) - 10 * bridges(tiles, tunnel_row)
            - 1.0 * single_dot_stretches(tiles, tunnel_row))


def place_orbs(spec, tiles, tunnel_row, pen, player, free, used):
    """Four orbs, one per quadrant, see the module comment."""
    rnd = random.Random(spec['seed'] * 7 + 3)
    from_player = walk(tiles, tunnel_row, player)
    from_gate = walk(tiles, tunnel_row, (CX, pen.top - 1))
    corners = [(1, 1), (W - 2, 1), (1, H - 2), (W - 2, H - 2)]
    middle = (pen.top + pen.bottom) / 2

    def ok(t, strict):
        if not free(t) or t == player or t[0] == CX:
            return False
        if from_player.get(t, 0) < ORB_MIN_FROM_PLAYER or from_gate.get(t, 0) < ORB_MIN_FROM_PEN:
            return False
        if any(abs(t[0] - c[0]) + abs(t[1] - c[1]) <= 4 for c in corners):
            return False
        # Clear of the corridor ring around the pen, and of the middle.
        if pen.left - 2 <= t[0] <= pen.right + 2 and pen.top - 2 <= t[1] <= pen.bottom + 2:
            return False
        if abs(t[0] - CX) < 3:
            return False
        return not strict or t not in used

    orbs = []

    def pick(left, upper):
        for strict in (True, False):
            spots = sorted(t for t in tiles if ok(t, strict)
                           and (t[0] < CX) == left and (t[1] < middle) == upper
                           and all(abs(t[0] - o[0]) + abs(t[1] - o[1]) >= ORB_MIN_APART
                                   for o in orbs))
            if spots:
                return rnd.choice(spots)
        raise ValueError('no spot for an orb')

    for upper in (True, False):
        spot = pick(True, upper)
        orbs.append(spot)
        if spec['mirrored']:
            orbs.append(mirror(spot))
        else:
            orbs.append(pick(False, upper))
    return orbs


def make(spec, used):
    pen = Pen(*spec['pen'])
    tunnel_row = spec['tunnel']
    best = None
    for s in range(spec['seed'] * 1000, spec['seed'] * 1000 + CANDIDATES):
        candidate = build(s, spec['ratio'], pen, tunnel_row)
        q = quality(candidate, tunnel_row)
        if best is None or q > best[0]:
            best = (q, candidate)
    tiles = best[1]
    starts = pen.starts()[:spec['enemies']]
    reserved = pen.all | (tunnel_tiles(tunnel_row) if tunnel_row is not None else set())
    from_start = walk(tiles, tunnel_row, starts[0])

    def free(t):
        return t in tiles and t not in reserved and t not in starts

    px, py = spec['player']
    player = min((t for t in tiles if free(t) and t[0] == CX and from_start.get(t, 0) >= 8),
                 key=lambda t: abs(t[1] - py))
    orbs = place_orbs(spec, tiles, tunnel_row, pen, player, free, used)
    used.update(orbs)
    rows = render(tiles, pen, tunnel_row, spec['enemies'], player, orbs)
    info = dict(junctions=junction_count(tiles, tunnel_row),
                bridges=bridges(tiles, tunnel_row),
                longest=longest_segment(tiles, tunnel_row),
                single=single_dot_stretches(tiles, tunnel_row))
    return rows, info


def main():
    out = Path(__file__).resolve().parent.parent / 'assets' / 'levels'
    only = [int(a) for a in sys.argv[1:] if a.isdigit()]
    used = set()
    for i, spec in enumerate(LEVELS, start=1):
        rows, info = make(spec, used)
        if only and i not in only:
            continue
        print(f'level {i:02d}  {spec}  {info}')
        print('\n'.join(rows))
        print()
        if '--write' in sys.argv:
            (out / f'level{i:02d}.txt').write_text('\n'.join(rows) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
