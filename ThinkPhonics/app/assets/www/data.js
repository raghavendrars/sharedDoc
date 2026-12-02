/* Learning content for Kids Learn. Plain data, no logic. */
var DATA = {};

/* [word, emoji, minimum class, example sentence] */
DATA.words = {
  2: [
    ["at", "📍", 1, "Look at me."], ["in", "📥", 1, "The toy is in the box."],
    ["on", "🔛", 1, "The cup is on the table."], ["up", "⬆️", 1, "The balloon goes up."],
    ["it", "👉", 1, "I like it."], ["am", "🙋", 1, "I am happy."],
    ["an", "🍎", 1, "I ate an apple."], ["go", "🚦", 1, "Let us go."],
    ["we", "👫", 1, "We play together."], ["me", "🙂", 1, "Come with me."],
    ["my", "🎒", 1, "This is my bag."], ["no", "🚫", 1, "No, thank you."],
    ["so", "😊", 1, "I am so glad."], ["he", "👦", 1, "He is my friend."],
    ["is", "✅", 1, "The sky is blue."], ["us", "👪", 1, "Play with us."],
    ["ox", "🐂", 1, "The ox is strong."], ["if", "🤔", 2, "Call me if you need help."],
    ["do", "💪", 2, "I do my homework."], ["by", "🚌", 2, "I go by bus."]
  ],
  3: [
    ["cat", "🐱", 1, "The cat is soft."], ["dog", "🐶", 1, "The dog can run."],
    ["sun", "☀️", 1, "The sun is hot."], ["hat", "🎩", 1, "I have a red hat."],
    ["pen", "🖊️", 1, "I write with a pen."], ["bus", "🚌", 1, "The bus is big."],
    ["cup", "☕", 1, "The cup is full."], ["bed", "🛏️", 1, "I sleep in my bed."],
    ["pig", "🐷", 1, "The pig is pink."], ["fox", "🦊", 1, "The fox is quick."],
    ["box", "📦", 1, "Open the box."], ["hen", "🐔", 1, "The hen lays eggs."],
    ["map", "🗺️", 1, "Look at the map."], ["jam", "🍓", 1, "I like jam on bread."],
    ["bat", "🦇", 1, "A bat flies at night."], ["ant", "🐜", 1, "The ant is tiny."],
    ["egg", "🥚", 1, "The egg is white."], ["owl", "🦉", 2, "The owl says hoot."],
    ["key", "🔑", 2, "This key opens the door."], ["toy", "🧸", 2, "This is my toy."],
    ["cow", "🐄", 2, "The cow gives milk."], ["bee", "🐝", 2, "The bee makes honey."]
  ],
  4: [
    ["frog", "🐸", 1, "The frog can jump."], ["fish", "🐟", 1, "A fish can swim."],
    ["duck", "🦆", 1, "The duck says quack."], ["ship", "🚢", 1, "The ship is on the sea."],
    ["star", "⭐", 1, "I see a star."], ["drum", "🥁", 1, "I can play the drum."],
    ["milk", "🥛", 1, "I drink milk."], ["nest", "🐣", 1, "The bird is in its nest."],
    ["lamp", "💡", 1, "Switch on the lamp."], ["bell", "🔔", 1, "Ring the bell."],
    ["tree", "🌳", 2, "The tree is tall."], ["moon", "🌙", 2, "The moon shines at night."],
    ["rain", "🌧️", 2, "I love the rain."], ["boat", "⛵", 2, "The boat floats on water."],
    ["leaf", "🍃", 2, "The leaf is green."], ["book", "📖", 2, "I read a book."],
    ["cake", "🎂", 3, "The cake is sweet."], ["bird", "🐦", 3, "The bird can sing."],
    ["lion", "🦁", 3, "The lion can roar."], ["snow", "❄️", 3, "Snow is cold and white."]
  ],
  5: [
    ["plant", "🌱", 1, "Water the plant."], ["robot", "🤖", 1, "The robot can walk."],
    ["lemon", "🍋", 1, "A lemon is sour."], ["camel", "🐫", 1, "The camel lives in the desert."],
    ["apple", "🍎", 2, "An apple is red."], ["train", "🚆", 2, "The train is fast."],
    ["clock", "🕐", 2, "The clock tells the time."], ["sheep", "🐑", 2, "A sheep gives us wool."],
    ["green", "🟢", 2, "Grass is green."], ["chair", "🪑", 3, "Sit on the chair."],
    ["snake", "🐍", 3, "The snake is long."], ["house", "🏠", 3, "This is my house."],
    ["water", "💧", 3, "We drink water."], ["tiger", "🐯", 3, "The tiger has stripes."],
    ["bread", "🍞", 3, "I eat bread and jam."], ["cloud", "☁️", 3, "The cloud is white."],
    ["mouse", "🐭", 3, "The mouse likes cheese."], ["smile", "😄", 4, "A smile makes us happy."],
    ["light", "💡", 4, "Light helps us to see."], ["earth", "🌍", 4, "We live on the Earth."],
    ["fruit", "🍇", 4, "Fruit is good for you."], ["beach", "🏖️", 4, "We play on the beach."],
    ["queen", "👑", 5, "The queen wears a crown."], ["piano", "🎹", 5, "She plays the piano."]
  ]
};

/* [sentence, class] */
DATA.sentences = [
  ["I see a cat", 1], ["The sun is hot", 1], ["I like my toy", 1], ["We go to school", 1],
  ["The dog can run", 1], ["My bag is red", 1], ["I am a good boy", 1], ["She has a doll", 1],
  ["The bird sits on the tree", 2], ["I drink milk every day", 2], ["My mother cooks tasty food", 2],
  ["We play in the park", 2], ["The frog jumps into the pond", 2], ["He reads a big book", 2],
  ["The children are playing in the garden", 3], ["My father goes to office by bus", 3],
  ["We should brush our teeth twice daily", 3], ["The farmer grows rice in his field", 3],
  ["An elephant has a very long trunk", 3], ["I help my mother in the kitchen", 3],
  ["Plants need sunlight and water to grow", 4], ["We must keep our classroom neat and clean", 4],
  ["The peacock is the national bird of India", 4], ["My grandmother tells me a story every night", 4],
  ["Always look both ways before you cross the road", 4],
  ["Reading good books makes our mind sharp and bright", 5],
  ["The earth moves around the sun once every year", 5],
  ["We should save water because it is very precious", 5],
  ["Honest and kind people are loved by everyone", 5],
  ["If you work hard you will surely reach your goal", 5]
];

DATA.silly = {
  who: ["The funny monkey 🐒", "A tiny elephant 🐘", "My best friend 🧒", "The sleepy cat 🐱", "A dancing robot 🤖", "The brave teacher 👩‍🏫", "A green parrot 🦜", "The big tiger 🐯"],
  does: ["is eating a mango 🥭", "is flying a kite", "is singing a song 🎵", "is riding a bicycle 🚲", "is reading a book 📖", "is jumping high", "is painting a rainbow 🌈", "is counting stars ⭐"],
  where: ["on the moon 🌙", "in the kitchen", "under a big tree 🌳", "at the school", "on a bus 🚌", "in the rain 🌧️", "near the river", "on top of a hill ⛰️"]
};

/* Quiz banks: [question, [correct, wrong, wrong, wrong], class, fun fact] */
DATA.quiz = {
  english: [
    ["What is the opposite of HOT?", ["Cold", "Warm", "Big", "Fast"], 1, "Opposites are called antonyms."],
    ["Which letter is a vowel?", ["E", "B", "T", "M"], 1, "The vowels are A, E, I, O and U."],
    ["What is the plural of CAT?", ["Cats", "Cates", "Catz", "Cat"], 1, "We add S to make most words plural."],
    ["Which word rhymes with CAT?", ["Hat", "Dog", "Cup", "Sun"], 1, "Rhyming words end with the same sound."],
    ["What is the past tense of EAT?", ["Ate", "Eated", "Eats", "Eating"], 2, "Eat, ate, eaten!"],
    ["What is the plural of CHILD?", ["Children", "Childs", "Childes", "Childrens"], 2, "Some plurals do not end in S."],
    ["Which word is a naming word (noun)?", ["Apple", "Run", "Quickly", "Happy"], 2, "A noun names a person, place, animal or thing."],
    ["Which word is an action word (verb)?", ["Jump", "Table", "Blue", "Slowly"], 2, "A verb tells what someone does."],
    ["What is the past tense of GO?", ["Went", "Goed", "Gone", "Goes"], 3, "Go, went, gone!"],
    ["Which word is a describing word (adjective)?", ["Beautiful", "Sing", "River", "Under"], 3, "Adjectives describe nouns."],
    ["Which word means the same as HAPPY?", ["Joyful", "Angry", "Sleepy", "Tired"], 3, "Words with the same meaning are synonyms."],
    ["Which sentence is correct?", ["She goes to school.", "She go to school.", "She going school.", "She goed to school."], 3, "With he, she and it we add S or ES to the verb."],
    ["Which word is a pronoun?", ["They", "Garden", "Write", "Green"], 4, "Pronouns take the place of nouns."],
    ["What is the opposite of ANCIENT?", ["Modern", "Old", "Huge", "Broken"], 4, "Ancient means very, very old."],
    ["A group of lions is called a ...", ["Pride", "Herd", "Flock", "School"], 5, "A group of fish is called a school!"],
    ["Which word is an adverb?", ["Quickly", "Quick", "Quickness", "Quicker"], 5, "Many adverbs end in LY."]
  ],
  evs: [
    ["Which body part do we use to see?", ["Eyes", "Ears", "Nose", "Tongue"], 1, "We have five sense organs."],
    ["Which animal gives us milk?", ["Cow", "Lion", "Parrot", "Snake"], 1, "Buffaloes and goats give milk too."],
    ["In which season do we wear woollen clothes?", ["Winter", "Summer", "Monsoon", "Spring"], 1, "Wool keeps our body warm."],
    ["How many days are there in a week?", ["7", "5", "10", "12"], 1, "Sunday to Saturday makes 7 days."],
    ["Which of these travels on water?", ["Boat", "Bus", "Train", "Aeroplane"], 2, "Ships and boats are water transport."],
    ["Who grows food for us?", ["Farmer", "Doctor", "Pilot", "Tailor"], 2, "Farmers work hard in the fields."],
    ["The Sun rises in the ...", ["East", "West", "North", "South"], 2, "The Sun sets in the west."],
    ["Which festival is called the festival of lights?", ["Diwali", "Holi", "Pongal", "Eid"], 2, "People light lamps called diyas."],
    ["Which gas do we breathe in to stay alive?", ["Oxygen", "Smoke", "Steam", "Carbon dioxide"], 3, "Trees give us oxygen."],
    ["Ice is the ___ form of water.", ["Solid", "Liquid", "Gas", "Soft"], 3, "Water can be solid, liquid or gas."],
    ["Which is a good habit to save water?", ["Closing the tap while brushing", "Leaving the tap open", "Playing with the hose", "Washing the road"], 3, "Every drop of water counts."],
    ["What is the main source of energy for the Earth?", ["The Sun", "The Moon", "The stars", "The wind"], 4, "Sunlight takes about 8 minutes to reach us."],
    ["Water changing into vapour is called ...", ["Evaporation", "Freezing", "Melting", "Raining"], 4, "That is how wet clothes dry."],
    ["Which organ pumps blood in our body?", ["Heart", "Lungs", "Stomach", "Brain"], 4, "Your heart is about the size of your fist."],
    ["Which layer protects us from the Sun's harmful rays?", ["Ozone layer", "Cloud layer", "Dust layer", "Rain layer"], 5, "The ozone layer is high up in the sky."]
  ],
  gk: [
    ["What is the national animal of India?", ["Tiger", "Lion", "Elephant", "Horse"], 1, "The Bengal tiger is the national animal."],
    ["What is the national bird of India?", ["Peacock", "Parrot", "Crow", "Sparrow"], 1, "Peacocks dance when it rains."],
    ["How many colours are there in a rainbow?", ["7", "5", "6", "9"], 1, "Remember VIBGYOR!"],
    ["What is the national fruit of India?", ["Mango", "Apple", "Banana", "Orange"], 1, "Mango is called the king of fruits."],
    ["What is the capital of India?", ["New Delhi", "Mumbai", "Chennai", "Kolkata"], 2, "New Delhi is where Parliament is."],
    ["What is the national flower of India?", ["Lotus", "Rose", "Jasmine", "Sunflower"], 2, "The lotus grows in water."],
    ["Who is called the Father of the Nation in India?", ["Mahatma Gandhi", "Jawaharlal Nehru", "Subhas Chandra Bose", "B. R. Ambedkar"], 2, "We celebrate Gandhi Jayanti on 2 October."],
    ["What is the capital of Karnataka?", ["Bengaluru", "Mysuru", "Hubballi", "Mangaluru"], 2, "Bengaluru is called the Garden City."],
    ["Which is the largest planet?", ["Jupiter", "Earth", "Mars", "Venus"], 3, "More than 1,000 Earths could fit inside Jupiter."],
    ["Which planet is called the Red Planet?", ["Mars", "Saturn", "Mercury", "Neptune"], 3, "Mars looks red because of rusty dust."],
    ["How many continents are there?", ["7", "5", "6", "8"], 3, "Asia is the largest continent."],
    ["Which is the tallest mountain in the world?", ["Mount Everest", "Kanchenjunga", "Nanda Devi", "K2"], 3, "Everest is in the Himalayas."],
    ["Which is the largest ocean?", ["Pacific Ocean", "Indian Ocean", "Atlantic Ocean", "Arctic Ocean"], 4, "The Pacific covers about one third of the Earth."],
    ["Who wrote the national anthem of India?", ["Rabindranath Tagore", "Bankim Chandra Chatterjee", "Sarojini Naidu", "Premchand"], 4, "The anthem is Jana Gana Mana."],
    ["Which instrument measures temperature?", ["Thermometer", "Barometer", "Compass", "Ruler"], 4, "Doctors use it to check fever."],
    ["Which is the smallest planet?", ["Mercury", "Mars", "Venus", "Earth"], 5, "Mercury is also closest to the Sun."]
  ],
  animals: [
    ["Which animal is called the King of the Jungle?", ["Lion", "Monkey", "Deer", "Rabbit"], 1, "A lion's roar can be heard far away."],
    ["A baby dog is called a ...", ["Puppy", "Kitten", "Calf", "Cub"], 1, "A baby cat is a kitten."],
    ["Which animal has a long trunk?", ["Elephant", "Giraffe", "Horse", "Camel"], 1, "An elephant drinks water using its trunk."],
    ["Which insect makes honey?", ["Honeybee", "Ant", "Butterfly", "Mosquito"], 1, "Bees live in a hive."],
    ["Which animal gives us wool?", ["Sheep", "Cow", "Dog", "Hen"], 1, "Wool is made into sweaters."],
    ["Which is the tallest animal?", ["Giraffe", "Elephant", "Camel", "Ostrich"], 2, "A giraffe's neck is very long."],
    ["Which is the fastest land animal?", ["Cheetah", "Tiger", "Horse", "Deer"], 2, "A cheetah runs faster than a car in the city."],
    ["Which bird cannot fly?", ["Penguin", "Eagle", "Crow", "Pigeon"], 2, "Penguins are great swimmers."],
    ["How many legs does a spider have?", ["8", "6", "4", "10"], 2, "Insects have 6 legs, spiders have 8."],
    ["Which animal carries its baby in a pouch?", ["Kangaroo", "Zebra", "Bear", "Goat"], 2, "A baby kangaroo is called a joey."],
    ["Which animal is called the ship of the desert?", ["Camel", "Horse", "Donkey", "Yak"], 2, "Camels can go many days without water."],
    ["Which is the largest animal in the world?", ["Blue whale", "Elephant", "Shark", "Giraffe"], 3, "A blue whale is longer than two buses."],
    ["A baby frog is called a ...", ["Tadpole", "Cub", "Chick", "Fawn"], 3, "Tadpoles live in water and have tails."],
    ["Animals that eat only plants are called ...", ["Herbivores", "Carnivores", "Omnivores", "Insects"], 3, "Cows and deer are herbivores."],
    ["Which of these mammals can fly?", ["Bat", "Squirrel", "Rat", "Monkey"], 4, "Bats find their way using sound."],
    ["Animals that are active at night are called ...", ["Nocturnal", "Aquatic", "Domestic", "Wild"], 5, "Owls and bats are nocturnal."]
  ],
  plants: [
    ["Which part of a plant grows under the ground?", ["Root", "Leaf", "Flower", "Fruit"], 1, "Roots drink water from the soil."],
    ["What do plants need to grow?", ["Sunlight, water and air", "Only toys", "Only milk", "Only sand"], 1, "Plants are living things."],
    ["What colour are most leaves?", ["Green", "Blue", "Black", "Pink"], 1, "Leaves are green because of chlorophyll."],
    ["A new plant grows from a ...", ["Seed", "Stone", "Leaf", "Stick"], 1, "A seed has a baby plant inside."],
    ["Which part of the plant becomes a fruit?", ["Flower", "Root", "Stem", "Thorn"], 2, "Bees help flowers make fruits."],
    ["Where does a plant make its food?", ["Leaves", "Roots", "Flowers", "Seeds"], 2, "Leaves are the kitchen of the plant."],
    ["Which of these is a root that we eat?", ["Carrot", "Apple", "Spinach", "Tomato"], 2, "Radish and beetroot are roots too."],
    ["Which plant grows well in a desert?", ["Cactus", "Lotus", "Rose", "Mango tree"], 2, "A cactus stores water in its stem."],
    ["Which part carries water from the roots to the leaves?", ["Stem", "Flower", "Fruit", "Seed"], 2, "The stem is like a straw."],
    ["How plants make food using sunlight is called ...", ["Photosynthesis", "Digestion", "Breathing", "Germination"], 3, "Photo means light."],
    ["Which gas do plants take in to make food?", ["Carbon dioxide", "Oxygen", "Nitrogen", "Helium"], 3, "We breathe out carbon dioxide."],
    ["Which gas do plants give out?", ["Oxygen", "Smoke", "Carbon dioxide", "Steam"], 3, "That is why we must plant more trees."],
    ["Which of these is a climber?", ["Money plant", "Mango tree", "Rose", "Grass"], 3, "Climbers need support to grow."],
    ["What is the green colour in leaves called?", ["Chlorophyll", "Pollen", "Nectar", "Sap"], 4, "Chlorophyll catches sunlight."],
    ["What is the national tree of India?", ["Banyan", "Neem", "Coconut", "Peepal"], 4, "A banyan tree has hanging roots."],
    ["The tiny openings on a leaf are called ...", ["Stomata", "Roots", "Petals", "Veins"], 5, "Leaves breathe through stomata."]
  ]
};

/* Kannada and Hindi */
DATA.lang = {
  kn: {
    name: "Kannada", native: "ಕನ್ನಡ", tts: "kn-IN",
    vowels: "ಅ ಆ ಇ ಈ ಉ ಊ ಋ ಎ ಏ ಐ ಒ ಓ ಔ ಅಂ ಅಃ".split(" "),
    consonants: "ಕ ಖ ಗ ಘ ಙ ಚ ಛ ಜ ಝ ಞ ಟ ಠ ಡ ಢ ಣ ತ ಥ ದ ಧ ನ ಪ ಫ ಬ ಭ ಮ ಯ ರ ಲ ವ ಶ ಷ ಸ ಹ ಳ".split(" "),
    numbers: [["೧", "ಒಂದು", "ondu"], ["೨", "ಎರಡು", "eradu"], ["೩", "ಮೂರು", "mooru"], ["೪", "ನಾಲ್ಕು", "naalku"], ["೫", "ಐದು", "aidu"],
      ["೬", "ಆರು", "aaru"], ["೭", "ಏಳು", "elu"], ["೮", "ಎಂಟು", "entu"], ["೯", "ಒಂಬತ್ತು", "ombattu"], ["೧೦", "ಹತ್ತು", "hattu"]]
  },
  hi: {
    name: "Hindi", native: "हिंदी", tts: "hi-IN",
    vowels: "अ आ इ ई उ ऊ ऋ ए ऐ ओ औ अं अः".split(" "),
    consonants: "क ख ग घ ङ च छ ज झ ञ ट ठ ड ढ ण त थ द ध न प फ ब भ म य र ल व श ष स ह क्ष त्र ज्ञ".split(" "),
    numbers: [["१", "एक", "ek"], ["२", "दो", "do"], ["३", "तीन", "teen"], ["४", "चार", "chaar"], ["५", "पाँच", "paanch"],
      ["६", "छह", "chhah"], ["७", "सात", "saat"], ["८", "आठ", "aath"], ["९", "नौ", "nau"], ["१०", "दस", "das"]]
  }
};

/* [emoji, English, Hindi, Hindi in English letters, Kannada, Kannada in English letters] */
DATA.langWords = [
  ["🐱", "Cat", "बिल्ली", "billi", "ಬೆಕ್ಕು", "bekku"],
  ["🐶", "Dog", "कुत्ता", "kutta", "ನಾಯಿ", "naayi"],
  ["🐄", "Cow", "गाय", "gaay", "ಹಸು", "hasu"],
  ["🐘", "Elephant", "हाथी", "haathi", "ಆನೆ", "aane"],
  ["🐟", "Fish", "मछली", "machhli", "ಮೀನು", "meenu"],
  ["🐦", "Bird", "चिड़िया", "chidiya", "ಹಕ್ಕಿ", "hakki"],
  ["🥭", "Mango", "आम", "aam", "ಮಾವು", "maavu"],
  ["🍎", "Apple", "सेब", "seb", "ಸೇಬು", "sebu"],
  ["🍌", "Banana", "केला", "kela", "ಬಾಳೆಹಣ್ಣು", "baalehannu"],
  ["💧", "Water", "पानी", "paani", "ನೀರು", "neeru"],
  ["🥛", "Milk", "दूध", "doodh", "ಹಾಲು", "haalu"],
  ["☀️", "Sun", "सूरज", "sooraj", "ಸೂರ್ಯ", "soorya"],
  ["🌙", "Moon", "चाँद", "chaand", "ಚಂದ್ರ", "chandra"],
  ["⭐", "Star", "तारा", "taara", "ನಕ್ಷತ್ರ", "nakshatra"],
  ["🌧️", "Rain", "बारिश", "baarish", "ಮಳೆ", "male"],
  ["🌳", "Tree", "पेड़", "ped", "ಮರ", "mara"],
  ["🌸", "Flower", "फूल", "phool", "ಹೂವು", "hoovu"],
  ["🏠", "House", "घर", "ghar", "ಮನೆ", "mane"],
  ["📖", "Book", "किताब", "kitaab", "ಪುಸ್ತಕ", "pustaka"],
  ["🏫", "School", "पाठशाला", "paathshaala", "ಶಾಲೆ", "shaale"],
  ["👩", "Mother", "माँ", "maa", "ಅಮ್ಮ", "amma"],
  ["👨", "Father", "पिता", "pita", "ಅಪ್ಪ", "appa"],
  ["✋", "Hand", "हाथ", "haath", "ಕೈ", "kai"],
  ["👁️", "Eye", "आँख", "aankh", "ಕಣ್ಣು", "kannu"]
];

DATA.stickers = ["🐶", "🐱", "🦁", "🐯", "🐘", "🦒", "🐼", "🦊", "🐵", "🦄", "🐬", "🦋", "🦜", "🐢", "🐙", "🦖", "🚀", "🌈", "🏆", "👑"];
DATA.cheers = ["Super!", "Wow, great job!", "You are a star!", "Fantastic!", "Brilliant!", "Well done!", "Awesome!"];
DATA.oops = ["Good try!", "Almost! Try again.", "Keep going, you can do it!"];
