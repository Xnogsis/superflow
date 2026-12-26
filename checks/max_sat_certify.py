"""Independently certify new Max reserves with the shared offline SAT checker."""
import re
from pathlib import Path
from sparse_sat_certify import unique, decode

source = Path("src/main/java/app/superflow/MaxGenerator.java").read_text()
block = source.split("private static final String[][] NOVEL =")[1].split("private static int bin")[0]
groups = re.findall(r"\{([^{}]*)\}", block)
assert len(groups) == 4
total = 0
for (n, p), group in zip(((8, 4), (8, 5), (9, 5), (10, 5)), groups):
    for row in re.findall(r'"([0-9]+:[LRUD0-9;:]+)"', group):
        paths = decode(n, row)
        assert len(paths) == p
        assert unique(n, paths), (n, p, total)
        total += 1
assert total >= 40
print(total, "new Max reserves independently SAT-certified")
