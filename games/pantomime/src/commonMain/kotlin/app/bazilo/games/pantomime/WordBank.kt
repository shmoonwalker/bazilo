package app.bazilo.games.pantomime

enum class WordCategory(val label: String) {
    MOVIES("Movies"),
    CELEBRITIES("Celebrities"),
    FOOD("Food"),
    ANIMALS("Animals"),
    SPORTS("Sports"),
    TECHNOLOGY("Technology"),
    JOBS("Jobs"),
    PLACES("Places"),
    OBJECTS("Objects"),
    ACTIONS("Actions"),
    CARTOONS("Cartoons"),
    MUSIC("Music"),
    BOOKS("Books"),
    TV_SHOWS("TV shows"),
}

enum class WordLevel(val label: String, val points: Int, val seconds: Int) {
    EASY("Easy", 3, 60),
    MEDIUM("Medium", 5, 70),
    HARD("Hard", 8, 80),
    EXPERT("Expert", 12, 90),
}

internal data class WordPrompt(val id: String, val category: WordCategory, val level: WordLevel, val text: String)

private fun words(category: WordCategory, level: WordLevel, text: String): List<WordPrompt> =
    text.trim().split('|').mapIndexed { index, word ->
        WordPrompt("${category.name}-${level.name}-${index + 1}", category, level, word.trim())
    }

internal val wordBank: List<WordPrompt> = listOf(
    words(
        WordCategory.MOVIES,
        WordLevel.EASY,
        """
            Finding Nemo|The Lion King|Frozen|Toy Story|Cars|Up|
            Shrek|Home Alone|Jaws|Rocky|E.T.|King Kong|
            Godzilla|Jurassic Park|The Karate Kid|Spider-Man|Batman|Superman|
            Aladdin|Peter Pan|Cinderella|Dumbo|Bambi|Pinocchio|
            Ratatouille|Moana|Monster House|Happy Feet|Madagascar|The Grinch
        """.trimIndent(),
    ),
    words(
        WordCategory.MOVIES,
        WordLevel.MEDIUM,
        """
            Back to the Future|The Wizard of Oz|Mary Poppins|Chitty Chitty Bang Bang|Willy Wonka and the Chocolate Factory|Babe|
            Stuart Little|Paddington|The Sound of Music|Chicken Run|Flubber|Casper|
            The Parent Trap|Mrs. Doubtfire|Night at the Museum|Freaky Friday|School of Rock|Ice Age|
            The Lego Movie|Kung Fu Panda|How to Train Your Dragon|Big Hero 6|Despicable Me|Cloudy with a Chance of Meatballs|
            The Iron Giant|Matilda|Brave|The Polar Express|Ghostbusters|The Muppets
        """.trimIndent(),
    ),
    words(
        WordCategory.MOVIES,
        WordLevel.HARD,
        """
            Bend It Like Beckham|A League of Their Own|Cool Runnings|The Mighty Ducks|The Great Escape|Apollo 13|
            Hidden Figures|Hugo|A Little Princess|The Secret of Kells|Kiki's Delivery Service|My Neighbor Totoro|
            Spirited Away|Ponyo|Castle in the Sky|Nausicaä of the Valley of the Wind|The Black Stallion|The Red Balloon|
            Fly Away Home|Dolphin Tale|Free Willy|October Sky|The Rocketeer|The Mask|
            Jumanji|Inside Out|Finding Dory|Lilo & Stitch|The Emperor's New Groove|The Princess Diaries
        """.trimIndent(),
    ),
    words(
        WordCategory.MOVIES,
        WordLevel.EXPERT,
        """
            The Kid|Modern Times|City Lights|The General|Steamboat Bill, Jr.|The Navigator|
            Sherlock Jr.|Safety Last!|Seven Chances|The Circus|The Gold Rush|Singin' in the Rain|
            The Court Jester|The Adventures of Robin Hood|20,000 Leagues Under the Sea|Journey to the Center of the Earth|Around the World in 80 Days|The Incredible Journey|
            The Railway Children|A Grand Day Out|The Wrong Trousers|A Close Shave|The Curse of the Were-Rabbit|Ernest & Celestine|
            The Triplets of Belleville|A Cat in Paris|The Illusionist|Boy and the World|The Snowman|The Bear
        """.trimIndent(),
    ),
    words(
        WordCategory.CELEBRITIES,
        WordLevel.EASY,
        """
            Charlie Chaplin|Michael Jackson|Elvis Presley|Taylor Swift|Beyoncé|Shakira|
            Adele|Lady Gaga|Freddie Mercury|Elton John|Dolly Parton|Justin Bieber|
            Rihanna|Madonna|Bruno Mars|Ed Sheeran|Lionel Messi|Cristiano Ronaldo|
            Michael Jordan|LeBron James|Serena Williams|Usain Bolt|Simone Biles|Roger Federer|
            Dwayne Johnson|Jackie Chan|Bruce Lee|Walt Disney|Mr. Bean|Wonder Woman
        """.trimIndent(),
    ),
    words(
        WordCategory.CELEBRITIES,
        WordLevel.MEDIUM,
        """
            Hulk|Iron Man|Captain America|Thor|Black Panther|Aquaman|
            The Flash|Wolverine|Catwoman|Sonic the Hedgehog|Mario|Luigi|
            Princess Peach|Donkey Kong|Pikachu|Kirby|SpongeBob SquarePants|Bugs Bunny|
            Daffy Duck|Mickey Mouse|Donald Duck|Goofy|Scooby-Doo|Yoda|
            Darth Vader|Luke Skywalker|Princess Leia|Indiana Jones|Rocky Balboa|Forrest Gump
        """.trimIndent(),
    ),
    words(
        WordCategory.CELEBRITIES,
        WordLevel.HARD,
        """
            Albert Einstein|Isaac Newton|Galileo Galilei|Stephen Hawking|Marie Curie|Charles Darwin|
            Thomas Edison|Alexander Graham Bell|Nikola Tesla|Leonardo da Vinci|Pablo Picasso|Vincent van Gogh|
            Frida Kahlo|Michelangelo|Ludwig van Beethoven|Wolfgang Amadeus Mozart|Johann Sebastian Bach|Pyotr Ilyich Tchaikovsky|
            William Shakespeare|Jane Austen|Mark Twain|Charles Dickens|Jules Verne|Amelia Earhart|
            Neil Armstrong|Yuri Gagarin|Sally Ride|Jacques Cousteau|David Attenborough|Jane Goodall
        """.trimIndent(),
    ),
    words(
        WordCategory.CELEBRITIES,
        WordLevel.EXPERT,
        """
            Cleopatra|Julius Caesar|Queen Elizabeth I|Queen Elizabeth II|Queen Victoria|George Washington|
            Abraham Lincoln|Benjamin Franklin|Nelson Mandela|Mahatma Gandhi|Martin Luther King Jr.|Rosa Parks|
            Florence Nightingale|Helen Keller|Louis Braille|Harriet Tubman|Marco Polo|Ibn Battuta|
            Zheng He|Sacagawea|Roald Amundsen|Edmund Hillary|Tenzing Norgay|Pelé|
            Diego Maradona|Nadia Comăneci|Jackie Robinson|Jesse Owens|Misty Copeland|Yo-Yo Ma
        """.trimIndent(),
    ),
    words(
        WordCategory.FOOD,
        WordLevel.EASY,
        """
            Banana|Apple|Orange|Pear|Peach|Plum|
            Strawberry|Blueberry|Cherry|Watermelon|Pineapple|Mango|
            Avocado|Carrot|Potato|Corn on the cob|Peas|Broccoli|
            Cucumber|Tomato|Onion|Garlic|Mushroom|Pizza|
            Hamburger|Hot dog|French fries|Spaghetti|Popcorn|Pancakes
        """.trimIndent(),
    ),
    words(
        WordCategory.FOOD,
        WordLevel.MEDIUM,
        """
            Waffles|Bagel|Pretzel|Croissant|Baguette|Crackers|
            Doughnut|Muffin|Cupcake|Cheesecake|Apple pie|Brownie|
            Ice cream cone|Banana split|Popsicle|Gummy bears|Marshmallow|Chocolate bar|
            Peanut butter|Jelly sandwich|Grilled cheese|Scrambled eggs|Fried egg|Omelet|
            Mashed potatoes|Hash browns|Baked beans|Roast chicken|Fish sticks|Chicken nuggets
        """.trimIndent(),
    ),
    words(
        WordCategory.FOOD,
        WordLevel.HARD,
        """
            Sushi roll|Rice ball|Dumplings|Spring rolls|Falafel|Hummus|
            Pita pocket|Gyro|Kebab|Samosa|Pakora|Naan|
            Biryani|Risotto|Lasagna|Ravioli|Gnocchi|Macaroni and cheese|
            Goulash|Paella|Churros|Tacos|Burrito|Quesadilla|
            Enchiladas|Tamale|Nachos|Arepa|Empanada|Plantain chips
        """.trimIndent(),
    ),
    words(
        WordCategory.FOOD,
        WordLevel.EXPERT,
        """
            Bao bun|Soup dumpling|Sticky rice parcel|Scallion pancake|Kimchi|Bibimbap|
            Japchae|Rice paper rolls|Satay skewers|Injera|Tagine|Stuffed grape leaves|
            Spanakopita|Pierogi|Potato latkes|Potato rosti|Savory crepe|Quiche|
            Soufflé|Layered trifle|Baked Alaska|Meringue nest|Baklava|Halva|
            Mochi|Mooncake|Fortune cookie|Macaron|Profiterole|Panna cotta
        """.trimIndent(),
    ),
    words(
        WordCategory.ANIMALS,
        WordLevel.EASY,
        """
            Dog|Cat|Horse|Cow|Pig|Sheep|
            Goat|Donkey|Chicken|Duck|Goose|Turkey|
            Rabbit|Mouse|Squirrel|Hamster|Elephant|Giraffe|
            Zebra|Lion|Tiger|Leopard|Gorilla|Chimpanzee|
            Bear|Kangaroo|Koala|Panda|Penguin|Dolphin
        """.trimIndent(),
    ),
    words(
        WordCategory.ANIMALS,
        WordLevel.MEDIUM,
        """
            Octopus|Squid|Shark|Whale|Seal|Walrus|
            Sea lion|Crab|Lobster|Jellyfish|Starfish|Seahorse|
            Sea turtle|Crocodile|Alligator|Frog|Toad|Salamander|
            Iguana|Chameleon|Gecko|Rattlesnake|Cobra|Owl|
            Eagle|Parrot|Flamingo|Peacock|Swan|Ostrich
        """.trimIndent(),
    ),
    words(
        WordCategory.ANIMALS,
        WordLevel.HARD,
        """
            Emu|Cassowary|Toucan|Hummingbird|Woodpecker|Kingfisher|
            Pelican|Hornbill|Vulture|Albatross|Puffin|Stork|
            Heron|Crane bird|Kiwi bird|Rhinoceros|Hippopotamus|Warthog|
            Bison|Yak|Moose|Elk|Reindeer|Camel|
            Llama|Alpaca|Meerkat|Mongoose|Skunk|Raccoon
        """.trimIndent(),
    ),
    words(
        WordCategory.ANIMALS,
        WordLevel.EXPERT,
        """
            Aardvark|Anteater|Armadillo|Pangolin|Platypus|Echidna|
            Quokka|Wombat|Tasmanian devil|Sloth|Tapir|Capybara|
            Chinchilla|Porcupine|Hedgehog|Okapi|Impala|Oryx|
            Ibex|Musk ox|Narwhal|Manatee|Dugong|Orca|
            Manta ray|Electric eel|Pufferfish|Anglerfish|Horseshoe crab|Hermit crab
        """.trimIndent(),
    ),
    words(
        WordCategory.SPORTS,
        WordLevel.EASY,
        """
            Soccer|Basketball|Baseball|Softball|Volleyball|Tennis|
            Badminton|Table tennis|Golf|Mini golf|Bowling|Darts|
            Billiards|Archery|Swimming laps|Diving|Water polo|Surfing|
            Skateboarding|Snowboarding|Downhill skiing|Figure skating|Ice hockey|Field hockey|
            Boxing|Wrestling|Judo|Karate|Taekwondo|Fencing
        """.trimIndent(),
    ),
    words(
        WordCategory.SPORTS,
        WordLevel.MEDIUM,
        """
            Shot put|Discus throw|Javelin throw|Hammer throw|Long jump|Triple jump|
            High jump|Pole vault|Hurdles|Relay race|Marathon|Race walking|
            Sprinting|Cross-country running|Cycling race|BMX racing|Mountain biking|Speed skating|
            Bobsleigh|Luge|Skeleton racing|Curling|Nordic skiing|Ski jumping|
            Trampoline gymnastics|Balance beam|Uneven bars|Parallel bars|Pommel horse|Rhythmic gymnastics
        """.trimIndent(),
    ),
    words(
        WordCategory.SPORTS,
        WordLevel.HARD,
        """
            Rugby union|Rugby sevens|Cricket|Lacrosse|Handball|Netball|
            Squash|Racquetball|Pickleball|Padel|Platform diving|Synchronized swimming|
            Rowing|Canoe sprint|Kayak slalom|Sailing|Windsurfing|Kitesurfing|
            Paddleboarding|Cliff diving|Rock climbing|Bouldering|Orienteering|Triathlon|
            Decathlon|Pentathlon|Biathlon|Obstacle course racing|Tug of war|Sepak takraw
        """.trimIndent(),
    ),
    words(
        WordCategory.SPORTS,
        WordLevel.EXPERT,
        """
            Hurling|Gaelic football|Kabaddi|Bandy|Broomball|Floorball|
            Futsal|Beach soccer|Beach volleyball|Beach handball|Ultimate frisbee|Disc golf|
            Bocce|Pétanque|Croquet|Polo|Horseback dressage|Equestrian vaulting|
            Horse show jumping|Team pursuit|Madison cycling|Track stand|Raceboard sailing|Skijoring|
            Snowshoe racing|Freestyle moguls|Ski cross|Canoe polo|Underwater hockey|Roller derby
        """.trimIndent(),
    ),
    words(
        WordCategory.TECHNOLOGY,
        WordLevel.EASY,
        """
            Smartphone|Laptop|Desktop computer|Tablet|Keyboard|Computer mouse|
            Touchpad|Webcam|Headphones|Earbuds|Microphone|Speaker|
            Printer|Scanner|Photocopier|Remote control|Television|Radio|
            Flash drive|Hard drive|Game controller|Digital camera|Video camera|Calculator|
            Alarm clock|Stopwatch|Smartwatch|Fitness tracker|Battery charger|Power strip
        """.trimIndent(),
    ),
    words(
        WordCategory.TECHNOLOGY,
        WordLevel.MEDIUM,
        """
            Wi-Fi router|Network cable|QR code|Barcode scanner|Fingerprint reader|Face recognition|
            Voice assistant|Video call|Text message|Emoji keyboard|Autocorrect|Swipe typing|
            Cell tower|Satellite dish|GPS receiver|Navigation app|Wireless charging pad|Portable battery|
            Solar panel|Light-emitting diode|Circuit board|Soldering iron|Multimeter|Thermostat|
            Smart light switch|Smart doorbell|Security camera|Motion detector|Robot vacuum|Automatic door
        """.trimIndent(),
    ),
    words(
        WordCategory.TECHNOLOGY,
        WordLevel.HARD,
        """
            Drone|Robot arm|Remote rover|Self-driving car|Electric car charging station|Dashcam|
            Parking sensor|Blind spot warning|Elevator controller|Escalator|Automatic checkout|Ticket vending machine|
            Coin sorting machine|Cash machine|Contactless payment terminal|Digital lock|Video projector|Interactive whiteboard|
            Document camera|Graphing calculator|Computer server|Data center|Cloud storage|Streaming video|
            Screen sharing|Noise canceling headphones|Hearing aid|Digital microscope|3D printer|Laser cutter
        """.trimIndent(),
    ),
    words(
        WordCategory.TECHNOLOGY,
        WordLevel.EXPERT,
        """
            Virtual reality headset|Augmented reality glasses|Haptic glove|Motion capture suit|Green screen|Stop-motion camera rig|
            Teleprompter|Sound mixing board|Audio waveform editor|Synthesizer|Electronic drum kit|Digital piano|
            MIDI controller|Digital sheet music stand|Telescope tracking mount|Weather station sensor|Seismograph|Sonar|
            Radar screen|Lidar scanner|Infrared thermometer|Thermal imaging camera|Night vision goggles|Radio telescope|
            Robotic lawn mower|Delivery robot|Automated greenhouse|Automatic irrigation timer|Braille display|Eye tracking camera
        """.trimIndent(),
    ),
    words(
        WordCategory.JOBS,
        WordLevel.EASY,
        """
            Teacher|Doctor|Nurse|Dentist|Chef|Baker|
            Farmer|Gardener|Firefighter|Police officer|Lifeguard|Mail carrier|
            Bus driver|Taxi driver|Pilot|Flight attendant|Librarian|Photographer|
            Painter|Actor|Singer|Dancer|Musician|Athlete|
            Builder|Carpenter|Electrician|Plumber|Mechanic|Veterinarian
        """.trimIndent(),
    ),
    words(
        WordCategory.JOBS,
        WordLevel.MEDIUM,
        """
            Architect|Engineer|Scientist|Astronomer|Geologist|Archaeologist|
            Zoologist|Botanist|Park ranger|Weather forecaster|News anchor|Reporter|
            Court reporter|Judge|Lawyer|Paramedic|Surgeon|Optometrist|
            Hearing specialist|Pharmacist|Physical therapist|Speech therapist|Dog trainer|Pet groomer|
            Horse trainer|Stable hand|Riding instructor|Swimming coach|School principal|Museum guide
        """.trimIndent(),
    ),
    words(
        WordCategory.JOBS,
        WordLevel.HARD,
        """
            Train conductor|Railway engineer|Traffic controller|Tower crane operator|Road surveyor|Bricklayer|
            Roofer|Window cleaner|Chimney sweep|Locksmith|Glazier|Welder|
            Blacksmith|Farrier|Sculptor|Potter|Jeweler|Glassblower|
            Woodturner|Cabinetmaker|Tailor|Costume designer|Set designer|Puppeteer|
            Anatomical model maker|Illusionist|Stagehand|Stunt performer|Film director|Camera operator
        """.trimIndent(),
    ),
    words(
        WordCategory.JOBS,
        WordLevel.EXPERT,
        """
            Foley artist|Sound engineer|Lighting technician|Gaffer|Film projectionist|Subtitle translator|
            Game tester|Video editor|Museum conservator|Art framer|Bookbinder|Mapmaker|
            Cave guide|Glacier guide|Search and rescue diver|Oceanographer|Meteorologist|Seismologist|
            Volcanologist|Beekeeper|Falconer|Wildlife rehabilitator|Aquarium technician|Tree surgeon|
            Landscape architect|Hat maker|Watchmaker|Piano tuner|Organ builder|Telescope technician
        """.trimIndent(),
    ),
    words(
        WordCategory.PLACES,
        WordLevel.EASY,
        """
            School|Library|Hospital|Playground|Park|Zoo|
            Aquarium|Circus tent|Movie theater|Train station|Bus stop|Airport|
            Beach|Swimming pool|Skate park|Soccer stadium|Basketball court|Gym|
            Playroom|Kitchen|Bathroom|Bedroom|Laundry room|Garage|
            Garden|Farm|Bakery|Supermarket|Post office|Fire station
        """.trimIndent(),
    ),
    words(
        WordCategory.PLACES,
        WordLevel.MEDIUM,
        """
            Police station|Museum|Art gallery|Science center|Planetarium|Observatory|
            Music hall|Recording studio|Dance studio|Bowling alley|Ice rink|Sports arena|
            Golf course|Race track|Campground|Cabin|Treehouse|Farmers market|
            Craft market|Flower shop|Bike shop|Repair shop|Veterinary clinic|Dental office|
            Eye clinic|Courthouse|City hall|Ferry terminal|Lighthouse|Marina
        """.trimIndent(),
    ),
    words(
        WordCategory.PLACES,
        WordLevel.HARD,
        """
            Harbor|Shipyard|Drawbridge|Covered bridge|Railway tunnel|Roundabout|
            Toll booth|Parking garage|Rooftop garden|Greenhouse|Orchard|Botanical garden|
            Wildlife sanctuary|Bird hide|Camping shelter|Mountain hut|Chairlift station|Avalanche shelter|
            Cave entrance|Ancient ruins|Castle courtyard|Castle dungeon|Throne room|Bell tower|
            Clock tower|Portcullis gate|Suspension bridge|Cable car station|Tidal pool|Sand dune
        """.trimIndent(),
    ),
    words(
        WordCategory.PLACES,
        WordLevel.EXPERT,
        """
            Grand Canyon|Niagara Falls|Mount Everest|Great Barrier Reef|Sahara Desert|Amazon rainforest|
            Galápagos Islands|Yellowstone National Park|Machu Picchu|Great Wall of China|Pyramids of Giza|Stonehenge|
            Eiffel Tower|Leaning Tower of Pisa|Statue of Liberty|Golden Gate Bridge|Tower Bridge|Sydney Opera House|
            Taj Mahal|Colosseum|Acropolis|Sagrada Familia|Mount Fuji|Table Mountain|
            Victoria Falls|Iguazu Falls|Christ the Redeemer|Mount Rushmore|Chichén Itzá|Mount Kilimanjaro
        """.trimIndent(),
    ),
    words(
        WordCategory.OBJECTS,
        WordLevel.EASY,
        """
            Umbrella|Scissors|Toothbrush|Comb|Hairbrush|Mirror|
            Pillow|Blanket|Mattress|Chair|Table|Stool|
            Couch|Door|Window|Curtains|Broom|Mop|
            Dustpan|Bucket|Sponge|Soap dispenser|Towel|Toilet paper roll|
            Ruler|Pencil|Eraser|Pen|Notebook|Backpack
        """.trimIndent(),
    ),
    words(
        WordCategory.OBJECTS,
        WordLevel.MEDIUM,
        """
            Suitcase|Lunch box|Glasses case|Sunglasses|Baseball cap|Gloves|
            Scarf|Boots|Slippers|Socks|Belt|Button|
            Zipper|Hanger|Laundry basket|Clothespin|Ironing board|Safety pin|
            Tape dispenser|Stapler|Hole punch|Clipboard|Magnifying glass|Flashlight|
            Compass|Binoculars|Telescope|Microscope|Hourglass|Cuckoo clock
        """.trimIndent(),
    ),
    words(
        WordCategory.OBJECTS,
        WordLevel.HARD,
        """
            Hammer|Screwdriver|Wrench|Pliers|Saw|Measuring tape|
            Spirit level|Sandpaper|Stepladder|Wheelbarrow|Rake|Hedge shears|
            Trowel|Shovel|Gardening fork|Tarpaulin|Tent peg|Hammock|
            Sleeping bag|Picnic blanket|Basket|Fishing rod|Paddle|Life jacket|
            Climbing rope|Carabiner|Ice axe|Snow shovel|Ski pole|Snow goggles
        """.trimIndent(),
    ),
    words(
        WordCategory.OBJECTS,
        WordLevel.EXPERT,
        """
            Nutcracker|Garlic press|Rolling pin|Cookie cutter|Kitchen scales|Potato masher|
            Colander|Grater|Whisk|Spatula|Mixing bowl|Oven mitt|
            Springform pan|Trivet|Mortar and pestle|Pastry brush|Pizza cutter|Apple corer|
            Egg timer|Egg separator|Melon baller|Pasta maker|Bread knife|Vegetable peeler|
            Ice cream scoop|Cake stand|Salad spinner|Steamer basket|Waffle iron|Tortilla press
        """.trimIndent(),
    ),
    words(
        WordCategory.ACTIONS,
        WordLevel.EASY,
        """
            Brushing your teeth|Combing your hair|Tying your shoes|Putting on a hat|Taking off a jacket|Zipping a bag|
            Opening a window|Closing a door|Turning on a lamp|Writing a letter|Reading a sign|Waving goodbye|
            Clapping hands|Snapping fingers|Drawing a picture|Painting a wall|Sweeping a floor|Making a bed|
            Folding a shirt|Washing your hands|Eating spaghetti|Peeling a banana|Kicking a ball|Jumping rope|
            Riding a bike|Crawling under a table|Climbing a ladder|Sneezing|Yawning|Sleeping
        """.trimIndent(),
    ),
    words(
        WordCategory.ACTIONS,
        WordLevel.MEDIUM,
        """
            Walking a dog|Flying a kite|Building a snowman|Blowing up a balloon|Popping bubble wrap|Taking a selfie|
            Planting a seed|Pulling up a weed|Picking apples|Raking leaves|Shoveling snow|Sewing a button|
            Threading a needle|Wrapping a present|Folding a paper plane|Loading a suitcase|Assembling a jigsaw|Opening a stuck jar|
            Cracking an egg|Kneading dough|Rolling out pastry|Frosting a cake|Flipping a pancake|Chopping an onion|
            Peeling a carrot|Straining pasta|Shelling peas|Cracking a nut|Sharpening a pencil|Delivering a package
        """.trimIndent(),
    ),
    words(
        WordCategory.ACTIONS,
        WordLevel.HARD,
        """
            Balancing on one leg|Walking on a tightrope|Juggling three balls|Skipping a stone|Tossing a horseshoe|Swinging on a trapeze|
            Doing a cartwheel|Standing on your hands|Catching butterflies|Escaping from a sticky web|Creeping past a sleeping giant|Pushing a stalled car|
            Shaking sand out of a shoe|Untangling a fishing line|Unknotting a shoelace|Measuring something twice|Repairing a flat tire|Pitching a tent in a gust|
            Pulling up an anchor|Tuning a guitar|Conducting an orchestra|Playing an air guitar|Learning to whistle|Practicing a dance step|
            Carrying a fragile sculpture|Training a puppy to sit|Teaching a robot to dance|Wrestling a duvet into its cover|Searching for lost glasses|Swatting a fly
        """.trimIndent(),
    ),
    words(
        WordCategory.ACTIONS,
        WordLevel.EXPERT,
        """
            Landing a moon rover|Photographing a shy owl|Changing a tire in the rain|Guiding a plane to its gate|Timing a relay exchange|Tracing a maze with one hand|
            Hanging a picture straight|Taking a cast off a broken arm|Sculpting an ice swan|Pulling a rabbit from a hat|Planning a secret surprise|Stopping a rolling boulder|
            Playing both sides of a chess match|Balancing a stack of plates|Chasing a hat in the wind|Catching toast as it pops|Defusing a ticking clock|Repairing a cuckoo clock|
            Building a ship in a bottle|Sneaking past a squeaky floorboard|Blowing dust off a telescope lens|Hopping over stepping stones|Practicing a slow-motion finish|Directing traffic at a roundabout|
            Copying a shadow puppet|Carving a wooden duck|Hiding from a searchlight|Reading a map upside down|Lifting a kite from a tree|Reeling in an empty boot
        """.trimIndent(),
    ),
    words(
        WordCategory.CARTOONS,
        WordLevel.EASY,
        """
            Tom and Jerry|Looney Tunes|Mickey Mouse Clubhouse|Paw Patrol|Peppa Pig|Bluey|
            Dora the Explorer|Pokémon|Digimon|The Powerpuff Girls|Rugrats|Dexter's Laboratory|
            Johnny Bravo|The Flintstones|The Jetsons|Tiny Toon Adventures|Animaniacs|Garfield and Friends|
            DuckTales|Chip 'n Dale Rescue Rangers|Darkwing Duck|TaleSpin|Gummi Bears|The Smurfs|
            The Pink Panther Show|Pingu|Shaun the Sheep|Timmy Time|Bob the Builder|Fireman Sam
        """.trimIndent(),
    ),
    words(
        WordCategory.CARTOONS,
        WordLevel.MEDIUM,
        """
            Thomas & Friends|Tayo the Little Bus|Chuggington|Octonauts|Bubble Guppies|Dinosaur Train|
            WordGirl|Super Why!|Arthur|Martha Speaks|Curious George|Clifford the Big Red Dog|
            Babar|Little Bear|Franklin|Rupert|The Busy World of Richard Scarry|Oswald|
            Maisy|Charlie and Lola|Kipper|Angelina Ballerina|Little Princess|Max & Ruby|
            The Berenstain Bears|Fifi and the Flowertots|Postman Pat|The Wombles|Bagpuss|The Clangers
        """.trimIndent(),
    ),
    words(
        WordCategory.CARTOONS,
        WordLevel.HARD,
        """
            Adventure Time|Steven Universe|Gravity Falls|Phineas and Ferb|Kim Possible|American Dragon: Jake Long|
            Jackie Chan Adventures|The Magic School Bus|Cyberchase|Rocket Power|Recess|The Weekenders|
            Teacher's Pet|Doug|Hey Arnold!|As Told by Ginger|The Wild Thornberrys|The Angry Beavers|
            CatDog|My Life as a Teenage Robot|The Fairly OddParents|Danny Phantom|Chowder|Camp Lazlo|
            Foster's Home for Imaginary Friends|Codename: Kids Next Door|The Amazing World of Gumball|We Bare Bears|Uncle Grandpa|OK K.O.! Let's Be Heroes
        """.trimIndent(),
    ),
    words(
        WordCategory.CARTOONS,
        WordLevel.EXPERT,
        """
            Moominvalley|The Wonderful Adventures of Nils|Heidi, Girl of the Alps|The World of David the Gnome|The Mysterious Cities of Gold|Ulysses 31|
            Dogtanian and the Three Muskehounds|Willy Fog's Journey|The Animals of Farthing Wood|The Raccoons|The Dreamstone|The Trap Door|
            Count Duckula|Danger Mouse|Inspector Gadget|Bananaman|SuperTed|Knightmare|
            Visionaries|SilverHawks|ThunderCats|Voltron|The Real Ghostbusters|Gargoyles|
            Timon & Pumbaa|Goof Troop|Bonkers|Marsupilami|Freakazoid!|Pinky and the Brain
        """.trimIndent(),
    ),
    words(
        WordCategory.MUSIC,
        WordLevel.EASY,
        """
            Acoustic guitar|Electric guitar|Bass guitar|Drum kit|Snare drum|Bass drum|
            Tambourine|Triangle instrument|Cymbals|Maracas|Xylophone|Recorder flute|
            Concert flute|Trumpet|Trombone|Tuba|Clarinet|Saxophone|
            Violin|Viola|Cello|Double bass|Harp|Grand piano|
            Upright piano|Accordion|Harmonica|Ukulele|Banjo|Mandolin
        """.trimIndent(),
    ),
    words(
        WordCategory.MUSIC,
        WordLevel.MEDIUM,
        """
            Orchestra conductor|Choir|Marching band|Brass band|String quartet|Barbershop quartet|
            Opera singer|Lead guitarist|Backing singer|Drum solo|Piano recital|Violin duet|
            Kitchen percussion|Air drums|Beatboxing|Hand clapping game|Finger snapping rhythm|Whistling a tune|
            Humming along|Lip syncing|Solo audition|Dance rehearsal|Concert encore|Standing ovation|
            Curtain call|A cappella singing|Call and response|Round singing|Lullaby|National anthem
        """.trimIndent(),
    ),
    words(
        WordCategory.MUSIC,
        WordLevel.HARD,
        """
            Oboe|Bassoon|Piccolo|French horn|Bugle|Cornet|
            Euphonium|Sousaphone|English horn|Bass clarinet|Pan flute|Ocarina|
            Bagpipes|Tin whistle|Didgeridoo|Bamboo flute|Sitar|Tabla|
            Djembe|Bongo drums|Conga drums|Gong|Kettle drums|Steelpan|
            Marimba|Vibraphone|Glockenspiel|Celesta|Harpsichord|Pipe organ
        """.trimIndent(),
    ),
    words(
        WordCategory.MUSIC,
        WordLevel.EXPERT,
        """
            Tuning fork|Pitch pipe|Music stand|Metronome|Sheet music|Treble clef|
            Bass clef|Time signature|Key signature|Crescendo|Decrescendo|Syncopation|
            Staccato|Legato|Vibrato|Glissando|Arpeggio|Broken chord|
            Silent measure|Percussion roll|Pizzicato strings|Bow retake|Harp pedal|Guitar capo|
            Amplifier feedback|Sound check|Overdubbing|Multitrack recording|Page turner|Playing in unison
        """.trimIndent(),
    ),
    words(
        WordCategory.BOOKS,
        WordLevel.EASY,
        """
            Alice's Adventures in Wonderland|The Very Hungry Caterpillar|Where the Wild Things Are|The Cat in the Hat|Green Eggs and Ham|Goodnight Moon|
            Guess How Much I Love You|The Gruffalo|We're Going on a Bear Hunt|Corduroy|Brown Bear, Brown Bear, What Do You See?|The Snowy Day|
            The Giving Tree|The Little Engine That Could|The Tale of Peter Rabbit|The Three Little Pigs|Goldilocks and the Three Bears|Little Red Riding Hood|
            The Gingerbread Man|The Ugly Duckling|The Frog Prince|The Princess and the Pea|Jack and the Beanstalk|The Little Red Hen|
            The Tortoise and the Hare|The Lion and the Mouse|The Three Billy Goats Gruff|The Boy Who Cried Wolf|The Town Mouse and the Country Mouse|The Fisherman and His Wife
        """.trimIndent(),
    ),
    words(
        WordCategory.BOOKS,
        WordLevel.MEDIUM,
        """
            Charlotte's Web|The Trumpet of the Swan|James and the Giant Peach|Charlie and the Great Glass Elevator|The BFG|Fantastic Mr Fox|
            Mrs. Frisby and the Rats of NIMH|The Mouse and the Motorcycle|Ramona Quimby, Age 8|Beezus and Ramona|The Secret Garden|A Bear Called Paddington|
            Winnie-the-Pooh|The House at Pooh Corner|The Wind in the Willows|The Jungle Book|The Iron Man by Ted Hughes|The Borrowers|
            The Worst Witch|Pippi Longstocking|Emil of Lönneberga|Karlsson-on-the-Roof|Madeline|Eloise at the Plaza|
            The Story of Ferdinand|Make Way for Ducklings|Caps for Sale|The Runaway Bunny|Owl Moon|The Paper Bag Princess
        """.trimIndent(),
    ),
    words(
        WordCategory.BOOKS,
        WordLevel.HARD,
        """
            The Adventures of Tom Sawyer|Treasure Island|Kidnapped by Robert Louis Stevenson|Robinson Crusoe|Gulliver's Travels|Black Beauty|
            White Fang|The Call of the Wild|The Swiss Family Robinson|Anne of Avonlea|Little Women|Heidi|
            Rebecca of Sunnybrook Farm|Pollyanna|A Wrinkle in Time|From the Mixed-Up Files of Mrs. Basil E. Frankweiler|Bridge to Terabithia|Holes|
            The Phantom Tollbooth|The Westing Game|My Side of the Mountain|Island of the Blue Dolphins|Hatchet|Old Yeller|
            The Yearling|The Incredible Book Eating Boy|The Little Prince|The Lion, the Witch and the Wardrobe|The Horse and His Boy|The Voyage of the Dawn Treader
        """.trimIndent(),
    ),
    words(
        WordCategory.BOOKS,
        WordLevel.EXPERT,
        """
            A Wizard of Earthsea|The Tombs of Atuan|The Neverending Story|The Last Unicorn|The Once and Future King|The Hobbit|
            The Fellowship of the Ring|The Two Towers|The Return of the King|The Princess and the Goblin|Five Children and It|The Enchanted Castle|
            The Phoenix and the Carpet|The Water-Babies|The Light Princess|The Happy Prince|The Selfish Giant|The Nightingale and the Rose|
            The Lost World by Arthur Conan Doyle|The Hound of the Baskervilles|The Red-Headed League|The Blue Carbuncle|A Scandal in Bohemia|The Adventure of the Speckled Band|
            The Adventure of the Dancing Men|The Mystery of the Yellow Room|Mr. Popper's Penguins|Chester Cricket in Times Square|Bunnicula|The Moffats
        """.trimIndent(),
    ),
    words(
        WordCategory.TV_SHOWS,
        WordLevel.EASY,
        """
            Sesame Street|The Muppet Show|Mister Rogers' Neighborhood|Blue's Clues|Teletubbies|Barney & Friends|
            The Wiggles|The Fresh Beat Band|LazyTown|Yo Gabba Gabba!|Hi-5|Zoboomafoo|
            Kratts' Creatures|Reading Rainbow|Between the Lions|Fetch! with Ruff Ruffman|Zoom|Square One Television|
            Newton's Apple|Bill Nye the Science Guy|The Electric Company|Ghostwriter|Wishbone|Where in the World Is Carmen Sandiego?|
            Legends of the Hidden Temple|Double Dare|Guts|Figure It Out|Nick Arcade|Fun House
        """.trimIndent(),
    ),
    words(
        WordCategory.TV_SHOWS,
        WordLevel.MEDIUM,
        """
            The Price Is Right|Wheel of Fortune|Jeopardy!|Family Feud|Who Wants to Be a Millionaire?|Deal or No Deal|
            The Weakest Link|The Chase|Countdown|Only Connect|Pointless|Catchphrase|
            Blockbusters|Password|Pyramid|Match Game|Win, Lose or Draw|Beat the Clock|
            You Bet Your Life|What's My Line?|To Tell the Truth|I've Got a Secret|Name That Tune|Press Your Luck|
            Let's Make a Deal|Celebrity Squares|The Crystal Maze|Fort Boyard|Gladiators|Robot Wars
        """.trimIndent(),
    ),
    words(
        WordCategory.TV_SHOWS,
        WordLevel.HARD,
        """
            American Ninja Warrior|Wipeout|Ninja Warrior|Ultimate Beastmaster|Minute to Win It|The Floor Is Lava|
            Hole in the Wall|The Cube|Supermarket Sweep|Shop 'til You Drop|Finders Keepers|Scavengers|
            The Amazing Race|Survivor|Eco-Challenge|The Great British Bake Off|MasterChef Junior|Chopped Junior|
            Top Chef Junior|Is It Cake?|Nailed It!|Cake Boss|Cupcake Wars|Ace of Cakes|
            Lego Masters|Making It|Craft Wars|All That|The Amanda Show|Kenan & Kel
        """.trimIndent(),
    ),
    words(
        WordCategory.TV_SHOWS,
        WordLevel.EXPERT,
        """
            Doctor Who|Star Trek|Star Trek: The Next Generation|Star Trek: Voyager|Stargate SG-1|Lost in Space|
            Voyage to the Bottom of the Sea|Land of the Giants|The Time Tunnel|Space: 1999|Thunderbirds|Captain Scarlet and the Mysterons|
            Stingray|Space Patrol|The Tomorrow People|The Sarah Jane Adventures|The Adventures of Brisco County, Jr.|The Adventures of Sinbad|
            The New Adventures of Robin Hood|The Famous Five|The Adventures of Pete & Pete|Round the Twist|The Saddle Club|The Secret World of Alex Mack|
            Ocean Girl|H2O: Just Add Water|Mako Mermaids|The Girl from Tomorrow|The Boy from Andromeda|The Odyssey Canadian series
        """.trimIndent(),
    ),
).flatten()
