"""Independent offline certification of every sparse reserve.

Requires python-sat (development-only). The app itself uses SparseSolver.java.
Run from repository root: python checks/sparse_sat_certify.py
"""
import itertools
import re
from pathlib import Path
from pysat.solvers import Solver


def unique(n, paths):
    area, pairs = n*n, len(paths)
    edges = [(i, j) for i in range(area) for j in (i+1, i+n)
             if j < area and ((j == i+1 and i%n < n-1) or j == i+n)]
    adjacent = [[] for _ in range(area)]
    for e, (a, b) in enumerate(edges, 1):
        adjacent[a].append((b, e))
        adjacent[b].append((a, e))
    terminals = {x: c for c, path in enumerate(paths) for x in (path[0], path[-1])}
    def color(cell, c): return len(edges) + cell*pairs+c+1
    with Solver(name="cadical195") as solver:
        for cell in range(area):
            incident = [e for _, e in adjacent[cell]]
            required = 1 if cell in terminals else 2
            for choice in itertools.combinations(incident, required+1):
                solver.add_clause([-e for e in choice])
            for choice in itertools.combinations(incident, len(incident)-required+1):
                solver.add_clause(list(choice))
            labels = [color(cell, c) for c in range(pairs)]
            solver.add_clause(labels)
            for a,b in itertools.combinations(labels,2): solver.add_clause([-a,-b])
            if cell in terminals: solver.add_clause([color(cell,terminals[cell])])
        for e,(a,b) in enumerate(edges,1):
            for c in range(pairs):
                solver.add_clause([-e,-color(a,c),color(b,c)])
                solver.add_clause([-e,-color(b,c),color(a,c)])
        # Exclude the known valid cover. Every remaining full solution has a
        # different selected edge set. Disconnected cycles are cut lazily.
        idx = {tuple(sorted(pair)):e for e,pair in enumerate(edges,1)}
        solver.add_clause([-idx[tuple(sorted((a,b)))]
                           for path in paths for a,b in zip(path,path[1:])])
        while solver.solve():
            selected = {e for e in solver.get_model() if 0 < e <= len(edges)}
            seen, cycles = set(), []
            for cell in range(area):
                if cell in seen: continue
                cells, component_edges = [cell], set()
                seen.add(cell)
                for a in cells:
                    for b,e in adjacent[a]:
                        if e in selected:
                            component_edges.add(e)
                            if b not in seen: cells.append(b); seen.add(b)
                if not any(a in terminals for a in cells):
                    cycles.append(component_edges)
            if not cycles: return False
            for cycle in cycles: solver.add_clause([-e for e in cycle])
        return True


def decode(n, encoded):
    paths = []
    for route in encoded.split(";"):
        start, steps = route.split(":")
        path = [int(start)]
        for step in steps:
            path.append(path[-1] + {"L":-1,"R":1,"U":-n,"D":n}[step])
        assert len(path) >= 3
        assert all(abs(a//n-b//n)+abs(a%n-b%n)==1 for a,b in zip(path,path[1:]))
        paths.append(path)
    assert sorted(cell for path in paths for cell in path) == list(range(n*n))
    return paths


if __name__ == "__main__":
    source = Path("src/main/java/app/superflow/SparseGenerator.java").read_text()
    entries = re.findall(r'new Entry\((\d+), (\d+), (\d+), "([^"]+)"\)', source)
    assert entries
    for n,p,m,encoded in entries:
        paths = decode(int(n),encoded)
        assert len(paths)==int(p)
        assert unique(int(n),paths), (n,p,m,encoded)
    print(len(entries), "independently SAT-certified unique sparse reserves")
