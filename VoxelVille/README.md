# VoxelVille

An original block-building sandbox game for Android, with **PIN-protected parental controls** and
**play-time limits**.

**Download:** [`dist/VoxelVille.apk`](dist/VoxelVille.apk) (about 60 KB, Android 5.0+). To install it, open the
file on the phone and allow "Install unknown apps" for your browser or file manager when Android asks.

## The game

- A 3D world of 128 × 128 × 64 blocks with hills, lakes, beaches and trees. Every new world is different.
- Walk, jump, swim, or fly. You climb one-block steps automatically.
- Break and place 9 kinds of block: grass, dirt, stone, cobblestone, planks, logs, bricks, glass and sand.
- The world saves itself whenever you leave the game, and is still there the next time you play.
- All textures are drawn by the code, so the app contains no images apart from its icon.

**Controls** (landscape)

| Action | How |
|---|---|
| Move | Drag anywhere on the left side of the screen (a joystick appears) |
| Look | Drag on the right side |
| Jump / swim up | **Jump** |
| Dig / build | **Break** / **Place** (hold to repeat) at the crosshair |
| Choose block | Tap a slot in the bar at the bottom |
| Fly | **Fly** (top right). While flying, **Jump** goes up and **Down** goes down |
| Back to menu | **II** (top left) or the Back button |

## Parental controls

The first time the app opens, a parent creates a **4–8 digit PIN** and a **recovery question**.
**Parental Controls** on the main menu opens only with the PIN, and offers:

| Setting | Default |
|---|---|
| Daily time limit, set separately for weekdays and weekends | On: 60 min weekdays, 90 min weekends |
| Allowed play hours, e.g. 07:00–20:00 (windows past midnight work too) | Off |
| Break reminders after every N minutes of play | Every 30 min |
| Today's usage, **+15 min today**, **Reset today** | – |
| Change PIN | – |

How the limits work:
- Only time spent in the game counts, not time on the menu.
- The time left is shown at the top of the game screen. Warnings appear at 5 minutes and at 1 minute.
- When time runs out, or it's outside the allowed hours, the game saves and locks. A parent can tap
  **Parent: add time**, enter the PIN, and grant 15, 30 or 60 more minutes.
- Five wrong PINs in a row block further attempts for 60 seconds.
- A parent who forgets the PIN can answer the recovery question and choose a new one.
- The PIN and the recovery answer are stored as salted, iterated SHA-256 hashes, never as plain text.

**Limitations to know about:** the controls live inside the app. A child who can change the phone's date
or time, or clear the app's data in Android Settings, can get around them. Clearing the data also deletes
the world. For stronger protection, turn on *automatic date & time* and combine the app with Android's
app pinning or a family-safety app such as Google Family Link.

## Building

The APK is built without Gradle, using the Android tools packaged by Ubuntu/Debian:

```bash
sudo apt-get install -y android-sdk-platform-23 aapt dalvik-exchange zipalign apksigner openjdk-17-jdk
./build.sh          # -> dist/VoxelVille.apk
tools/test.sh       # plain-JVM tests: world generation, physics, block editing, save/load, time rules
```

`build.sh` creates a signing key in `keystore/` the first time it runs; that folder is ignored by git.
Keep the key if you want later builds to install as updates. An APK signed with a different key has to
replace the old app with an uninstall first, and that deletes the saved world and settings.

GitHub Actions (`.github/workflows/build-apk.yml`) builds the APK on every push and uploads it as a
workflow artifact.

## Code layout

| File | What it does |
|---|---|
| `MainActivity` | Main menu, today's time left |
| `SetupActivity` | First-run creation of the PIN and recovery question |
| `ParentActivity` | PIN-protected settings |
| `GameActivity` | Game screen: counts play time, shows the lock screen and break reminders |
| `ParentalControl`, `TimeRules`, `PinDialog` | PIN storage, lockout and time-limit rules |
| `World`, `Noise` | Terrain generation, saving and loading |
| `Player`, `Game`, `Input` | Physics, ray casting, breaking and placing blocks |
| `GameRenderer`, `TextureAtlas` | OpenGL ES 2.0 chunk meshes and the generated textures |
| `HudView` | Touch controls and hotbar |
