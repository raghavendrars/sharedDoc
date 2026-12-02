# ThinkPhonics (Android)

An offline learning app for children from pre-school to Class 5: phonics, reading, maths, Kannada, Hindi, games and creative play. Everything runs on the phone with no account. Pictures are emoji and every sound is spoken by the phone's text-to-speech voice or made in code, so the app has no image or audio files.

## What's inside

- **Learn to read:** Phonics steps (13 steps, from s a t p i n to wh ph ew oe au ey), CVC games (sound mixer, sound it out, balloon pop, middle vowel, word builder, word family wheel, short-vowel stories), Word play (sound pop, sound bingo, big & small letters, ABC order, sorting games, capital letters & full stops, word endings), phonics videos, Speak & Lips, Write & Say, sentences, read-along and sight words.
- **Maths:** times tables, sums, Tell the time (read and set an analogue clock), Money in rupees (count coins and notes, pay at a shop).
- **Discover:** Fact explorer (animals, space, body, plants, India, Earth & weather, with quizzes) and Word search.
- **Play & make:** Music studio (piano with Sa Re Ga Ma, beat maker, learn a song), Code the robot (arrow blocks and repeats), Glow doodle (neon drawing with mirror and replay), Blockhaven Mini, Turbo Circuit Mini, and more.
- **Kannada & Hindi:** letters, gunitakshara / barakhadi, 14 vocabulary themes, everyday sentences and games. If the phone has no Kannada or Hindi voice, the app offers to install one.
- **Parents (PIN):** class, daily time limit, game rules, voices, scores and backup.

## Build (Windows)

The build script uses the JDK and Android SDK in `D:\games\android-tools` and does not need Gradle:

```powershell
.\build.ps1                          # app is called "ThinkPhonics" on the phone
.\build.ps1 -AppName "Chintu Learns"  # any name you like under the icon
.\build.ps1 -Version 1.2 -Code 3      # next release: raise both so phones see it as newer
```

The signed APK is written to `dist\ThinkPhonics.apk`. On the first build a signing key is created in `keystore\`. Keep that folder safe and out of git, because later builds must use the same key to install as updates.
