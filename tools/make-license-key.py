#!/usr/bin/env python3
"""Generate an Arro-POS activation key for a shop that paid by bank transfer.

The app verifies the key offline with the same HMAC, so the shopkeeper can be
switched on over the phone even with no internet.

    ./tools/make-license-key.py shop@example.com
    ./tools/make-license-key.py shop@example.com --secret <BANK_LICENSE_SECRET>

The secret must match BANK_LICENSE_SECRET in the build the customer is running.
Read it from .env automatically when present.
"""
import argparse, hashlib, hmac, os, pathlib, sys


def shop_id_for(email: str) -> str:
    return hashlib.sha256(email.strip().lower().encode()).hexdigest()[:12]


def make_key(shop_id: str, secret: str) -> str:
    sig = hmac.new(secret.encode(), shop_id.strip().lower().encode(),
                   hashlib.sha256).hexdigest()[:8].upper()
    return f"ARRO-{shop_id[:4].upper()}-{sig}"


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("email", help="the shop's Google account email")
    ap.add_argument("--secret", help="BANK_LICENSE_SECRET (defaults to .env)")
    args = ap.parse_args()

    secret = args.secret
    if not secret:
        env = pathlib.Path(".env")
        if env.exists():
            for line in env.read_text().splitlines():
                if line.strip().startswith("BANK_LICENSE_SECRET="):
                    secret = line.split("=", 1)[1].strip()
    if not secret:
        print("error: no secret. Pass --secret or set BANK_LICENSE_SECRET in .env",
              file=sys.stderr)
        return 2

    sid = shop_id_for(args.email)
    print(f"shop id     {sid}")
    print(f"reference   ARP-{sid[:6].upper()}")
    print(f"key         {make_key(sid, secret)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
