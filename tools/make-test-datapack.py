"""Create a local 26.2 suggestion test datapack from a locally available game jar."""
import json
import sys
import zipfile
from pathlib import Path

if len(sys.argv) != 2:
    raise SystemExit("Usage: python3 tools/make-test-datapack.py PATH_TO_26.2_SERVER_JAR")
root = Path(__file__).resolve().parents[1] / "build" / "test-datapack"

def write(name, value):
    path = root / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(value, encoding="utf-8")

with zipfile.ZipFile(sys.argv[1]) as jar:
    for source, dest in [
        ("data/minecraft/worldgen/biome/forest.json", "data/custom_mod/worldgen/biome/crystal_forest.json"),
        ("data/minecraft/worldgen/structure/village_plains.json", "data/custom_mod/worldgen/structure/crystal_village.json"),
    ]:
        write(dest, jar.read(source).decode("utf-8"))
    placement = json.loads(jar.read("data/minecraft/worldgen/structure_set/villages.json"))
    placement["structures"] = [{"structure": "custom_mod:crystal_village", "weight": 1}]
    write("data/custom_mod/worldgen/structure_set/crystal_villages.json", json.dumps(placement, indent=2))

write("pack.mcmeta", json.dumps({"pack": {"description": "Namespace suggestion tests",
    "min_format": [107, 1], "max_format": [107, 1]}}, indent=2))
write("data/custom_mod/function/start.mcfunction", "say Namespace suggestion test\n")
write("data/custom_mod/tags/worldgen/biome/crystal_forest.json",
      json.dumps({"values": ["custom_mod:crystal_forest"]}, indent=2))
print(root)
