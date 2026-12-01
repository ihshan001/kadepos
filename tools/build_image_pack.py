#!/usr/bin/env python3
"""
Builds a Kadepos product-image pack (.zip) from a folder of photos.

A pack is what the "Product photos" screen installs. Nothing in the app builds
one; this is the tool for whoever supplies the photos.

    python3 tools/build_image_pack.py --shop-type ELECTRONICS --photos ./photos \\
        --out electronics.zip --version 2026.11

The photos folder is matched to the starter catalogue by file name:

    ELE-001.jpg          matched to the product whose SKU is ELE-001
    anything.jpg         matched by the product name inside the file name
                         ("20W Fast Wall Charger.jpg" -> that product)

SKU wins over name, because a SKU is stable and a name is not. Every photo is
re-encoded to a square-ish JPEG and capped, so a pack stays small enough to send
over WhatsApp.

Two modes, because they answer different questions:

  --strict   fail if any catalogue product has no photo (for a first release)
  --check    report what would be matched, write nothing (for reviewing a pack)
"""
import argparse
import os
import re
import sys
import zipfile

# ---------------------------------------------------------------------------
# Reading the catalogue out of the generated Kotlin, so this tool can never
# disagree with the app about which SKUs exist.
# ---------------------------------------------------------------------------

CATALOG = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app/src/main/java/com/example/data/model/ProductCatalogPresets.kt",
)

SHOP_FUNCS = {
    "GROCERY": "groceryProducts",
    "FOOD_CAFE": "foodCafeProducts",
    "PHARMACY": "pharmacyProducts",
    "CLOTHING": "clothingProducts",
    "ELECTRONICS": "electronicsProducts",
    "STATIONERY": "stationeryProducts",
    "SALON": "salonProducts",
    "REPAIR": "repairProducts",
    "FLOWERS": "flowerProducts",
    "SHOES": "shoesProducts",
    "HARDWARE": "hardwareProducts",
    "TOYS_GIFTS": "toysGiftsProducts",
    "SPORTS": "sportsProducts",
}

# P("Name", selling, cost, "Category", "Unit", "SKU", "barcode", stock, low, fav, tracked)
ENTRY = re.compile(
    r'P\(\s*"(?P<name>(?:[^"\\]|\\.)*)"\s*,\s*[-\d.]+f?\s*,\s*[-\d.]+f?\s*,\s*'
    r'"(?P<category>(?:[^"\\]|\\.)*)"\s*,\s*"(?P<unit>(?:[^"\\]|\\.)*)"\s*,\s*'
    r'"(?P<sku>(?:[^"\\]|\\.)*)"'
)


def display_name(shop_type):
    """The catalogue's own display name, read from the generated Kotlin."""
    text = open(CATALOG, encoding="utf-8").read()
    m = re.search(
        r'ShopTypePreset\("' + re.escape(shop_type) + r'",\s*"((?:[^"\\]|\\.)*)"',
        text,
    )
    return m.group(1) if m else shop_type.replace("_", " ").title()


def catalogue(shop_type):
    """[(sku, name)] for one shop type, read from the generated Kotlin."""
    func = SHOP_FUNCS[shop_type]
    text = open(CATALOG, encoding="utf-8").read()
    start = text.find(f"private fun {func}()")
    if start < 0:
        raise SystemExit(f"{func} not found in {CATALOG}")
    end = text.find("private fun ", start + 1)
    body = text[start : end if end > 0 else len(text)]
    return [(m["sku"], m["name"]) for m in ENTRY.finditer(body)]


# ---------------------------------------------------------------------------
# Matching and packing
# ---------------------------------------------------------------------------


def key(name):
    """Loose comparison key: lowercase, letters and digits only."""
    return re.sub(r"[^a-z0-9]", "", name.lower())


def match_photos(products, photo_dir):
    """{sku: path} for the photos that match a catalogue product."""
    by_sku = {sku.upper(): sku for sku, _ in products}
    by_name = {key(name): sku for sku, name in products}

    photos = [
        f for f in sorted(os.listdir(photo_dir))
        if f.lower().endswith((".jpg", ".jpeg", ".png", ".webp"))
    ]

    matched, unmatched = {}, []
    for filename in photos:
        stem, _ = os.path.splitext(filename)
        sku = by_sku.get(stem.upper()) or by_name.get(key(stem))
        if sku is None:
            unmatched.append(filename)
            continue
        if sku in matched:
            print(f"  ! {filename}: {sku} already has {os.path.basename(matched[sku])}, skipping")
            continue
        matched[sku] = os.path.join(photo_dir, filename)
    return matched, unmatched


def shrink(path, max_edge=720, quality=82):
    """A JPEG no larger than max_edge on its long side.

    Uses Pillow when it is installed and falls back to the original bytes when
    it is not, so the tool works on a machine with nothing but Python.
    """
    try:
        from PIL import Image
    except ImportError:
        return open(path, "rb").read(), os.path.splitext(path)[1].lower()

    with Image.open(path) as image:
        image = image.convert("RGB")
        image.thumbnail((max_edge, max_edge))
        import io

        buffer = io.BytesIO()
        image.save(buffer, "JPEG", quality=quality, optimize=True)
        return buffer.getvalue(), ".jpg"


def build(shop_type, photo_dir, out_path, version, strict, check_only):
    products = catalogue(shop_type)
    if not products:
        raise SystemExit(f"No catalogue products found for {shop_type}")

    matched, unmatched = match_photos(products, photo_dir)
    missing = [sku for sku, _ in products if sku not in matched]

    print(f"{shop_type}: {len(products)} products in the catalogue")
    print(f"  {len(matched)} photo(s) matched, {len(missing)} without a photo")
    for name in unmatched[:20]:
        print(f"  ? {name} matched nothing (check the SKU or the product name)")
    if len(unmatched) > 20:
        print(f"  ? ... and {len(unmatched) - 20} more")

    if check_only:
        if missing:
            print("\nWithout a photo:")
            for sku in missing:
                name = next(n for s, n in products if s == sku)
                print(f"  {sku}  {name}")
        return 0

    if strict and missing:
        print(f"\n--strict: {len(missing)} product(s) have no photo", file=sys.stderr)
        return 1
    if not matched:
        print("\nNothing matched. Nothing written.", file=sys.stderr)
        return 1

    import json

    manifest = {
        "format": "kadepos-image-pack",
        "formatVersion": 1,
        "shopType": shop_type,
        "name": display_name(shop_type),
        "version": version,
        "images": [
            {"sku": sku, "file": f"images/{sku}.jpg", "product": name}
            for sku, name in products
            if sku in matched
        ],
    }

    with zipfile.ZipFile(out_path, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        zf.writestr("pack.json", json.dumps(manifest, indent=2))
        for entry in manifest["images"]:
            data, _ = shrink(matched[entry["sku"]])
            zf.writestr(entry["file"], data)

    size_kb = os.path.getsize(out_path) // 1024
    print(f"\nWrote {out_path} ({size_kb} KB, {len(manifest['images'])} photos)")
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--shop-type", required=True, choices=sorted(SHOP_FUNCS))
    parser.add_argument("--photos", required=True, help="folder of photos named by SKU or product")
    parser.add_argument("--out", default=None, help="output .zip (default: <shop-type>.zip)")
    parser.add_argument("--version", default="", help="free-form pack version")
    parser.add_argument("--strict", action="store_true", help="fail if any product has no photo")
    parser.add_argument("--check", action="store_true", help="report only, write nothing")
    args = parser.parse_args()

    if not os.path.isdir(args.photos):
        raise SystemExit(f"{args.photos} is not a folder")

    out = args.out or f"{args.shop_type.lower()}.zip"
    return build(args.shop_type, args.photos, out, args.version, args.strict, args.check)


if __name__ == "__main__":
    sys.exit(main())
