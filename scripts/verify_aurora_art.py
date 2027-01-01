from pathlib import Path
import base64
import re

root = Path("modules/toolbox-ui/src/main")
registry = (root / "java/ir/baios/toolbox/ui/AuroraArt.kt").read_text()
names = set(re.findall(r"R\.raw\.(tb_aurora_[a-z_]+)", registry))
assert len(names) == 16, f"Expected 16 bundled Aurora assets, got {len(names)}"
for name in sorted(names):
    encoded = (root / "res/raw" / (name + ".txt")).read_text()
    data = base64.b64decode(encoded, validate=False)
    assert data[:4] == b"RIFF" and data[8:12] == b"WEBP", f"Invalid WebP: {name}"
    assert len(data) > 1024, f"Empty or unexpectedly tiny asset: {name}"
    print(name, len(data))
print("Aurora artwork: all 16 real local assets verified")

