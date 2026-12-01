# Product image packs

A **pack** is a file of product photos for one shop type. The owner downloads
it once, chooses it on **More → Product photos**, and every item that has no
photo gets one. Photos they took themselves are never replaced.

The starter catalogue is 13 shop types × 50 products. A pack is how those 650
items get pictures without shipping megabytes of other businesses' stock in
every install.

## What the shopkeeper sees

1. **More → Product photos** shows `12 of 50 products have a photo`.
2. **Choose a pack file** opens the file picker. The app reads the pack and
   shows what is in it — how many photos, which shop type, the version.
3. If the pack is for a different shop type, it says so in words and refuses:
   *"This pack is for Pharmacy & Healthcare, but your shop is set up as
   Electronics & Mobile."*
4. **Install** fills the empty items and reports what it did: how many were
   added, how many kept the owner's own photo, how many are not in this
   catalogue, and how many photos would not decode.
5. **Save pack file** writes the photos already on the phone back out as a pack,
   so a second counter can install it. No internet and no account needed.

## The file

An ordinary ZIP. Nothing proprietary, so it can be built and inspected with
tools that are already on any machine.

```
pack.json                 manifest
images/<SKU>.jpg          one photo per product
```

```json
{
  "format": "kadepos-image-pack",
  "formatVersion": 1,
  "shopType": "ELECTRONICS",
  "name": "Electronics & Mobile",
  "version": "2026.11",
  "images": [
    { "sku": "ELE-001", "file": "images/ELE-001.jpg" },
    { "sku": "ELE-002", "file": "images/ELE-002.jpg", "product": "Micro USB Cable 1m" }
  ]
}
```

- `shopType` must be one of the keys in `ProductCatalogPresets` (`GROCERY`,
  `FOOD_CAFE`, `PHARMACY`, `CLOTHING`, `ELECTRONICS`, `STATIONERY`, `SALON`,
  `REPAIR`, `FLOWERS`, `SHOES`, `HARDWARE`, `TOYS_GIFTS`, `SPORTS`).
- Matching is **by SKU**. `product` is only a fallback for packs built by hand.
  A SKU is a catalogue line's stable identity; a name is not.
- Unknown fields are ignored, so a pack can carry extra metadata.

## Building one

```bash
python3 tools/build_image_pack.py \
    --shop-type ELECTRONICS \
    --photos ./photos \
    --out electronics.zip \
    --version 2026.11
```

Photos are matched to the catalogue by file name — `ELE-001.jpg` by SKU, or
`20W Fast Wall Charger.jpg` by product name. SKU wins. Each photo is re-encoded
to at most 720 px on its long edge at JPEG quality 82, so a pack stays small
enough to send over WhatsApp (the eight-photo sample is 48 KB).

Useful flags:

| flag | what it does |
| --- | --- |
| `--check` | report what matches and list the products still without a photo; write nothing |
| `--strict` | fail if any product is missing a photo — use it for a first release |

The tool reads the SKUs out of `ProductCatalogPresets.kt`, so it can never
disagree with the app about which items exist.

## What installing deliberately does not do

- **It never overwrites the owner's photo.** A product with an `imageUrl` is
  skipped, and the count is reported. Someone who walked around their shop with
  the camera should not lose that work to a pack.
- **It never writes outside its own folder.** A zip entry named
  `../../databases/pos.db` is reduced to its bare file name, so a crafted pack
  cannot touch the shop's data.
- **It never decodes a whole photo.** Bounds are read first and the bitmap is
  sampled down, so a 12 MP photo (≈48 MB in memory) costs one capped tile.
- **It never installs the wrong shop type.** The check happens before a byte is
  written.

## Where the photos go

`files/image_packs/<SHOP_TYPE>/<productId>_<SKU>.jpg` — app-private, next to the
camera photos in `files/product_images/`.

**Known gap:** `CloudBackupManager` zips the database only. Product photos are
not in the Drive backup, and there is no restore path yet, so a restored phone
has `imageUrl` values pointing at files that are not there. The product card
falls back to a drawn placeholder, so nothing crashes — but the photos are gone.
Carrying both folders in the backup (and zip inflation on restore) is the fix,
and it belongs with the restore feature rather than before it.
