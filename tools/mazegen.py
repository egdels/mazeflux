#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Generates the shipped MazeFlux mazes.

The maze is a lattice: corridors run along odd rows and columns, so
tiles with odd x and y are junction nodes and the tiles between two
neighbouring nodes are the edges. Starting from the full lattice the
generator closes edges at random while keeping the maze mirror
symmetric, connected and free of dead ends. A pen for the chasers sits
in the middle; a tunnel pair can connect the left and right border.

Usage: tools/mazegen.py [--write]   (prints all levels, writes with --write)
"""

import random
import sys
from collections import deque
from pathlib import Path

W, H = 15, 27
NODES_X = list(range(1, W, 2))          # 1,3,...,13
NODES_Y = list(range(1, H, 2))          # 1,3,...,25
CX, CY = W // 2, H // 2                 # 7, 11

PEN_ROW = CY
PEN_X = range(CX - 2, CX + 3)           # interior 5..9
DOOR = (CX, CY - 1)
TUNNEL_ROW = CY


def pen_tiles():
    walls = set()
    for x in range(CX - 3, CX + 4):
        walls.add((x, CY - 1))
        walls.add((x, CY + 1))
    walls.add((CX - 3, CY))
    walls.add((CX + 3, CY))
    walls.discard(DOOR)
    inside = {(x, CY) for x in PEN_X}
    return walls, inside


PEN_WALLS, PEN_INSIDE = pen_tiles()
PEN_ALL = PEN_WALLS | PEN_INSIDE | {DOOR}


def mirror(p):
    return (W - 1 - p[0], p[1])


def build(seed, close_ratio, tunnel):
    rnd = random.Random(seed)
    nodes = {(x, y) for x in NODES_X for y in NODES_Y} - PEN_ALL
    edges = set()
    for (x, y) in nodes:
        for dx, dy in ((2, 0), (0, 2)):
            n = (x + dx, y + dy)
            if n in nodes:
                edges.add(((x + n[0]) // 2, (y + n[1]) // 2))
    edges -= PEN_ALL
    # Edges that must stay: the ring around the pen and the way to the door.
    keep = {(CX, CY - 2)} if (CX, CY - 2) in edges else set()
    above = CY - 2
    below = CY + 2
    for x in range(CX - 4, CX + 5):
        if (x, above) in edges:
            keep.add((x, above))
        if (x, below) in edges:
            keep.add((x, below))
    for y in range(above, below + 1):
        for x in (CX - 4, CX + 4):
            if (x, y) in edges:
                keep.add((x, y))
    if tunnel:
        for x in range(1, CX - 3):
            if (x, TUNNEL_ROW) in edges:
                keep.add((x, TUNNEL_ROW))
                keep.add(mirror((x, TUNNEL_ROW)))

    open_tiles = set(nodes) | set(edges)
    if tunnel:
        open_tiles |= {(x, TUNNEL_ROW) for x in range(1, CX - 3)}
        open_tiles |= {mirror((x, TUNNEL_ROW)) for x in range(1, CX - 3)}
    open_tiles |= {(CX, CY - 2), (CX, CY - 3)}

    def degree(t, tiles):
        return sum((t[0] + dx, t[1] + dy) in tiles or
                   (tunnel and t[1] == TUNNEL_ROW and t[0] + dx in (0, W - 1))
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))

    def valid(tiles):
        for t in tiles:
            if degree(t, tiles) < 2:
                return False
        start = next(iter(tiles))
        seen = {start}
        q = deque([start])
        while q:
            x, y = q.popleft()
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (x + dx, y + dy)
                if n in tiles and n not in seen:
                    seen.add(n)
                    q.append(n)
            if tunnel and y == TUNNEL_ROW and x in (1, W - 2):
                n = (W - 2 if x == 1 else 1, y)
                if n not in seen:
                    seen.add(n)
                    q.append(n)
        return len(seen) == len(tiles)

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
            if n[0] % 2 == 1 and n[1] % 2 == 1 and degree(n, trial) == 0:
                trial.discard(n)
        if valid(trial):
            open_tiles = trial
            closed += 1
    return open_tiles


def render(open_tiles, tunnel, enemies, player, orbs):
    grid = [['#'] * W for _ in range(H)]
    for (x, y) in open_tiles:
        grid[y][x] = '.'
    for (x, y) in PEN_INSIDE:
        grid[y][x] = '_'
    grid[DOOR[1]][DOOR[0]] = '='
    if tunnel:
        grid[TUNNEL_ROW][0] = 'T'
        grid[TUNNEL_ROW][W - 1] = 'T'
        for x in range(1, 4):
            grid[TUNNEL_ROW][x] = '_'
            grid[TUNNEL_ROW][W - 1 - x] = '_'
    spots = [(CX, CY - 2), (CX - 2, CY), (CX + 2, CY), (CX, CY)]
    for i in range(enemies):
        x, y = spots[i]
        grid[y][x] = str(i + 1)
    grid[player[1]][player[0]] = 'P'
    for (x, y) in orbs:
        grid[y][x] = 'o'
    return [''.join(r) for r in grid]


def stats(open_tiles):
    junctions = 0
    straight = 0
    for (x, y) in open_tiles:
        d = sum((x + dx, y + dy) in open_tiles
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if d >= 3:
            junctions += 1
    return junctions


# seed, closing ratio, tunnel, enemy count, player position
LEVELS = [
    (11, 0.45, True, 2),
    (23, 0.50, False, 3),
    (37, 0.55, True, 3),
    (41, 0.50, True, 4),
    (53, 0.60, False, 4),
    (67, 0.55, True, 4),
    (71, 0.62, True, 4),
    (89, 0.58, False, 4),
    (97, 0.65, True, 4),
    (101, 0.60, True, 4),
]


def quality(tiles, target):
    """Higher is better: enough junctions and no long corridors without one."""
    def deg(t):
        return sum((t[0] + dx, t[1] + dy) in tiles
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
    junctions = sum(1 for t in tiles if deg(t) >= 3)
    penalty = 0
    for horizontal in (True, False):
        for t in tiles:
            step = (1, 0) if horizontal else (0, 1)
            prev = (t[0] - step[0], t[1] - step[1])
            if prev in tiles:
                continue
            run = 0
            cur = t
            while cur in tiles:
                run = run + 1 if deg(cur) <= 2 else 0
                if run > 6:
                    penalty += 1
                cur = (cur[0] + step[0], cur[1] + step[1])
    return -abs(junctions - target) - 2 * penalty


def bridges(tiles, tunnel):
    """Number of corridor steps whose loss would cut the maze in two.

    A part of the maze reachable through a single corridor is a trap: the
    chasers can close it from one side."""
    nodes = set(tiles)
    if tunnel:
        nodes |= {(x, TUNNEL_ROW) for x in list(range(0, 4)) + list(range(W - 4, W))}

    def neighbours(t):
        x, y = t
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = ((x + dx) % W, y + dy) if tunnel and y == TUNNEL_ROW else (x + dx, y + dy)
            if n in nodes:
                yield n

    import sys
    sys.setrecursionlimit(10000)
    order, low, count = {}, {}, [0, 0]

    def visit(t, parent):
        order[t] = low[t] = count[0]
        count[0] += 1
        for n in neighbours(t):
            if n == parent:
                continue
            if n in order:
                low[t] = min(low[t], order[n])
            else:
                visit(n, t)
                low[t] = min(low[t], low[n])
                if low[n] > order[t]:
                    count[1] += 1

    visit(next(iter(sorted(nodes))), None)
    return count[1]


def make(seed, ratio, tunnel, enemies):
    target = 30
    best = None
    for s in range(seed * 1000, seed * 1000 + 300):
        candidate = build(s, ratio, tunnel)
        q = quality(candidate, target) - 10 * bridges(candidate, tunnel)
        if best is None or q > best[0]:
            best = (q, candidate)
    tiles = best[1]
    player = (CX, CY + 6)
    if player not in tiles:
        # Fall back to the nearest open tile on the centre column below the pen.
        player = min((t for t in tiles if t[1] > CY + 2),
                     key=lambda t: abs(t[0] - CX) * 3 + abs(t[1] - (CY + 6)))
    # Orbs sit on the inner rings, a third of the way in, not in the corners.
    spots = [(3, 6), (W - 4, 6), (3, H - 5), (W - 4, H - 5)]
    orbs = []
    for cx, cy in spots:
        best = min((t for t in tiles if t not in PEN_ALL and t != player
                    and abs(t[1] - CY) > 2),
                   key=lambda t: abs(t[0] - cx) * 1.2 + abs(t[1] - cy))
        orbs.append(best)
    return render(tiles, tunnel, enemies, player, orbs), (stats(tiles), bridges(tiles, tunnel))


def main():
    out = Path(__file__).resolve().parent.parent / 'assets' / 'levels'
    for i, (seed, ratio, tunnel, enemies) in enumerate(LEVELS, start=1):
        rows, junctions = make(seed, ratio, tunnel, enemies)
        print(f'level {i:02d}  seed={seed} ratio={ratio} junctions, bridges={junctions}')
        print('\n'.join(rows))
        print()
        if '--write' in sys.argv:
            (out / f'level{i:02d}.txt').write_text('\n'.join(rows) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
