/* Extra learning content: more phonics words, vocabulary bank, games and fun-corner data. */
(function () {
  'use strict';

  /* ---- more phonics words: word|emoji|class|sentence ---- */
  var more = [
    'be|🐝|2|Be kind to everyone.', 'to|➡️|1|I walk to school.', 'hi|👋|1|Say hi to your teacher.', 'of|🍰|2|I want a piece of cake.',
    'or|❓|2|Do you want tea or milk?', 'oh|😮|1|Oh, what a big cake!', 'ok|👌|1|I am ok now.', 'as|🐭|3|Be as quiet as a mouse.',
    'bag|🎒|1|I put my book in my bag.', 'car|🚗|1|We go in a car.', 'fan|🌀|1|The fan goes round and round.', 'kid|🧒|1|The kid is playing.',
    'leg|🦵|1|I hop on one leg.', 'mud|🟫|1|The pig plays in the mud.', 'net|🥅|1|The ball is in the net.', 'nut|🥜|1|The squirrel eats a nut.',
    'pan|🍳|1|Mom cooks in a pan.', 'pot|🍲|1|The soup is in the pot.', 'rat|🐀|1|The rat ran fast.', 'red|🔴|1|My ball is red.',
    'six|6️⃣|1|I am six years old.', 'ten|🔟|1|I have ten fingers.', 'tap|🚰|1|Turn off the tap.', 'tub|🛁|1|The baby sits in the tub.',
    'van|🚐|1|The van is white.', 'web|🕸️|1|A spider makes a web.', 'zoo|🦓|1|We saw a zebra at the zoo.', 'arm|💪|1|I raise my arm.',
    'ear|👂|1|I hear with my ear.', 'eye|👁️|1|I wink one eye.', 'ice|🧊|2|Ice is very cold.', 'ink|🖋️|2|The pen has blue ink.',
    'sea|🌊|2|The sea is big and blue.', 'sky|🌤️|2|Birds fly in the sky.', 'pie|🥧|2|I ate a slice of pie.', 'tea|🍵|2|Grandpa drinks hot tea.',
    'run|🏃|1|I can run fast.', 'hug|🤗|1|Give me a big hug.', 'dig|⛏️|2|Dogs like to dig.', 'sad|😞|1|I feel sad when I am alone.',
    'mop|🧹|2|Mom cleans the floor with a mop.', 'bun|🍞|1|I eat a soft bun.', 'wet|💦|1|My shoes are wet.', 'hot|🔥|1|The tea is hot.', 'fun|🎉|1|Playing is fun.',
    'bear|🐻|1|The bear likes honey.', 'coat|🧥|2|Wear your coat in winter.', 'corn|🌽|2|I like sweet corn.', 'crab|🦀|2|A crab walks sideways.',
    'door|🚪|2|Please shut the door.', 'drop|💧|2|A drop of rain fell.', 'flag|🚩|2|Our flag has three colours.', 'gift|🎁|1|I got a gift on my birthday.',
    'goat|🐐|2|The goat eats grass.', 'hand|✋|1|Wash your hands.', 'kite|🪁|2|I fly my kite.', 'king|🤴|2|The king sits on a throne.',
    'lamb|🐑|2|The lamb is soft and white.', 'lock|🔒|2|Lock the door at night.', 'nose|👃|1|I smell with my nose.', 'park|🏞️|1|We play in the park.',
    'pear|🍐|2|The pear is sweet.', 'rose|🌹|2|The rose is red.', 'ring|💍|1|She has a gold ring.', 'sand|🏖️|1|I make a sand castle.',
    'seed|🌱|2|A seed grows into a plant.', 'shoe|👟|2|Tie your shoe.', 'sock|🧦|1|I have one red sock.', 'tent|⛺|1|We sleep in a tent.',
    'wolf|🐺|2|The wolf howls at night.', 'wind|🌬️|2|The wind is strong.', 'bath|🛁|2|I take a bath every day.', 'jump|🤸|1|I can jump high.',
    'swim|🏊|1|Fish can swim.', 'sing|🎤|1|I like to sing.', 'play|⚽|1|Let us play ball.', 'rice|🍚|2|We eat rice and dal.',
    'soap|🧼|2|Wash with soap.', 'fork|🍴|2|Eat with a fork.', 'gold|🥇|3|The medal is gold.', 'food|🍱|2|Healthy food makes us strong.',
    'hill|⛰️|2|We climbed a hill.', 'farm|🚜|2|The farmer works on his farm.',
    'brush|🖌️|3|I paint with a brush.', 'candy|🍬|2|Too much candy is bad for teeth.', 'crown|👑|2|The king wears a crown.', 'dance|💃|2|We dance to music.',
    'eagle|🦅|3|The eagle flies high.', 'horse|🐴|2|The horse runs fast.', 'juice|🧃|2|I drink orange juice.', 'koala|🐨|3|A koala sleeps in a tree.',
    'mango|🥭|2|Mango is my favourite fruit.', 'money|💰|3|Save your money.', 'music|🎵|3|I love music.', 'ocean|🌊|3|Whales live in the ocean.',
    'onion|🧅|3|Onions can make you cry.', 'panda|🐼|2|The panda eats bamboo.', 'pizza|🍕|2|We share a pizza.', 'plate|🍽️|3|Put the food on a plate.',
    'river|🏞️|3|The river flows to the sea.', 'shirt|👕|2|My shirt is blue.', 'sleep|😴|2|I sleep at night.', 'spoon|🥄|2|Eat soup with a spoon.',
    'storm|⛈️|3|There is a storm today.', 'teeth|🦷|3|Brush your teeth twice a day.', 'truck|🚚|2|The truck is very big.', 'whale|🐳|3|The whale is huge.',
    'zebra|🦓|2|A zebra has black and white stripes.', 'heart|❤️|3|My heart beats fast when I run.', 'honey|🍯|3|Bees make honey.', 'lunch|🍱|3|We eat lunch at school.',
    'paint|🎨|3|I paint a picture.', 'peach|🍑|3|The peach is soft.', 'shell|🐚|3|I found a shell on the beach.', 'snail|🐌|3|The snail moves slowly.',
    'tulip|🌷|4|A tulip is a flower.', 'watch|⌚|3|My watch shows the time.', 'happy|😀|2|I am happy today.', 'sunny|☀️|2|It is a sunny day.'
  ];
  more.forEach(function (line) {
    var p = line.split('|'), w = p[0];
    if (DATA.words[w.length] && !DATA.words[w.length].some(function (x) { return x[0] === w; })) DATA.words[w.length].push([w, p[1], +p[2], p[3]]);
  });

  /* ---- vocabulary bank: "emoji word" separated by ; ---- */
  var V = [
    ['fruits', '🍎', 'Fruits', '🍎 apple;🍌 banana;🥭 mango;🍇 grapes;🍊 orange;🍍 pineapple;🍉 watermelon;🍓 strawberry;🍒 cherry;🍋 lemon;🍐 pear;🍑 peach;🥥 coconut;🥝 kiwi;🍈 melon;🫐 blueberry'],
    ['veg', '🥕', 'Vegetables', '🥕 carrot;🥔 potato;🍅 tomato;🧅 onion;🧄 garlic;🌽 corn;🥦 broccoli;🥒 cucumber;🍆 brinjal;🌶️ chilli;🍄 mushroom;🫑 capsicum;🍠 sweet potato;🥬 cabbage;🎃 pumpkin;🥜 peanut'],
    ['animals', '🦁', 'Animals', '🦁 lion;🐯 tiger;🐘 elephant;🦒 giraffe;🦓 zebra;🐒 monkey;🐻 bear;🐰 rabbit;🐴 horse;🐫 camel;🦌 deer;🦘 kangaroo;🐼 panda;🦊 fox;🐺 wolf;🐿️ squirrel;🦛 hippo;🦏 rhino;🐐 goat;🐷 pig;🐄 cow;🐶 dog;🐱 cat;🐭 mouse;🐍 snake;🦔 hedgehog'],
    ['birds', '🦜', 'Birds & Sea', '🦜 parrot;🦚 peacock;🦉 owl;🦅 eagle;🦆 duck;🐧 penguin;🐔 hen;🦢 swan;🦩 flamingo;🐦 sparrow;🐟 fish;🐳 whale;🐬 dolphin;🦈 shark;🐙 octopus;🦀 crab;🐢 turtle;🐸 frog;🦞 lobster;🐚 shell'],
    ['bugs', '🦋', 'Insects', '🐜 ant;🐝 bee;🦋 butterfly;🐞 ladybird;🕷️ spider;🐌 snail;🐛 caterpillar;🦟 mosquito;🦗 cricket;🪲 beetle'],
    ['body', '✋', 'My Body', '👁️ eye;👂 ear;👃 nose;👄 mouth;👅 tongue;🦷 tooth;✋ hand;🦶 foot;🦵 leg;💪 arm;🧠 brain;❤️ heart;🦴 bone;💇 hair;👍 thumb;👣 footprint'],
    ['colours', '🌈', 'Colours', '🔴 red;🔵 blue;🟢 green;🟡 yellow;🟠 orange;🟣 purple;🟤 brown;⚫ black;⚪ white;💗 pink;🌫️ grey;🥇 gold'],
    ['people', '👪', 'Family & Jobs', '👩 mother;👨 father;👶 baby;👦 brother;👧 sister;👵 grandmother;👴 grandfather;👪 family;🧑‍🏫 teacher;🧑‍⚕️ doctor;🧑‍🌾 farmer;🧑‍🍳 cook;👮 police;🧑‍✈️ pilot;🧑‍🚒 firefighter;🧑‍🚀 astronaut;🧑‍🔧 mechanic;💂 guard'],
    ['clothes', '👕', 'Clothes', '👕 shirt;👗 dress;🧢 cap;👟 shoes;🧦 socks;🧤 gloves;🧣 scarf;🧥 coat;👖 jeans;👒 hat;🥻 sari;👓 glasses;🩳 shorts;👜 handbag;🎒 bag'],
    ['transport', '🚗', 'Transport', '🚗 car;🚌 bus;🚆 train;🚲 bicycle;⛵ boat;🚢 ship;✈️ aeroplane;🚁 helicopter;🚀 rocket;🚚 truck;🚜 tractor;🛺 auto rickshaw;🛵 scooter;🚑 ambulance;🚒 fire engine;🚓 police car;🚇 metro;🛶 canoe'],
    ['home', '🏠', 'Home', '🏠 house;🚪 door;🛏️ bed;🪑 chair;🕰️ clock;💡 bulb;🔑 key;☕ cup;🍽️ plate;🥄 spoon;🧹 broom;🧼 soap;☂️ umbrella;📺 television;🛋️ sofa;🧸 teddy;🔦 torch;🧺 basket'],
    ['school', '🏫', 'School', '📖 book;✏️ pencil;🖊️ pen;🎒 bag;✂️ scissors;📏 ruler;🖍️ crayon;🎨 paint;💻 computer;🌍 globe;📓 notebook;🧮 abacus;📐 set square;🔔 bell;🏫 school;🖇️ clip'],
    ['nature', '🌳', 'Nature & Weather', '☀️ sun;🌙 moon;⭐ star;☁️ cloud;🌧️ rain;🌈 rainbow;❄️ snow;🌬️ wind;⚡ lightning;🌳 tree;🌸 flower;🍃 leaf;⛰️ mountain;🏞️ river;🌊 sea;🔥 fire;🌋 volcano;🏜️ desert;🏝️ island;🌵 cactus'],
    ['food', '🍚', 'Food', '🍚 rice;🍞 bread;🥛 milk;🥚 egg;🧀 cheese;🎂 cake;🍪 biscuit;🍦 ice cream;🍯 honey;🧃 juice;🍛 curry;🍕 pizza;🥣 soup;🧂 salt;💧 water;🍵 tea;🍿 popcorn;🥞 dosa;🫓 roti'],
    ['actions', '🏃', 'Action Words', '🏃 run;🤸 jump;🏊 swim;💃 dance;🎤 sing;📖 read;✍️ write;😴 sleep;🍽️ eat;👏 clap;👋 wave;🍳 cook;😂 laugh;😢 cry;🧗 climb;🚴 ride;⚽ kick;🤔 think;🚶 walk;🎨 draw'],
    ['feelings', '😀', 'Feelings', '😀 happy;😢 sad;😠 angry;😨 scared;😲 surprised;😴 sleepy;🤒 sick;😊 shy;😎 proud;🤪 silly;😌 calm;🤩 excited;😐 bored;🥰 loving;😋 hungry;🥵 hot']
  ];
  DATA.vocab = V.map(function (c) {
    return { id: c[0], icon: c[1], name: c[2], words: c[3].split(';').map(function (x) { var i = x.indexOf(' '); return [x.slice(0, i), x.slice(i + 1)]; }) };
  });
  /* [word, emoji, opposite, emoji] */
  DATA.opposites = [
    ['big', '🐘', 'small', '🐭'], ['hot', '🔥', 'cold', '🧊'], ['up', '⬆️', 'down', '⬇️'], ['fast', '🐆', 'slow', '🐢'],
    ['happy', '😀', 'sad', '😢'], ['day', '🌞', 'night', '🌙'], ['open', '📖', 'closed', '📕'], ['tall', '🦒', 'short', '🐧'],
    ['full', '🥛', 'empty', '🥃'], ['old', '👴', 'young', '👶'], ['wet', '💦', 'dry', '🏜️'], ['heavy', '🏋️', 'light', '🪶'],
    ['in', '📥', 'out', '📤'], ['loud', '📢', 'quiet', '🤫'], ['clean', '🧼', 'dirty', '🐷'], ['push', '👉', 'pull', '👈'],
    ['hard', '🪨', 'soft', '🧸'], ['thick', '📚', 'thin', '📄'], ['give', '🎁', 'take', '🤲'], ['near', '🏠', 'far', '🏔️'],
    ['start', '🏁', 'finish', '🏆'], ['sweet', '🍬', 'sour', '🍋'], ['strong', '💪', 'weak', '🥀'], ['awake', '😃', 'asleep', '😴']
  ];

  /* ---- more Kannada & Hindi words: [emoji, English, Hindi, Hindi sound, Kannada, Kannada sound] ---- */
  [
    ['🦁', 'Lion', 'शेर', 'sher', 'ಸಿಂಹ', 'simha'], ['🐯', 'Tiger', 'बाघ', 'baagh', 'ಹುಲಿ', 'huli'], ['🐒', 'Monkey', 'बंदर', 'bandar', 'ಕೋತಿ', 'koti'],
    ['🐴', 'Horse', 'घोड़ा', 'ghoda', 'ಕುದುರೆ', 'kudure'], ['🐍', 'Snake', 'साँप', 'saanp', 'ಹಾವು', 'haavu'], ['🐔', 'Hen', 'मुर्गी', 'murgi', 'ಕೋಳಿ', 'koli'],
    ['🐜', 'Ant', 'चींटी', 'cheenti', 'ಇರುವೆ', 'iruve'], ['🦋', 'Butterfly', 'तितली', 'titli', 'ಚಿಟ್ಟೆ', 'chitte'], ['🍚', 'Rice', 'चावल', 'chaawal', 'ಅನ್ನ', 'anna'],
    ['🥚', 'Egg', 'अंडा', 'anda', 'ಮೊಟ್ಟೆ', 'motte'], ['🥥', 'Coconut', 'नारियल', 'naariyal', 'ತೆಂಗಿನಕಾಯಿ', 'tenginakaayi'], ['🧅', 'Onion', 'प्याज़', 'pyaaz', 'ಈರುಳ್ಳಿ', 'eerulli'],
    ['🧂', 'Salt', 'नमक', 'namak', 'ಉಪ್ಪು', 'uppu'], ['🍬', 'Sugar', 'चीनी', 'cheeni', 'ಸಕ್ಕರೆ', 'sakkare'], ['🍽️', 'Food', 'खाना', 'khaana', 'ಊಟ', 'oota'],
    ['👃', 'Nose', 'नाक', 'naak', 'ಮೂಗು', 'moogu'], ['👂', 'Ear', 'कान', 'kaan', 'ಕಿವಿ', 'kivi'], ['👄', 'Mouth', 'मुँह', 'munh', 'ಬಾಯಿ', 'baayi'],
    ['🦵', 'Leg', 'पैर', 'pair', 'ಕಾಲು', 'kaalu'], ['🙆', 'Head', 'सिर', 'sir', 'ತಲೆ', 'tale'], ['🔴', 'Red', 'लाल', 'laal', 'ಕೆಂಪು', 'kempu'],
    ['🟢', 'Green', 'हरा', 'hara', 'ಹಸಿರು', 'hasiru'], ['🔵', 'Blue', 'नीला', 'neela', 'ನೀಲಿ', 'neeli'], ['🟡', 'Yellow', 'पीला', 'peela', 'ಹಳದಿ', 'haladi'],
    ['⚪', 'White', 'सफ़ेद', 'safed', 'ಬಿಳಿ', 'bili'], ['⚫', 'Black', 'काला', 'kaala', 'ಕಪ್ಪು', 'kappu'], ['👵', 'Grandmother', 'दादी', 'daadi', 'ಅಜ್ಜಿ', 'ajji'],
    ['👴', 'Grandfather', 'दादा', 'daada', 'ಅಜ್ಜ', 'ajja'], ['👦', 'Boy', 'लड़का', 'ladka', 'ಹುಡುಗ', 'huduga'], ['👧', 'Girl', 'लड़की', 'ladki', 'ಹುಡುಗಿ', 'hudugi'],
    ['🧑‍🤝‍🧑', 'Friend', 'दोस्त', 'dost', 'ಸ್ನೇಹಿತ', 'snehita'], ['🧑‍🏫', 'Teacher', 'शिक्षक', 'shikshak', 'ಶಿಕ್ಷಕ', 'shikshaka'], ['🔥', 'Fire', 'आग', 'aag', 'ಬೆಂಕಿ', 'benki'],
    ['🌌', 'Sky', 'आसमान', 'aasmaan', 'ಆಕಾಶ', 'aakaasha'], ['🚪', 'Door', 'दरवाज़ा', 'darwaaza', 'ಬಾಗಿಲು', 'baagilu']
  ].forEach(function (w) { DATA.langWords.push(w); });

  /* ---- Explore science (cards with a fact and a quiz question) ---- */
  DATA.explore = [
    { id: 'body', name: 'My Body', icon: '🧍', items: [
      ['🧠', 'Brain', 'Your brain is the boss of your body. It helps you think, remember and feel.', 'Which part helps you think?'],
      ['❤️', 'Heart', 'Your heart is a strong muscle. It pumps blood all around your body, day and night.', 'Which part pumps blood?'],
      ['🫁', 'Lungs', 'Your two lungs fill with air when you breathe in. They take oxygen into your body.', 'Which parts help you breathe?'],
      ['🍽️', 'Stomach', 'Your stomach mixes and breaks down the food you eat so your body can use it.', 'Where does food go to be broken down?'],
      ['🦴', 'Bones', 'A grown-up has 206 bones. Bones hold you up and protect your insides.', 'What holds your body up?'],
      ['💪', 'Muscles', 'Muscles pull on your bones so you can walk, run, jump and smile.', 'What helps you move?'],
      ['👁️', 'Eyes', 'Your eyes see colours, shapes and light. Blink to keep them clean!', 'What do you see with?'],
      ['🦷', 'Teeth', 'Teeth cut and chew your food. Brush them twice a day.', 'What chews your food?'],
      ['✋', 'Skin', 'Skin is the biggest part of your body. It covers and protects you.', 'What covers your whole body?'],
      ['👂', 'Ears', 'Your ears hear sounds. They also help you keep your balance.', 'What do you hear with?']] },
    { id: 'space', name: 'Space', icon: '🚀', items: [
      ['☀️', 'Sun', 'The Sun is a star. It gives the Earth light and heat.', 'Which star gives us light and heat?'],
      ['⚫', 'Mercury', 'Mercury is the smallest planet and the closest one to the Sun.', 'Which planet is closest to the Sun?'],
      ['🟡', 'Venus', 'Venus is the hottest planet. Thick clouds trap its heat.', 'Which is the hottest planet?'],
      ['🌍', 'Earth', 'Earth is our home. It is the only planet we know that has life.', 'Which planet do we live on?'],
      ['🔴', 'Mars', 'Mars is called the Red Planet because of its rusty red dust.', 'Which is the Red Planet?'],
      ['🟠', 'Jupiter', 'Jupiter is the biggest planet. It has a giant storm called the Great Red Spot.', 'Which is the biggest planet?'],
      ['🪐', 'Saturn', 'Saturn has beautiful rings made of ice and rock.', 'Which planet has big bright rings?'],
      ['🔵', 'Neptune', 'Neptune is the planet farthest from the Sun. It is very cold and windy.', 'Which planet is farthest from the Sun?'],
      ['🌙', 'Moon', 'The Moon goes around the Earth. People first walked on it in 1969.', 'What goes around the Earth at night in the sky?']] },
    { id: 'plants', name: 'Plant Life', icon: '🌱', items: [
      ['🌰', 'Seed', 'A plant starts as a seed. Inside it is a tiny baby plant.', 'What does a plant start as?'],
      ['🌱', 'Sprout', 'With water and warmth the seed opens and a little sprout pushes up.', 'What comes out of a seed first?'],
      ['🌿', 'Roots and stem', 'Roots drink water from the soil. The stem carries it up to the leaves.', 'Which part carries water up?'],
      ['🍃', 'Leaves', 'Leaves use sunlight, air and water to make food for the plant.', 'Which part makes food for the plant?'],
      ['🌸', 'Flower', 'Flowers attract bees and butterflies, which help make new seeds.', 'Which part attracts bees?'],
      ['🍎', 'Fruit', 'A fruit grows from the flower and keeps the new seeds safe inside.', 'Which part keeps the seeds inside?']] },
    { id: 'water', name: 'Water Cycle', icon: '💧', items: [
      ['☀️', 'Evaporation', 'The Sun heats water in seas and rivers. It turns into invisible vapour and rises.', 'What is it called when water turns into vapour?'],
      ['☁️', 'Condensation', 'High in the sky the vapour cools and makes tiny drops. They join to make clouds.', 'How are clouds made?'],
      ['🌧️', 'Rain', 'When the drops in the clouds get heavy, they fall as rain, hail or snow.', 'What falls from heavy clouds?'],
      ['🌊', 'Collection', 'Rain flows into rivers, lakes and the sea. Then the cycle starts again!', 'Where does rain water collect?']] }
  ];

  DATA.riddles = [
    ['What has hands but cannot clap?', 'A clock 🕰️'], ['What gets wetter the more it dries?', 'A towel 🧻'],
    ['What has keys but cannot open locks?', 'A piano 🎹'], ['What has legs but cannot walk?', 'A table'],
    ['What goes up but never comes down?', 'Your age 🎂'], ['What has a neck but no head?', 'A bottle 🍾'],
    ['What can you catch but not throw?', 'A cold 🤧'], ['What has many teeth but cannot bite?', 'A comb'],
    ['I am full of holes but I can still hold water. What am I?', 'A sponge 🧽'], ['What has one eye but cannot see?', 'A needle 🪡'],
    ['What runs but never walks?', 'A river 🏞️'], ['What can fill a room but takes up no space?', 'Light 💡'],
    ['What belongs to you, but other people use it more than you?', 'Your name'], ['Which is heavier: a kilo of cotton or a kilo of iron?', 'Both weigh the same! ⚖️'],
    ['What has a thumb and four fingers but is not alive?', 'A glove 🧤'], ['What has words but never speaks?', 'A book 📖'],
    ['What has a bark but no bite?', 'A tree 🌳'], ['What month has 28 days?', 'All of them! 📅'],
    ['What comes down but never goes up?', 'Rain 🌧️'], ['What is full of stars but is not the sky?', 'Your sticker book ⭐']
  ];
  DATA.jokes = [
    ['Why did the student eat his homework?', 'Because the teacher said it was a piece of cake! 🍰'], ['What do you call a sleeping dinosaur?', 'A dino-snore! 🦖'],
    ['Why are fish so clever?', 'Because they live in schools! 🐟'], ['What do you call a bear with no teeth?', 'A gummy bear! 🐻'],
    ['Why did the cookie go to the doctor?', 'Because it felt crummy! 🍪'], ['Why can\'t a bicycle stand up on its own?', 'Because it is two tired! 🚲'],
    ['What did one plate say to the other plate?', 'Lunch is on me! 🍽️'], ['Why did the banana go to the doctor?', 'It was not peeling well! 🍌'],
    ['Why is 6 afraid of 7?', 'Because 7, 8 (ate), 9! 🔢'], ['What is a cat\'s favourite colour?', 'Purr-ple! 🐱'],
    ['How do bees get to school?', 'On the school buzz! 🐝'], ['What do you call a dog that does magic?', 'A labracadabrador! 🐶'],
    ['Why did the math book look so sad?', 'Because it had too many problems! 📘'], ['What do you call a fish with no eyes?', 'A fsh! 🐠'],
    ['Why did the teddy bear say no to dessert?', 'Because it was already stuffed! 🧸'], ['What do clouds wear?', 'Thunderwear! ⛈️']
  ];
  DATA.moves = [
    ['🐸', 'Jump like a frog 10 times!'], ['🦒', 'Stretch up tall like a giraffe and count to 10.'], ['🦩', 'Stand on one leg like a flamingo. Count to 10!'],
    ['🙆', 'Touch your toes, then reach for the sky. Do it 5 times.'], ['🐧', 'Waddle like a penguin across the room.'], ['🐦', 'Flap your arms like a bird 20 times.'],
    ['🥁', 'March on the spot and count to 20.'], ['🌀', 'Spin around slowly 3 times. Then stand still like a statue!'], ['🦁', 'Roar like a lion 3 times!'],
    ['⭐', 'Do 5 star jumps!'], ['🐍', 'Wiggle like a snake from head to toe.'], ['🪜', 'Pretend to climb a tall ladder.'],
    ['🎈', 'Take 3 big balloon breaths: in through your nose, out through your mouth.'], ['🐒', 'Swing your arms like a monkey 10 times.'],
    ['🏇', 'Gallop like a horse around the room.'], ['🦀', 'Walk sideways like a crab.'], ['🐻', 'Walk like a bear on your hands and feet.'], ['🤖', 'Move like a robot for 10 seconds.']
  ];

  /* Melodies (traditional, notes only). Notes C D E F G A B c, '|' is a short rest. */
  DATA.songs = [
    ['⭐', 'Twinkle Twinkle', 'C C G G A A G | F F E E D D C | G G F F E E D | G G F F E E D | C C G G A A G | F F E E D D C'],
    ['🐑', 'Mary Had a Little Lamb', 'E D C D E E E | D D D | E G G | E D C D E E E | E D D E D C'],
    ['🔔', 'Jingle Bells', 'E E E | E E E | E G C D E | F F F F | F E E E | E D D E D | G'],
    ['🚜', 'Old MacDonald', 'G G G D E E D | B B A A G | D G G G D E E D | B B A A G'],
    ['🎶', 'Do Re Mi', 'C D E F G A B c | c B A G F E D C']
  ];

  /* Robot Path levels. S start, G goal, # wall, * gem */
  DATA.robotLevels = [
    ['S..G'],
    ['S.#', '..#', '#.G'],
    ['S...', '###.', 'G...'],
    ['S..#G', '##.#.', '.....'],
    ['S#...', '.#.#.', '.#.#.', '...#G'],
    ['S.*..', '.###.', '.#G#.', '.#.#.', '.....'],
    ['..*.G', '.###.', '.#S#.', '.#.#.', '.....'],
    ['S.#.*', '..#..', '#...#', '*.#..', '..#.G'],
    ['S...#G', '###.#.', '*...#.', '.####.', '......'],
    ['G.#...', '*.#.#.', '..#.#.', '.##.#.', '....#S', '*#....'],
    ['S.....', '#####.', '*.....', '.#####', '......', '#####G'],
    ['*..#..G', '.#.#.#.', '.#...#.', '.#####.', '...S...']
  ];
})();
