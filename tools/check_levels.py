#!/usr/bin/env python3
"""Check the supplied solutions without Android dependencies."""
import json
from collections import Counter, deque
from pathlib import Path

LEVELS = Path(__file__).resolve().parents[1] / 'app/src/main/assets/levels.json'
BASE = {'STRAIGHT': {1, 3}, 'CURVE': {0, 1}, 'TEE': {1, 2, 3}}
STEP = [(-1, 0), (0, 1), (1, 0), (0, -1)]

def openings(piece):
    return {(d + piece['rot']) % 4 for d in BASE[piece['type']]}

def reachable(level, board):
    start = (level['tapRow'], 0)
    if start not in board or 3 not in openings(board[start]):
        return set(), False
    seen, todo = {start}, deque([start])
    while todo:
        pos = todo.popleft()
        for d in openings(board[pos]):
            dr, dc = STEP[d]
            nxt = (pos[0] + dr, pos[1] + dc)
            if nxt in board and nxt not in seen and (d + 2) % 4 in openings(board[nxt]):
                seen.add(nxt)
                todo.append(nxt)
    end = (level['plantRow'], level['cols'] - 1)
    return seen, end in seen and 1 in openings(board[end])

def key(piece, rotatable):
    rot = None if rotatable else piece['rot'] % (2 if piece['type'] == 'STRAIGHT' else 4)
    return piece['type'], rot

def main():
    levels = json.loads(LEVELS.read_text(encoding='utf-8'))
    assert [level['id'] for level in levels] == list(range(1, 31))
    for level in levels:
        ident = level['id']
        fixed = {(p['r'], p['c']): p for p in level['fixed']}
        solution = {(p['r'], p['c']): p for p in level['solution']}
        rocks = {(p['r'], p['c']) for p in level['rocks']}
        assert len(fixed) == len(level['fixed']) and len(solution) == len(level['solution']), ident
        assert not (fixed.keys() & solution.keys() or rocks & (fixed.keys() | solution.keys())), ident
        assert all(0 <= r < level['rows'] and 0 <= c < level['cols'] for r, c in fixed.keys() | solution.keys() | rocks), ident
        tray = Counter(key(p, level['rotatable']) for p in level['tray'])
        needed = Counter(key(p, level['rotatable']) for p in level['solution'])
        assert not needed - tray, ident
        assert not reachable(level, fixed)[1], ident
        seen, won = reachable(level, fixed | solution)
        assert won and fixed.keys() <= seen, ident
        print(f'Level {ident}: OK')
    print('30 supplied solutions validated')

if __name__ == '__main__':
    main()
