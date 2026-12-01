# Setup: Google sign-in, Play purchases, bank transfer, Drive

Four integrations, all built. **None of them can be finished without you**,
because each one needs a value or a registration that only the account owner can
create. This document is the checklist.

Everything is optional at build time: a missing key produces a clear
"not configured" message, not a crash.

---

## What is now in the app

| Piece | File | State |
|---|---|---|
| Google sign-in | `data/auth/GoogleAccount.kt` | Built. Needs a Web client ID. |
| Play purchases (RevenueCat) | `data/billing/RevenueCatBilling.kt` | Built. Needs a public SDK key + dashboard setup. |
| Bank transfer | `data/billing/BankTransferActivation.kt` | Built and self-tested. Needs a secret. |
| Entitlement state | `data/billing/Entitlement.kt` | Built. 14-day trial on first launch. |
| Paywall UI | `ui/screens/purchase/PurchaseScreen.kt` | Built, in the v2 design language. |
| Drive consent | `data/cloud/DriveAuthorizer.kt` | Built. Fixes the old silent failure. |
| Drive transport | `data/cloud/GoogleDriveCloudTransport.kt` | Pre-existing, now consent-gated. |

### The bug this fixes

The previous Drive code called `AccountManager.blockingGetAuthToken` directly.
The first time a scope is requested that throws `UserRecoverableAuthException`,
which carries an `Intent` the app is supposed to launch — **and nothing launched
it**. So "Connect Google account" appeared to work and then uploaded nothing on
any phone where the account had not already granted Drive. `DriveAuthorizer` now
runs the consent screen properly through Play Services and only then mints a
token.

---

## 1. Google Cloud Console

This one project covers **both** sign-in and Drive.

1. <https://console.cloud.google.com> → **New project** → name it `arro-pos`.
2. **APIs & Services → Library** → enable **Google Drive API**.
3. **APIs & Services → OAuth consent screen**
   - User type **External** → Create.
   - App name `Arro-POS`, support email, developer contact.
   - **Scopes** → Add → `.../auth/drive.file` (only this one).
   - **Test users** → add your own Gmail while developing.
   - When you ship publicly, press **Publish app**. `drive.file` is classed as
     non-sensitive, so this does **not** require Google's verification review.
4. **Credentials → Create credentials → OAuth client ID**, twice:

   **(a) Android client** — for sign-in on the device
   - Type: **Android**
   - Package name: `com.aistudio.lkpos.wkyvbc`
   - SHA-1: get it from your signing key (see below)

   **(b) Web client** — for the ID token the app sends to a backend
   - Type: **Web application**
   - Copy the **Client ID** → this goes in `.env` as `GOOGLE_WEB_CLIENT_ID`

### SHA-1 for the Android client

```bash
# debug builds
keytool -list -v -keystore ~/.android/debug.keystore \
  -alias androiddebugkey -storepass android | grep SHA1:

# the release APK you actually ship
keytool -list -v -keystore my-upload-key.jks \
  -alias upload -storepass "$STORE_PASSWORD" | grep SHA1:
```

Add **both** fingerprints to the same Android client. Play App Signing rotates
your upload key's certificate, so also copy the SHA-1 from
**Play Console → Release → Setup → App signing** and add that one too — otherwise
sign-in works in your test build and fails on the Store build.

---

## 2. RevenueCat (Play purchases)

1. <https://app.revenuecat.com> → new project → **Add app → Play Store**.
   - Package: `com.aistudio.lkpos.wkyvbc`
2. Connect Play: **Play Console → Setup → API access**, create a service account
   with *View financial data* + *Manage orders*, download the JSON, and upload it
   to RevenueCat.
3. **Entitlements → New** → identifier exactly **`pro`**.
4. **Products → Import** → `arro_pos_lifetime` → attach to entitlement `pro`.
5. **Offerings → New** → add the product as a package → mark *current*.
6. **Project settings → API keys** → copy the public key (`goog_…`) into `.env`
   as `REVENUECAT_PUBLIC_KEY`.

### In Play Console

- **Monetise → In-app products → Create product**
  - Product ID: `arro_pos_lifetime`
  - Type: **One-time** (not a subscription)
  - Set the price in LKR, activate it.
- The first upload must be a signed AAB with the billing permission before Play
  will let you activate the product.

> The product ID and entitlement ID are constants in `RevenueCatBilling.kt`. If
> you choose different names, change them there — there are only two.

---

## 3. Bank transfer

Most Sri Lankan shops pay by transfer, so this path is first-class.

1. Generate a secret:
   ```bash
   openssl rand -hex 32
   ```
2. Put it in `.env` as `BANK_LICENSE_SECRET`. Fill in the four `BANK_*` fields.
3. Rebuild. The paywall now shows your account details and a reference number.
4. When a customer transfers, generate their key:
   ```bash
   python3 tools/make-license-key.py shop@gmail.com
   # shop id     eb2b6c0d061b
   # reference   ARP-EB2B6C
   # key         ARRO-EB2B-D1EB8D7C
   ```
5. Send them the key. They type it into the paywall once. It is stored
   permanently and checked on every launch — no internet needed.

### What this protects against, honestly

- ✅ A random string will not activate.
- ✅ A key only works for the shop it was minted for.
- ❌ It does **not** stop someone decompiling the APK, reading the secret and
  minting their own keys. Nothing that runs entirely offline can.

That is a deliberate trade: the till must work with no internet, so the check
cannot be server-side. If piracy becomes real, switch to a signed licence file
(Ed25519, private key only on your machine) — the shape of `verify()` stays the
same and only the primitive changes.

**Do not** ship a build with a real `BANK_LICENSE_SECRET` to anyone but paying
customers, and do not put it in a public repo.

---

## 4. Drive backup

Unchanged in behaviour, but now it actually asks.

1. Complete section 1.
2. On the shop's phone, **Manage → Backup → Connect Google account**.
3. Approve the Google consent screen that appears (this is the step that used to
   be missing).
4. **Back up now** — the file lands in a Drive folder `arro-pos-<shopKey>`.

**Where the data goes:** a folder in *that shop's own* Drive. You do not host it,
you cannot read it, and it costs you nothing to run. `drive.file` means the app
can only see files it created itself — it cannot read the rest of their Drive.

**Limits to be aware of:** Drive has no offline queue, so a backup taken with no
signal simply fails and retries on the next scheduled sync (`CloudSyncWorker`).
Photos are not included in the backup.

---

## 5. Fill in `.env` and build

```bash
cp .env.example .env
# edit .env, fill the four blocks

./gradlew assembleRelease     # needs a JVM + Android SDK
```

If a value is left blank the app still builds; the matching feature reports
"not configured in this build" instead of pretending to work.
