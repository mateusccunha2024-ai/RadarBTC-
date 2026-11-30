from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1]
source = root / "app" / "src" / "main" / "res" / "drawable-nodpi" / "ic_launcher_foreground.jpg"
target = root / "desktop" / "src" / "main" / "resources" / "StomperBTC.ico"
target.parent.mkdir(parents=True, exist_ok=True)
with Image.open(source) as image:
    image.convert("RGBA").save(target, format="ICO", sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128)])
print(f"Ícone do Windows gerado: {target}")
