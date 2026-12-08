"""Extract existing project photos for category design previews (not AI generation)."""
from pathlib import Path
from PIL import Image, ImageOps
from rembg import remove, new_session

ROOT = Path(__file__).resolve().parents[2]
OUT = Path(__file__).resolve().parent / 'assets'
OUT.mkdir(exist_ok=True)
session = new_session('u2netp')
sources = {
    'local': 'foody_category_local_real',
    'fast': 'foody_category_fast_real',
    'drink': 'foody_category_drink_real',
    'breakfast': 'figma_category_breakfast',
    'lunch': 'figma_category_lunch',
    'dinner': 'figma_category_dinner',
}
for name, source in sources.items():
    photo = Image.open(ROOT / 'app/src/main/res/drawable-nodpi' / (source + '.webp'))
    result = remove(photo, session=session).convert('RGBA')
    bounds = result.getchannel('A').getbbox()
    if bounds:
        result = result.crop(bounds)
    result = ImageOps.contain(result, (464, 464), Image.Resampling.LANCZOS)
    canvas = Image.new('RGBA', (512, 512))
    canvas.alpha_composite(result, ((512-result.width)//2, (512-result.height)//2))
    canvas.save(OUT / (name + '.png'))
    print(name, 'saved', flush=True)
