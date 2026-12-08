"""Fetch and resize the Wikimedia Commons sample photographs used by Foody.

Run manually with Python and Pillow when refreshing the bundled sample assets.
Pass asset names to refresh particular files. Source pages and licenses are
written to PHOTO_CREDITS.md; the two older photos are credited in DESIGN.md.
"""

import io
import json
import html
import re
import time
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

from PIL import Image, ImageOps


PHOTOS = {
    "foody_pho_real": "Two bowls of phở bò with various toppings.jpg",
    "foody_burger_real": "A Homemade Cheeseburger.jpg",
    "foody_pizza_real": "Margarita Pizza.jpg",
    "foody_cake_real": "ChocolateCake.jpg",
    "foody_milkshake_real": "Strawberry Milkshake - Acme Cafe in Vancouver.jpg",
    "foody_mango_real": "Mango Smoothie, Petra Restaurant, 2026 (02).jpg",
    "foody_cappuccino_real": "Capuccino.jpg",
    "foody_bun_bo_real": "Saigon Bun bo hue.jpg",
    "foody_chay_real": "Saigon Vegetarian food.jpg",
    "foody_pho_sang_real": "Pho in Saigon.jpg",
    "foody_com_bep_viet_real": "Cơm tấm sườn bì chả.jpg",
    "foody_com_co_ba_real": "Cơm Tấm Bì Sườn Chả.jpg",
    "foody_coffee_hy_vong_real": "Vietnamese iced coffee - Jan 31, 2018.jpg",
    "foody_coffee_ban_cong_real": "VN drip coffee on table.jpg",
    "foody_burger_bep_nho_real": "Homemade cheeseburger.jpg",
    "foody_cake_cuoi_hem_real": "Chocolate cake.jpg",
    "foody_bun_bo_hem_real": "Bun bo hue.JPG",
    "foody_category_local_real": "Com-Tam-2008.jpg",
    "foody_category_fast_real": "Vietnamese Bánh mì (Banh Mi) Sandwich.jpg",
    "foody_category_drink_real": "Ly pặc xỉu sữa đá ở Q1 ng18th8n2022.jpg",
    "foody_category_breakfast_real": "Vietnamese Phở.jpg",
    "foody_category_lunch_real": "Vietnamese family daily meal.jpg",
    "foody_category_dinner_real": "Pizza Margherita01.jpg",
}

OUTPUT = Path("app/src/main/res/drawable-nodpi")
OUTPUT.mkdir(parents=True, exist_ok=True)
credits = []

def fetch(url):
    request = urllib.request.Request(url, headers={
        "User-Agent": "FoodySampleApp/1.0 (educational image sourcing)"})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                return response.read()
        except urllib.error.HTTPError as error:
            if error.code != 429 or attempt == 4:
                raise
            time.sleep(5 * (attempt + 1))

query = urllib.parse.urlencode({
    "action": "query", "format": "json", "prop": "imageinfo", "redirects": "1",
    "iiprop": "url|extmetadata", "iiurlwidth": "960",
    "titles": "|".join(f"File:{title}" for title in PHOTOS.values()),
})
pages = json.loads(fetch(f"https://commons.wikimedia.org/w/api.php?{query}"))[
    "query"]["pages"].values()
by_title = {page["title"].casefold(): page for page in pages}

for name, title in PHOTOS.items():
    page = by_title[f"File:{title}".casefold()]
    if "imageinfo" not in page:
        raise ValueError(f"No Wikimedia file: {title}")
    info = page["imageinfo"][0]
    metadata = info.get("extmetadata", {})
    def field(key):
        value = metadata.get(key, {}).get("value", "")
        return " ".join(html.unescape(re.sub(r"<[^>]+>", " ", value)).split())

    license_name = field("LicenseShortName")
    if not (license_name.startswith("CC") or license_name in {"Public domain", "PD"}):
        raise ValueError(f"Review license for {title}: {license_name}")
    page_url = "https://commons.wikimedia.org/wiki/" + urllib.parse.quote(
        page["title"].replace(" ", "_"), safe=":(),")
    credits.append((name, page_url, field("Artist"), license_name,
                    field("LicenseUrl")))

    output = OUTPUT / f"{name}.webp"
    if output.exists() and name not in sys.argv[1:]:
        print(f"{name}: already present")
        continue
    url = info.get("thumburl", info["url"])
    data = fetch(url)
    with Image.open(io.BytesIO(data)) as image:
        image = ImageOps.exif_transpose(image).convert("RGB")
        image.thumbnail((960, 960), Image.Resampling.LANCZOS)
        image.save(output, "WEBP", quality=82, method=6)
        print(f"{name}: {image.width}x{image.height}, {output.stat().st_size} bytes")
    time.sleep(1)

with Path("PHOTO_CREDITS.md").open("w", encoding="utf-8") as output:
    output.write("# Nguồn ảnh mẫu Foody\n\n")
    output.write("Ảnh là món ăn và đồ uống chụp thật, không phải ảnh của các quán mẫu. "
                 "Các bản trong ứng dụng được thu nhỏ và chuyển sang WebP.\n\n")
    output.write("| Tài nguyên | Nguồn / tác giả | Giấy phép |\n| --- | --- | --- |\n")
    for name, page_url, artist, license_name, license_url in credits:
        license_link = f"[{license_name}]({license_url})" if license_url else license_name
        output.write(f"| `{name}.webp` | [{artist or 'Wikimedia Commons'}]({page_url}) | {license_link} |\n")
