# ThinkPhonics (Android)

An offline learning app for children from pre-school to Class 5: phonics, reading, maths, Kannada, Hindi, games and creative play. Everything runs on the phone with no account. Pictures are emoji and every sound is spoken by the phone's text-to-speech voice or made in code, so the app has no image or audio files. It carries its own fonts (Baloo 2, Baloo Tamma 2 and Noto Sans for Kannada and Hindi), so Kannada and Hindi show correctly even on phones without those fonts. It runs on Android 8 and newer, including Android 12.

ThinkPhonics is the one app for this project. The games from the former **Kids Learn** app (KidsLearnApp) are merged into it, so there is a single app, a single APK and a single version number.

## What's inside

- **Daily practice:** today's date and day in English, Kannada and Hindi; days of the week, months (calendar and Indian months) and numbers 1 to 100 in all three languages with sound (tables of 20, counting in tens, and quizzes for 1–20, 21–50 and 1–100); and an 8-question practice that changes every day and keeps a streak.
- **Learn to read:** Phonics steps (13 steps, from s a t p i n to wh ph ew oe au ey), CVC games (sound mixer, sound it out, balloon pop, middle vowel, word builder, word family wheel, short-vowel stories), Word play (sound pop, sound bingo, big & small letters, ABC order, sorting games, capital letters & full stops, word endings), phonics videos, Speak & Lips, Write & Say, Handwriting, sentences, read-along and sight words.
- **Handwriting (copywriting and correction):** letters, words and sentences in English, Kannada and Hindi on ruled copy-book lines. Children trace faint letters or copy on empty lines; "Check" gives a grade, draws the correct shape in red over their writing, circles weak letters and gives tips on size, sitting on the line, slant, spacing and the Hindi top line (शिरोरेखा). Sentences are written word by word.
- **Words:** 2-letter words, word bank (now also wild animals, baby animals, flowers & plants, farm, technology, town and more doing and describing words, each with Kannada, Hindi and a picture), tenses, match the following, and Spelling & typing (Spelling Bee, Typing Fun).
- **Dictionary (offline):** an English-to-English dictionary of about 62,000 words that works without internet: meanings by part of speech, examples, words that mean the same and opposites, the picture and Kannada/Hindi for word-bank words, read-aloud, "Did you mean…?" for misspellings, plurals and past forms (mice → mouse), Word of the day, Surprise me and recent words.
- **Word fun:** Meaning quiz (read the meaning, pick the word), Balloon word (guess the letters before the balloons pop), Unscramble and Odd one out.
- **Maths:** times tables, sums, Tell the time (read and set an analogue clock), Money in rupees (count coins and notes, pay at a shop), and Maths games (frog hops on a number line, fruit arrays for times, sharing sweets for dividing, make 10).
- **Discover:** Fact explorer (animals, space, body, plants, India, Earth & weather, with quizzes), Word search, and Think & reason (Connections, Guess my rule, Twenty questions, Detective, Hidden ships, Mini Sudoku, Peg solitaire, Fact or opinion, What if?, Twist tic-tac-toe, 2048, Flags, Mix & make).
- **Brain & talk:** Memory gym (What's missing?, Simon says, Number span, Spot the places, Shopping list, What changed?), Puzzle box (slide puzzles 3×3 and 4×4, Tower of Hanoi, Lights out, Maze), Brain boost (Colour trap, What comes next?, Shadow match, Balance puzzles, Quick count, Word links), Robo friend (a robot to chat with by voice or typing: maths, spelling, words in Kannada and Hindi, jokes, riddles, quizzes and stories), Ask Gyan (questions and answers on science, nature, India, the body and more), Talking cat (Mimi repeats what you say in a funny voice; pet, feed and play with her), and Speak & translate (talk or type in one of 19 languages and see and hear it in another; speech uses the phone's Google speech service; translation uses a Google Cloud key if one is set in the Parents area, otherwise Google ML Kit on the phone, otherwise it hands the text to the Google Translate app).
- **Play & make:** Games corner (Math Hero, Block Fit, Shape Puzzles, Little Chef, Feed the Monster, Memory Match, Pretend Town, Explore Science, Riddles & Jokes, Move Break), Music studio (piano with Sa Re Ga Ma, beat maker, learn a song), Code the robot (arrow blocks and repeats), Glow doodle (neon drawing with mirror and replay), Blockhaven Mini, Blockhaven 3D (the phone version of the BlockHaven PC game: a 3D block world with creative and survival modes, crafting, day and night, and saved worlds), Bike race (side-view motocross on 4 tracks against 3 riders, with flips and coins), Turbo Circuit Mini (the phone version of the TurboCircuit PC game: same 6 cars and 5 tracks, 3D chase camera or map view, 6-car races, a garage with engine, turbo, gearbox, tyres, brakes and nitro upgrades, and engine sounds), and more.
- **Yoga:** Yoga stories (6 adventures told pose by pose), Sing & move (6 movement songs including a kids' Surya Namaskar, plus 5/10/15-minute playlists), Animal yoga (Easy/Medium/Hard), Yoga power workouts, a Pose library of 40 poses rated ★1–5 with Sanskrit names that unlocks as children try more, partner poses, Yoga games (dice, pose freeze, Simon says, balance timer, breathing buddy, guess the pose) and badges. Background music: calm flute, bells or a drum beat.
- **Kannada & Hindi:** letters, gunitakshara / barakhadi, 19 vocabulary themes (new: feelings, weather, birds, festivals, kitchen), everyday sentences and games. If the phone's main voice cannot speak Kannada or Hindi, the app uses another installed voice that can (Google's speech engine first). If none can, it opens Google's own "install voice data" screen, or the Play Store page for Google's speech engine.
- **Look:** a rounded, child-friendly font and glassy see-through menus on a soft colourful background (real blur on Android 12 and newer, a lighter glass on older phones). Both can be turned off in the Parents area.
- **Grown-ups (PIN):** the Parents area (class, daily time limit, game rules, voices, look & fonts, translation key, scores and backup; "Forgot PIN?" resets the PIN with the phone's screen lock or a recovery code) and two grown-ups' apps that open only after the parent PIN:
  - **Expense Tracker:** the household expense book (entries, list, reports and sharing), protected by the parent PIN. It closes whenever it is left, so it needs the PIN again next time.
  - **Interview Desk:** timed multiple-choice job interviews. Results stay on the phone; an admin panel with its own password lists candidates, answers and decisions, and exports CSV.

Robo friend and Ask Gyan work offline. Their answers come from a knowledge list built into the app, and talking uses the phone's own speech recognition; they are not an online AI model. Only Speak & translate needs the internet, and its translation also works offline for a pair of languages once a parent has downloaded them (about 30 MB per language, from Speak & translate after the PIN; downloaded languages are listed and removed in the Parents area).

## Offline translation (Google ML Kit)

Offline translation uses Google ML Kit on-device translation (`com.google.mlkit:translate`). It works on phones without Google Play services. Its translation engine adds about 13 MB to the APK. ML Kit also sends Google anonymous usage statistics about the translation feature (through Google's `datatransport` library).

## Dictionary data

The dictionary is built from [WordNet 3.0](https://wordnet.princeton.edu/) (Princeton University) by `tools/DictBuild.java`, and its license is shipped next to the data in `app/assets/dict/LICENSE-WordNet.txt`. To keep it suitable for children it leaves out:

- names of people and places, and brand names;
- meanings WordNet marks as slang, obscene, disparaging, ethnic slurs, euphemisms or drug street names;
- meanings about sex, and a list of swear words;
- rarely used meanings.

`tools/dict-first.txt` chooses which meaning comes first for the word-bank words, so "whale" is the sea animal and not "a very large person". Rebuild it with:

```powershell
java tools/DictBuild.java <WordNet dict folder> app/assets/dict tools/dict-first.txt
```

## How the merged games work

The Kids Learn games are web pages in `app/assets/www`. ThinkPhonics opens one game at a time in a built-in web view (`WebGames.java`) and stays in charge: the game uses ThinkPhonics's voice, class and stars, the parents' time limit applies, and the game's back button returns to the ThinkPhonics menu. The pages can still be opened in a desktop browser for testing (`app/assets/www/index.html`).

## Build (Windows)

The build script uses the JDK and Android SDK in `D:\games\android-tools` and does not need Gradle:

```powershell
.\build.ps1                          # app is called "ThinkPhonics" on the phone
.\build.ps1 -AppName "Chintu Learns"  # any name you like under the icon
.\build.ps1 -Version 1.9 -Code 10     # next release: raise both so phones see it as newer
.\build.ps1 -Abis x86_64              # for the PC emulator (phones use the default arm64-v8a,armeabi-v7a)
```

The signed APK is written to `dist\ThinkPhonics.apk`. On the first build a signing key is created in `keystore\`. Keep that folder safe and out of git, because later builds must use the same key to install as updates.

Libraries: the build downloads the libraries in `tools/deps.txt` (ML Kit translate and what it needs, pinned in `tools/deps.lock`) from Google's Maven and Maven Central with `tools/Deps.java`. It keeps them in `libs\`, which is a download cache and stays out of git. After changing `tools/deps.txt`, run `java tools/Deps.java resolve .` to update the lock file.
