# Kids Learn (Android)

An offline learning app for Class 1 to 5 children.

- **Phonics video lessons**: animated letter-by-letter lessons for 2, 3, 4 and 5 letter words, with a talking face.
- **Speak & Lips**: shows the mouth shape for every sound, listens to the child, optional front-camera mirror.
- **Write & Say**: finger-writing pad for letters, numbers, words, Kannada and Hindi with automatic checking, plus voice recording and playback.
- **Make Sentences**: build jumbled sentences, a silly sentence maker, and write-your-own.
- **Quiz Time**: Maths, English, EVS, General Knowledge, Animals, Plants, Phonics, Kannada, Hindi. Optional online questions.
- **Kannada & Hindi**: letters, words and numbers with audio.
- **Games**: Math Hero (maths battles), Block Fit (block puzzle), Shape Puzzles (match shapes, finish patterns), Little Chef (read the order and cook), Block World (build with blocks), Feed the Monster (letter sounds and reading), Robot Path (coding puzzles), Memory Match, Pretend Town (sticker scenes), Explore Science (body, space, plants, water cycle).
- **Spelling & Typing**: Word Bank with 300+ picture words in 16 groups plus opposites, Spelling Bee (hear & spell, missing letter, unscramble), Typing Fun (lessons, balloon pop, word race).
- **Fun Corner**: Draw & Colour (colouring pages, fill, stamps, save picture), Music Maker (piano with Sa Re Ga Ma and songs to learn), Riddles & Jokes, Move Break (exercise breaks).
- **Parents (PIN)**: daily time limit, time spent on videos / audio / quiz / games, 7-day history, scores, own YouTube links, backup export and import.

Everything is stored on the device. The app needs no account and no internet (online quiz and YouTube links are optional extras).

## Build the APK on your computer (VS Code)

### 1. Install once
- **JDK 17** (for example Eclipse Temurin 17). Check with `java -version`.
- **Android SDK**. The easiest way is to install Android Studio once and let it download the SDK; you can keep using VS Code afterwards.
  Without Android Studio, install the "command line tools" and run:
  `sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"`
- Optional VS Code extensions: "Extension Pack for Java" and "Gradle for Java".

### 2. Tell the build where the SDK is
Create a file `KidsLearnApp/local.properties` with one line (use your own path):

- Windows: `sdk.dir=C\:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk`
- Mac: `sdk.dir=/Users/YOUR_NAME/Library/Android/sdk`
- Linux: `sdk.dir=/home/YOUR_NAME/Android/Sdk`

(Setting the `ANDROID_HOME` environment variable to the same folder also works.)

### 3. Build
Open the `KidsLearnApp` folder in VS Code, open a terminal (Ctrl + `) and run:

- Windows: `gradlew.bat assembleDebug`
- Mac / Linux: `./gradlew assembleDebug`

The first build downloads Gradle and the Android plugin, so it needs internet and takes a few minutes.

The APK is created at `KidsLearnApp/app/build/outputs/apk/debug/app-debug.apk`.
Copy it to the phone and open it to install (allow "Install unknown apps" when asked).
With the phone connected by USB and USB debugging on, `adb install -r app/build/outputs/apk/debug/app-debug.apk` installs it directly.

### Try the screens in a browser
Open `app/src/main/assets/www/index.html` in Chrome to test the app without building. Voice and recording use the browser's own features there.
