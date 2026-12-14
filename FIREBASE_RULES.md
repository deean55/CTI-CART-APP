# Firebase security rules

Rules and config live at the repo root:

| File | What it is |
|---|---|
| `firestore.rules` | Firestore security rules |
| `storage.rules` | Cloud Storage security rules |
| `firestore.indexes.json` | The two composite indexes the app's queries need (`rfqs`: userId + timestamp, `machines`: supplierId + createdAt) |
| `firebase.json`, `.firebaserc` | Firebase CLI config (project `cti-cart`) |
| `firebase-tests/` | Emulator tests for both rule files |

**Nothing has been deployed.** These files are for you to review and publish.

## Publish: Firebase console (no tools needed)

1. Firebase console -> project **cti-cart** -> **Firestore Database -> Rules**. Paste the whole of `firestore.rules`, then **Publish**.
2. **Storage -> Rules**. Paste the whole of `storage.rules`, then **Publish**.
3. Optional: **Firestore Database -> Indexes**. Check the two indexes in `firestore.indexes.json` already exist (the app has been working, so they most likely do). Add any that are missing.

## Publish: Firebase CLI

```bash
npm install -g firebase-tools
firebase login
firebase deploy --only firestore:rules,storage --project cti-cart
```

`--only firestore:rules,storage` publishes the two rule files and nothing else. Do **not** add
`firestore:indexes` unless you want the indexes in your project to match `firestore.indexes.json`
exactly: the CLI offers to delete indexes that aren't listed there. Answer **No** to that prompt if you
aren't sure.

## Test the rules (optional, needs Java 11+)

```bash
cd firebase-tests
npm install
npm test
```

This starts the Firestore and Storage emulators and runs the allow/deny cases in `rules.test.mjs`.

## Before you publish: things to know

- **Roll the app out first.** This version of the app uploads machine photos to `machines/{uid}/...`
  and RFQ drawings to `rfq_files/{uid}/...` and sets an explicit content type on every upload. Older
  app versions upload to `machines/...` and `rfq_files/...`, which the new Storage rules refuse (read
  of existing files still works). Publish `storage.rules` once everyone is on this version.
- **Chats and orders:** the app now writes extra fields on chats (`participants`, `lastMessage`,
  `lastRead`, ...). The rules only allow exactly those fields.
- **User profiles are private.** `users/{uid}` can only be read by its owner (it holds phone, email and
  location). Company names shown to other people are copied onto quotes, chats and orders. If you build
  a "Browse suppliers" screen that needs to read other users' profiles, change `allow get` in the
  `users` block of `firestore.rules`.
- **Download links:** the file links the app stores (`...?alt=media&token=...`) work for anyone who has
  the link, whatever the Storage rules say. The rules control uploads, deletes and SDK reads.
- **Roles:** the "Switch role" button needs the role to stay changeable, so the rules accept
  `supplier`, `buyer` or empty only. Access is decided by ownership fields, not by role.
