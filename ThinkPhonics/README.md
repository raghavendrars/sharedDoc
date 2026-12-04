# ThinkPhonics (Android)

An offline learning app for children from pre-school to Class 5: phonics, reading, maths, Kannada, Hindi, games and creative play. Everything runs on the phone with no account. Pictures are emoji and every sound is spoken by the phone's text-to-speech voice or made in code, so the app has no image or audio files. It carries its own fonts (Baloo 2, Baloo Tamma 2 and Noto Sans for Kannada and Hindi), so Kannada and Hindi show correctly even on phones without those fonts. It runs on Android 8 and newer, including Android 12.

ThinkPhonics is the one app for this project. The games from the former **Kids Learn** app (KidsLearnApp) are merged into it, so there is a single app, a single APK and a single version number.

## What's inside

- **Daily practice:** today's date and day in English, Kannada and Hindi; days of the week, months (calendar and Indian months) and numbers 1 to 100 in all three languages with sound (tables of 20, counting in tens, and quizzes for 1–20, 21–50 and 1–100); and an 8-question practice that changes every day and keeps a streak.
- **Learn to read:** Phonics steps (13 steps, from s a t p i n to wh ph ew oe au ey), CVC games (sound mixer, sound it out, balloon pop, middle vowel, word builder, word family wheel, short-vowel stories), Word play (sound pop, sound bingo, big & small letters, ABC order, sorting games, capital letters & full stops, word endings), phonics videos, Speak & Lips, Write & Say, Handwriting, sentences, read-along and sight words.
- **Handwriting (copywriting and correction):** letters, words and sentences in English, Kannada and Hindi on ruled copy-book lines. Children trace faint letters or copy on empty lines; "Check" gives a grade, draws the correct shape in red over their writing, circles weak letters and gives tips on size, sitting on the line, slant, spacing and the Hindi top line (शिरोरेखा). Sentences are written word by word.
- **Words:** 2-letter words, word bank (now with sea animals, sports, music, toys, kitchen, space, health habits, festivals and tools), tenses, match the following, and Spelling & typing (Spelling Bee, Typing Fun).
- **Maths:** times tables, sums, Tell the time (read and set an analogue clock), Money in rupees (count coins and notes, pay at a shop), and Maths games (frog hops on a number line, fruit arrays for times, sharing sweets for dividing, make 10).
- **Discover:** Fact explorer (animals, space, body, plants, India, Earth & weather, with quizzes), Word search, and Think & reason (Connections, Guess my rule, Twenty questions, Detective, Hidden ships, Mini Sudoku, Peg solitaire, Fact or opinion, What if?, Twist tic-tac-toe, 2048, Flags, Mix & make).
- **Brain & talk:** Memory gym (What's missing?, Simon says, Number span, Spot the places, Shopping list, What changed?), Puzzle box (slide puzzles 3×3 and 4×4, Tower of Hanoi, Lights out, Maze), Robo friend (a robot to chat with by voice or typing: maths, spelling, words in Kannada and Hindi, jokes, riddles, quizzes and stories), Ask Gyan (questions and answers on science, nature, India, the body and more),, Talking cat (Mimi repeats what you say in a funny voice; pet, feed and play with her), and Speak & translate (talk or type in one of 19 languages and see and hear it in another; speech uses the phone's Google speech service, translation uses a Google Cloud key set in the Parents area, otherwise it hands the text to Google Translate).
- **Play & make:** Games corner (Math Hero, Block Fit, Shape Puzzles, Little Chef, Feed the Monster, Memory Match, Pretend Town, Explore Science, Riddles & Jokes, Move Break), Music studio (piano with Sa Re Ga Ma, beat maker, learn a song), Code the robot (arrow blocks and repeats), Glow doodle (neon drawing with mirror and replay), Blockhaven Mini, Blockhaven 3D (the phone version of the BlockHaven PC game: a 3D block world with creative and survival modes, crafting, day and night, and saved worlds), Bike race (side-view motocross on 4 tracks against 3 riders, with flips and coins), Turbo Circuit Mini (the phone version of the TurboCircuit PC game: same 6 cars and 5 tracks, 3D chase camera or map view, 6-car races, a garage with engine, turbo, gearbox, tyres, brakes and nitro upgrades, and engine sounds), and more.
- **Yoga:** Yoga stories (6 adventures told pose by pose), Sing & move (6 movement songs including a kids' Surya Namaskar, plus 5/10/15-minute playlists), Animal yoga (Easy/Medium/Hard), Yoga power workouts, a Pose library of 40 poses rated ★1–5 with Sanskrit names that unlocks as children try more, partner poses, Yoga games (dice, pose freeze, Simon says, balance timer, breathing buddy, guess the pose) and badges. Background music: calm flute, bells or a drum beat.
- **Kannada & Hindi:** letters, gunitakshara / barakhadi, 19 vocabulary themes (new: feelings, weather, birds, festivals, kitchen), everyday sentences and games. If the phone has no Kannada or Hindi voice, the app offers to install one.
- **Look:** a rounded, child-friendly font and glassy see-through menus on a soft colourful background (real blur on Android 12 and newer, a lighter glass on older phones). Both can be turned off in the Parents area.
- **Grown-ups (PIN):** the Parents area (class, daily time limit, game rules, voices, look & fonts, translation key, scores and backup; "Forgot PIN?" resets the PIN with the phone's screen lock or a recovery code) and two grown-ups' apps that open only after the parent PIN:
  - **Expense Tracker:** the household expense book (entries, list, reports and sharing), protected by the parent PIN. It closes whenever it is left, so it needs the PIN again next time.
  - **Interview Desk:** timed multiple-choice job interviews. Results stay on the phone; an admin panel with its own password lists candidates, answers and decisions, and exports CSV.

Robo friend and Ask Gyan work offline. Their answers come from a knowledge list built into the app, and talking uses the phone's own speech recognition; they are not an online AI model. Only Speak & translate needs the internet.

## How the merged games work

The Kids Learn games are web pages in `app/assets/www`. ThinkPhonics opens one game at a time in a built-in web view (`WebGames.java`) and stays in charge: the game uses ThinkPhonics's voice, class and stars, the parents' time limit applies, and the game's back button returns to the ThinkPhonics menu. The pages can still be opened in a desktop browser for testing (`app/assets/www/index.html`).

## Build (Windows)

The build script uses the JDK and Android SDK in `D:\games\android-tools` and does not need Gradle:

```powershell
.\build.ps1                          # app is called "ThinkPhonics" on the phone
.\build.ps1 -AppName "Chintu Learns"  # any name you like under the icon
.\build.ps1 -Version 1.7 -Code 8      # next release: raise both so phones see it as newer
```

The signed APK is written to `dist\ThinkPhonics.apk`. On the first build a signing key is created in `keystore\`. Keep that folder safe and out of git, because later builds must use the same key to install as updates.
