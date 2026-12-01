# Security review

Short, and scoped to what actually protects a shop's data.

---

## Fixed

### Staff PINs were stored in plaintext

**Before:** `StaffEntity.pin` held the 4-digit PIN as entered, and sign-in was
`it.pin == pin`. Two consequences, both serious:

1. The Room database is a plain SQLite file. A rooted phone, an `adb pull`, or a
   mistakenly-included backup exposed every cashier's PIN.
2. **The database is uploaded to the shop's Google Drive** on every backup. Staff
   PINs were being copied to an account whose security this app does not control.

**After:** `data/security/PinHasher.kt` stores

```
pbkdf2$120000$<base64 salt>$<base64 hash>
```

PBKDF2-HMAC-SHA256, 120,000 iterations, 16-byte random salt per PIN. Chosen
because a 4-digit PIN has only 10,000 values — the salt defeats precomputation
and the iteration count makes each offline guess ~50-80ms, so a full keyspace
sweep goes from milliseconds to minutes per staff member.

Compatibility: a value with no `pbkdf2$` prefix is treated as a legacy plaintext
PIN, accepted once, and re-hashed on that successful sign-in. No shop is locked
out by the change.

### Unlimited PIN attempts

A 4-digit PIN with unlimited guesses is not a PIN. `signInWithPin` now locks the
till for 30 seconds after 5 consecutive failures. The counter is in memory on
purpose: force-stopping the app clears it, but a scripted brute force cannot
outrun a 30-second window that resets every 5 attempts — that turns 10,000
guesses into several hours.

**Remaining gap:** the lockout is per-process, so an attacker who can force-stop
the app repeatedly gets 5 guesses per restart. Closing that needs the counter
persisted, at the cost of a lockout someone can trigger against a shop
deliberately. For a small shop the in-memory version is the better trade.

---

## Already correct

### Settings is admin-only — in three places

| Layer | Location | What it does |
|---|---|---|
| Hidden | `MoreManagementHubScreen.kt:313` | Entry not rendered without `MANAGE_SETTINGS` |
| Locked | `SettingsConfigurationScreen.kt:89` | Renders `LockedScreenNotice` and returns |
| Enforced | `PosViewModel.kt:2005, 2141` | `if (!allow(MANAGE_SETTINGS)) return` |

Hiding a button is cosmetic; blocking the action is the rule. Both exist, which
is the right shape — a permission check that only hides UI is a suggestion.

This applies across all 19 permissions in `data/model/Roles.kt`, enforced by
`PermissionSet` rather than string comparisons on role names.

### Provider unlock

Ten taps on the offline card, then a dialog requiring **both** a code and the
provider Gmail. `CloudSettingsRepository.verifyProviderCode` compares an HMAC of
the code against a per-device salt, and refuses when a provider email is
configured and the entered one differs. The salt is generated on the device, so
the stored value cannot be replayed on another phone.

---

## Known weaknesses — not fixed, and why

### `BANK_LICENSE_SECRET` is extractable

It has to be in the APK for offline key verification. Anyone who decompiles can
mint their own activation keys. Documented in `docs/SETUP-GOOGLE-REVENUECAT.md`
§3 with the upgrade path (Ed25519 signed licence files, private key held offline).

### The Room database is not encrypted

Room supports SQLCipher; this app does not use it. The database sits in app-private
storage, which is protected on a non-rooted device by the OS sandbox — but it is
readable on a rooted device, and it is what gets uploaded to Drive.

If you want it closed: add `net.zetetic:sqlcipher-android`, pass a passphrase held
in the Android Keystore, and migrate. That is a substantial change (every backup
format changes, and a forgotten passphrase loses the data) so it is a decision,
not a patch.

### Drive backups are not encrypted either

`CloudBackupManager` zips the database and uploads it. With PINs now hashed the
exposure is business data rather than credentials, but it is still readable by
anyone with access to that Drive account. Encrypting the zip with a key derived
from the owner's PIN would fix it, at the cost of the owner needing that PIN to
restore.

### The `drive.file` scope is correct

Worth stating because it is often got wrong: `drive.file` only exposes files the
app itself created. It cannot read the rest of the shop's Drive, and it does not
require Google's OAuth verification review.
