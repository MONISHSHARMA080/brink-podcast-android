package com.brink.podcast.ui.onboarding

private fun topicTruecrime(): OnboardingTopic = OnboardingTopic(
    id = "truecrime",
    title = "True Crime",
    subtitle = "Crime Junkie · Serial · Darknet Diaries",
    genreKeywords = listOf("true crime", "crime"),
    shows = listOf(
        curatedOnboardingShow(
            id = "crimejunkie",
            title = "Crime Junkie",
            author = "audiochuck",
            feedUrl = "https://feeds.simplecast.com/qm_9xx0g",
            appleId = "1322200189",
            artworkPath = "Podcasts126/v4/8c/35/04/8c350430-2fbf-98d0-0a25-00b76550ffeb/mza_13445204151221888086.jpg/300x300bb" +
                ".jpg",
            topicId = "truecrime",
        ),
        curatedOnboardingShow(
            id = "darknetdiaries",
            title = "Darknet Diaries",
            author = "Jack Rhysider",
            feedUrl = "https://feeds.megaphone.fm/darknetdiaries",
            appleId = "1296350485",
            artworkPath = "Podcasts122/v4/3a/80/a7/3a80a7db-5620-f77b-9935-016e61cc2fbc/mza_9399859904175514567.jpg/300x300bb." +
                "jpg",
            topicId = "truecrime",
        ),
        curatedOnboardingShow(
            id = "serial",
            title = "Serial",
            author = "Serial Productions",
            feedUrl = "https://feeds.simplecast.com/xl36XBC2",
            appleId = "917918570",
            artworkPath = "Podcasts221/v4/9a/fb/87/9afb8760-0e05-2b3e-24a2-7e14cce74570/mza_14816055607064169808.jpg/300x300bb" +
                ".jpg",
            topicId = "truecrime",
        ),
        curatedOnboardingShow(
            id = "criminal",
            title = "Criminal",
            author = "Vox Media Podcast Network",
            feedUrl = "https://feeds.megaphone.fm/VMP7924982625",
            appleId = "809264944",
            artworkPath = "Podcasts221/v4/bd/98/22/bd9822cc-b8e0-59de-5809-45926a0ee5f3/mza_2331604259390110897.jpeg/300x300bb" +
                ".jpg",
            topicId = "truecrime",
        ),
        curatedOnboardingShow(
            id = "casefile",
            title = "Casefile True Crime",
            author = "Casefile Presents",
            feedUrl = "https://audioboom.com/channels/4997220.rss",
            appleId = "998568017",
            artworkPath = "Podcasts221/v4/32/81/a3/3281a345-6fa5-1d0d-b0bc-f02b0850a0ae/mza_17562537467118278179.jpeg/300x300b" +
                "b.jpg",
            topicId = "truecrime",
        ),
    ),
)

private fun topicSociety(): OnboardingTopic = OnboardingTopic(
    id = "society",
    title = "Society & Self",
    subtitle = "Diary Of A CEO · Hidden Brain · Modern Wisdom",
    genreKeywords = listOf("society", "self-improvement", "philosophy", "relationships", "personal journals"),
    shows = listOf(
        curatedOnboardingShow(
            id = "doac",
            title = "The Diary Of A CEO",
            author = "Steven Bartlett",
            feedUrl = "https://feeds.megaphone.fm/thediaryofaceo",
            appleId = "1291423644",
            artworkPath = "Podcasts221/v4/69/af/0d/69af0ddd-1e0f-7ae3-c84b-88f18e31ad0c/mza_14445920128472365296.png/300x300bb" +
                ".jpg",
            topicId = "society",
        ),
        curatedOnboardingShow(
            id = "hiddenbrain",
            title = "Hidden Brain",
            author = "Hidden Brain",
            feedUrl = "https://feeds.simplecast.com/kwWc0lhf",
            appleId = "1028908750",
            artworkPath = "Podcasts221/v4/e2/18/b8/e218b838-b790-3a33-441f-c3772d9abbbf/mza_6896085647855199484.jpg/300x300bb." +
                "jpg",
            topicId = "society",
        ),
        curatedOnboardingShow(
            id = "modernwisdom",
            title = "Modern Wisdom",
            author = "Chris Williamson",
            feedUrl = "https://feeds.megaphone.fm/modernwisdom",
            appleId = "1347973549",
            artworkPath = "Podcasts221/v4/7f/73/99/7f739968-f65e-f679-d1fd-c727118c69f0/mza_17156407142775783271.jpg/300x300bb" +
                ".jpg",
            topicId = "society",
        ),
        curatedOnboardingShow(
            id = "timferriss",
            title = "The Tim Ferriss Show",
            author = "Tim Ferriss",
            feedUrl = "https://rss.art19.com/tim-ferriss-show",
            appleId = "863897795",
            artworkPath = "Podcasts126/v4/18/39/b4/1839b420-7aff-c501-5d0d-af2842fba013/mza_6255154260686997849.jpeg/300x300bb" +
                ".jpg",
            topicId = "society",
        ),
        curatedOnboardingShow(
            id = "onpurpose",
            title = "On Purpose with Jay Shetty",
            author = "iHeartPodcasts",
            feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/400f3c9d-4c8d-4908-8f0b-ab9" +
                "600109242/a41b390c-7804-4b23-8b4d-ab9600109250/podcast.rss",
            appleId = "1450994021",
            artworkPath = "Podcasts211/v4/94/0c/3e/940c3e8f-f666-9c41-02cf-cb4addbc9ae8/mza_14451687368642354223.jpg/300x300bb" +
                ".jpg",
            topicId = "society",
        ),
    ),
)

private fun topicTvfilm(): OnboardingTopic = OnboardingTopic(
    id = "tvfilm",
    title = "TV & Film",
    subtitle = "The Rewatchables · Blank Check · The Big Picture",
    genreKeywords = listOf("tv", "film", "movies", "cinema"),
    shows = listOf(
        curatedOnboardingShow(
            id = "rewatchables",
            title = "The Rewatchables",
            author = "The Ringer",
            feedUrl = "https://feeds.megaphone.fm/the-rewatchables",
            appleId = "1268527882",
            artworkPath = "Podcasts211/v4/99/63/f5/9963f58d-1bc5-9bed-b1bb-254711ab4d6b/mza_11356609841155522187.jpg/300x300bb" +
                ".jpg",
            topicId = "tvfilm",
        ),
        curatedOnboardingShow(
            id = "blankcheck",
            title = "Blank Check with Griffin & David",
            author = "Blank Check",
            feedUrl = "https://feeds.acast.com/public/shows/6ac4309aaef0446505856133",
            appleId = "981330533",
            artworkPath = "Podcasts211/v4/9e/dc/a2/9edca279-2375-e939-1f16-7ef6cce8a2c1/mza_8895145708975523992.jpeg/300x300bb" +
                ".jpg",
            topicId = "tvfilm",
        ),
        curatedOnboardingShow(
            id = "bigpicture",
            title = "The Big Picture",
            author = "The Ringer",
            feedUrl = "https://feeds.megaphone.fm/the-big-picture",
            appleId = "1439252196",
            artworkPath = "Podcasts221/v4/2c/85/ad/2c85ad9c-9bea-7d3e-2241-bec055aa1306/mza_1509363862355688621.jpg/300x300bb." +
                "jpg",
            topicId = "tvfilm",
        ),
        curatedOnboardingShow(
            id = "kermode",
            title = "Kermode & Mayo's Take",
            author = "Sony Music Entertainment",
            feedUrl = "https://rss.pdrl.fm/a16f7d/feeds.megaphone.fm/kermodeandmayo",
            appleId = "1616559297",
            artworkPath = "Podcasts221/v4/30/fb/69/30fb6958-be28-498f-cee0-efd3cfcc48cc/mza_4325218629693176210.jpeg/300x300bb" +
                ".jpg",
            topicId = "tvfilm",
        ),
        curatedOnboardingShow(
            id = "empirefilm",
            title = "The Empire Film Podcast",
            author = "Bauer Media",
            feedUrl = "https://rss.podplaystudio.com/1209.xml",
            appleId = "507987292",
            artworkPath = "Podcasts211/v4/42/aa/3f/42aa3ff8-6155-9d64-7fd5-a0225fcb94ec/mza_3079580862107270197.jpeg/300x300bb" +
                ".jpg",
            topicId = "tvfilm",
        ),
    ),
)

private fun topicMusic(): OnboardingTopic = OnboardingTopic(
    id = "music",
    title = "Music",
    subtitle = "Switched on Pop · Dissect · All Songs Considered",
    genreKeywords = listOf("music"),
    shows = listOf(
        curatedOnboardingShow(
            id = "switchedonpop",
            title = "Switched on Pop",
            author = "Vox Media Podcast Network",
            feedUrl = "https://feeds.megaphone.fm/switchedonpop",
            appleId = "934552872",
            artworkPath = "Podcasts211/v4/d0/23/60/d02360bb-d259-0b5a-9a36-191fc0b9ada7/mza_16956768187482662583.jpeg/300x300b" +
                "b.jpg",
            topicId = "music",
        ),
        curatedOnboardingShow(
            id = "dissect",
            title = "Dissect",
            author = "Spotify Studios",
            feedUrl = "https://feeds.megaphone.fm/dissectwide",
            appleId = "1143845868",
            artworkPath = "Podcasts221/v4/3e/d8/f5/3ed8f5f4-4113-9049-ddf9-6900d2d2969d/mza_6863756797238193337.jpg/300x300bb." +
                "jpg",
            topicId = "music",
        ),
        curatedOnboardingShow(
            id = "allsongs",
            title = "All Songs Considered",
            author = "NPR",
            feedUrl = "https://feeds.npr.org/g-s1-111189/podcast.xml",
            appleId = "1880097970",
            artworkPath = "Podcasts221/v4/e4/30/c7/e430c7ba-8238-42fa-cbb4-7d748183bae9/mza_11511152602027812103.jpg/300x300bb" +
                ".jpg",
            topicId = "music",
        ),
        curatedOnboardingShow(
            id = "strongsongs",
            title = "Strong Songs",
            author = "Kirk Hamilton",
            feedUrl = "https://feeds.strongsongspodcast.com/main",
            appleId = "1443417194",
            artworkPath = "Podcasts112/v4/92/6c/21/926c2126-9a3e-1721-8a2a-b56828588ecc/mza_2461144758927510644.jpg/300x300bb." +
                "jpg",
            topicId = "music",
        ),
        curatedOnboardingShow(
            id = "popcast",
            title = "Popcast",
            author = "The New York Times",
            feedUrl = "https://feeds.simplecast.com/TzbxCT1l",
            appleId = "120315823",
            artworkPath = "Podcasts211/v4/ed/61/f3/ed61f32a-d457-8cda-3444-d4c6bece6e33/mza_11706990639249263276.jpg/300x300bb" +
                ".jpg",
            topicId = "music",
        ),
    ),
)

private fun topicEducation(): OnboardingTopic = OnboardingTopic(
    id = "education",
    title = "Education",
    subtitle = "Stuff You Should Know · TED Radio Hour · No Stupid Questions",
    genreKeywords = listOf("education", "learning", "courses", "how to", "language"),
    shows = listOf(
        curatedOnboardingShow(
            id = "sysk",
            title = "Stuff You Should Know",
            author = "iHeartPodcasts",
            feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/a91018a4-ea4f-4130-bf55-ae2" +
                "70180c327/44710ecc-10bb-48d1-93c7-ae270180c33e/podcast.rss",
            appleId = "278981407",
            artworkPath = "Podcasts221/v4/aa/82/91/aa82912f-23ee-6f6a-583c-a4e993164d0e/mza_12111158076643383507.jpg/300x300bb" +
                ".jpg",
            topicId = "education",
        ),
        curatedOnboardingShow(
            id = "tedradio",
            title = "TED Radio Hour",
            author = "NPR",
            feedUrl = "https://feeds.npr.org/510298/podcast.xml",
            appleId = "523121474",
            artworkPath = "Podcasts221/v4/94/ea/88/94ea8879-e7f2-378c-231c-c041c7b295b5/mza_9110350352446077100.jpg/300x300bb." +
                "jpg",
            topicId = "education",
        ),
        curatedOnboardingShow(
            id = "nostupidquestions",
            title = "No Stupid Questions",
            author = "Freakonomics Radio Network",
            feedUrl = "https://feeds.simplecast.com/dfh_verV",
            appleId = "1510056899",
            artworkPath = "Podcasts126/v4/50/a2/94/50a29418-2e25-60a1-ee30-de2c9a964d5e/mza_16758140357555725276.jpg/300x300bb" +
                ".jpg",
            topicId = "education",
        ),
        curatedOnboardingShow(
            id = "happinesslab",
            title = "The Happiness Lab",
            author = "Pushkin Industries",
            feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/96c5c41e-0bc8-4661-b184-ae3" +
                "2006cd726/d623ef0b-3fee-4c26-b815-ae32006cd739/podcast.rss",
            appleId = "1474245040",
            artworkPath = "Podcasts221/v4/93/a9/67/93a967fb-d2c2-e25a-a948-fd196d536269/mza_13742353390720757054.jpg/300x300bb" +
                ".jpg",
            topicId = "education",
        ),
        curatedOnboardingShow(
            id = "cautionarytales",
            title = "Cautionary Tales",
            author = "Pushkin Industries",
            feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/c0ae8c6e-22f0-4e9b-ac1c-ae3" +
                "90037ac53/7f5a4714-6b10-4ccf-a424-ae390037ac70/podcast.rss",
            appleId = "1484511465",
            artworkPath = "Podcasts122/v4/06/02/84/06028448-771b-33bc-aa09-6f8ff5403845/mza_10542795652437011877.jpg/300x300bb" +
                ".jpg",
            topicId = "education",
        ),
    ),
)

private fun topicFiction(): OnboardingTopic = OnboardingTopic(
    id = "fiction",
    title = "Fiction",
    subtitle = "Welcome to Night Vale · LeVar Burton Reads · Midnight Burger",
    genreKeywords = listOf("fiction", "drama", "sci-fi", "science fiction"),
    shows = listOf(
        curatedOnboardingShow(
            id = "nightvale",
            title = "Welcome to Night Vale",
            author = "Night Vale Presents",
            feedUrl = "https://feeds.simplecast.com/byk9wCEi",
            appleId = "536258179",
            artworkPath = "Podcasts211/v4/be/28/8d/be288d7f-b604-8fa0-4da6-ad7c331d1680/mza_9522644403683950291.jpg/300x300bb." +
                "jpg",
            topicId = "fiction",
        ),
        curatedOnboardingShow(
            id = "levarburton",
            title = "LeVar Burton Reads",
            author = "SiriusXM Podcasts",
            feedUrl = "https://feeds.simplecast.com/LDNgBXht",
            appleId = "1244649384",
            artworkPath = "Podcasts126/v4/5b/a9/12/5ba9124a-eb6d-6fcc-bd8e-75de88b73517/mza_5106699898373276155.jpg/300x300bb." +
                "jpg",
            topicId = "fiction",
        ),
        curatedOnboardingShow(
            id = "magnus",
            title = "The Magnus Archives",
            author = "Rusty Quill",
            feedUrl = "https://feeds.acast.com/public/shows/b6085bcd-3542-4a43-b6a8-021e3fd251b8",
            appleId = "1095138637",
            artworkPath = "Podcasts115/v4/01/2b/f6/012bf6cf-da73-11a8-4666-d65ad58dcea5/mza_1748774726906212092.jpg/300x300bb." +
                "jpg",
            topicId = "fiction",
        ),
        curatedOnboardingShow(
            id = "midnightburger",
            title = "Midnight Burger",
            author = "Midnight Burger",
            feedUrl = "https://feeds.megaphone.fm/GLSS8724189069",
            appleId = "1537653218",
            artworkPath = "Podcasts211/v4/c9/78/c6/c978c676-3f83-d8dd-b4dc-e4af52c6d378/mza_14142057309899933175.jpeg/300x300b" +
                "b.jpg",
            topicId = "fiction",
        ),
        curatedOnboardingShow(
            id = "limetown",
            title = "Limetown",
            author = "Two-Up",
            feedUrl = "https://feeds.megaphone.fm/PPY5621646923",
            appleId = "1024247322",
            artworkPath = "Podcasts221/v4/19/3c/09/193c09e1-2220-c42b-7c44-c9c5509751c6/mza_16724866373893486747.jpeg/300x300b" +
                "b.jpg",
            topicId = "fiction",
        ),
    ),
)

private fun topicLeisure(): OnboardingTopic = OnboardingTopic(
    id = "leisure",
    title = "Gaming & Leisure",
    subtitle = "Triple Click · Into The Aether · Giant Bombcast",
    genreKeywords = listOf("leisure", "video games", "games", "hobbies", "automotive", "aviation", "crafts"),
    shows = listOf(
        curatedOnboardingShow(
            id = "tripleclick",
            title = "Triple Click",
            author = "Maximum Fun",
            feedUrl = "https://feeds.simplecast.com/6WD3bDj7",
            appleId = "1507834679",
            artworkPath = "Podcasts211/v4/6f/fe/dd/6ffedd89-9fe7-506e-f0cf-5b8f11086211/mza_15027410562939629576.jpg/300x300bb" +
                ".jpg",
            topicId = "leisure",
        ),
        curatedOnboardingShow(
            id = "intotheaether",
            title = "Into The Aether",
            author = "Brendon Bigley & Stephen Hilger",
            feedUrl = "https://feeds.transistor.fm/intotheaether",
            appleId = "1415546090",
            artworkPath = "Podcasts221/v4/36/e5/7b/36e57b43-e3ee-773f-b4ec-46ed5cea2f6a/mza_485871478997087079.jpg/300x300bb.jpg",
            topicId = "leisure",
        ),
        curatedOnboardingShow(
            id = "giantbombcast",
            title = "Giant Bombcast",
            author = "Giant Bomb",
            feedUrl = "https://www.spreaker.com/show/5928697/episodes/feed",
            appleId = "274450056",
            artworkPath = "Podcasts211/v4/83/85/0c/83850c00-c58b-caf4-1054-3da7a017176b/mza_4147593309275125891.jpg/300x300bb." +
                "jpg",
            topicId = "leisure",
        ),
        curatedOnboardingShow(
            id = "kindafunny",
            title = "Kinda Funny Games Daily",
            author = "Kinda Funny",
            feedUrl = "https://feeds.megaphone.fm/kindafunnygamesdaily",
            appleId = "1247343210",
            artworkPath = "Podcasts122/v4/6d/99/43/6d99438d-3f7c-4449-f77e-cf70123b0ce8/mza_9547249688201563314.jpg/300x300bb." +
                "jpg",
            topicId = "leisure",
        ),
        curatedOnboardingShow(
            id = "sacredsymbols",
            title = "Sacred Symbols",
            author = "Last Stand Media",
            feedUrl = "https://feeds.megaphone.fm/STU5682506591",
            appleId = "1406231151",
            artworkPath = "Podcasts211/v4/07/dc/00/07dc00ea-a29f-674b-4bed-3cfbafdd972b/mza_1258256692635987314.jpg/300x300bb." +
                "jpg",
            topicId = "leisure",
        ),
    ),
)

private fun topicSpirituality(): OnboardingTopic = OnboardingTopic(
    id = "spirituality",
    title = "Spirituality",
    subtitle = "10% Happier · On Being · Tara Brach",
    genreKeywords = listOf("religion", "spirituality", "buddhism", "christianity", "hinduism", "islam", "judaism", "mindfulness"),
    shows = listOf(
        curatedOnboardingShow(
            id = "tenpercent",
            title = "10% Happier with Dan Harris",
            author = "Dan Harris",
            feedUrl = "https://rss.libsyn.com/shows/570160/destinations/4933335.xml",
            appleId = "1087147821",
            artworkPath = "Podcasts211/v4/79/04/87/79048703-d88c-acc2-c319-a8f2534b9ae5/mza_15018160844227259170.jpg/300x300bb" +
                ".jpg",
            topicId = "spirituality",
        ),
        curatedOnboardingShow(
            id = "onbeing",
            title = "On Being with Krista Tippett",
            author = "On Being Studios",
            feedUrl = "https://feeds.simplecast.com/AuAxH_Bf",
            appleId = "150892556",
            artworkPath = "Podcasts221/v4/0a/c6/53/0ac65311-3ff7-44f7-fd5e-652e84d34cf1/mza_10791381164333289979.jpg/300x300bb" +
                ".jpg",
            topicId = "spirituality",
        ),
        curatedOnboardingShow(
            id = "tarabrach",
            title = "Tara Brach",
            author = "Tara Brach",
            feedUrl = "https://rss.libsyn.com/shows/43741/destinations/138667.xml",
            appleId = "265264862",
            artworkPath = "Podcasts221/v4/4a/06/0b/4a060b65-53e5-ba65-9a83-72d7a90ad58b/mza_15280653219550849334.jpg/300x300bb" +
                ".jpg",
            topicId = "spirituality",
        ),
        curatedOnboardingShow(
            id = "bibleinayear",
            title = "The Bible in a Year",
            author = "Ascension",
            feedUrl = "https://feeds.fireside.fm/bibleinayear/rss",
            appleId = "1539568321",
            artworkPath = "Podcasts116/v4/ca/87/e0/ca87e07d-9d97-a433-1dc9-55dcfbd54f17/mza_9875864189557480350.jpg/300x300bb." +
                "jpg",
            topicId = "spirituality",
        ),
        curatedOnboardingShow(
            id = "ramdass",
            title = "Ram Dass Here and Now",
            author = "Be Here Now Network",
            feedUrl = "https://rss.art19.com/ram-dass-here-and-now",
            appleId = "518366323",
            artworkPath = "Podcasts211/v4/17/32/0f/17320f80-43de-9e4e-fd37-619106349f60/mza_11047411987024469405.jpeg/300x300b" +
                "b.jpg",
            topicId = "spirituality",
        ),
    ),
)

private fun topicKidsfamily(): OnboardingTopic = OnboardingTopic(
    id = "kidsfamily",
    title = "Kids & Family",
    subtitle = "Wow in the World · Brains On! · Greeking Out",
    genreKeywords = listOf("kids", "family", "parenting", "stories for kids"),
    shows = listOf(
        curatedOnboardingShow(
            id = "wowintheworld",
            title = "Wow in the World",
            author = "Wondery",
            feedUrl = "https://rss.art19.com/wow-in-the-world",
            appleId = "1233834541",
            artworkPath = "Podcasts211/v4/4c/b0/4a/4cb04a06-4e0a-d534-2a28-3f2fb37fa14e/mza_14610475686329584932.jpeg/300x300b" +
                "b.jpg",
            topicId = "kidsfamily",
        ),
        curatedOnboardingShow(
            id = "brainson",
            title = "Brains On!",
            author = "American Public Media",
            feedUrl = "https://feeds.megaphone.fm/LEME2532531912",
            appleId = "703720228",
            artworkPath = "Podcasts221/v4/28/14/c4/2814c4e6-2a38-2c39-c51d-856a7cedf5c2/mza_16583140825824530982.jpeg/300x300b" +
                "b.jpg",
            topicId = "kidsfamily",
        ),
        curatedOnboardingShow(
            id = "greekingout",
            title = "Greeking Out",
            author = "National Geographic Kids",
            feedUrl = "https://feeds.simplecast.com/BB0tfiQq",
            appleId = "1483233279",
            artworkPath = "Podcasts211/v4/a7/2b/1f/a72b1f6e-4890-eed2-a45a-a9d45dd17a03/mza_9235986973657758980.jpg/300x300bb." +
                "jpg",
            topicId = "kidsfamily",
        ),
        curatedOnboardingShow(
            id = "circleround",
            title = "Circle Round",
            author = "WBUR",
            feedUrl = "https://rss.wbur.org/circleround/podcast",
            appleId = "1246443751",
            artworkPath = "Podcasts221/v4/54/38/74/543874b1-821b-9e11-6f5d-965d2f0c5245/mza_218851255204087494.jpg/300x300bb.jpg",
            topicId = "kidsfamily",
        ),
        curatedOnboardingShow(
            id = "storypirates",
            title = "Story Pirates",
            author = "Story Pirates",
            feedUrl = "https://feeds.megaphone.fm/LEME2692268862",
            appleId = "719585944",
            artworkPath = "Podcasts221/v4/7e/c5/a4/7ec5a4a0-e15b-5f18-2bbf-c938422d5a91/mza_585367830962260322.png/300x300bb.jpg",
            topicId = "kidsfamily",
        ),
    ),
)

internal fun buildMoreOnboardingTopics(): List<OnboardingTopic> = listOf(
    topicTruecrime(),
    topicSociety(),
    topicTvfilm(),
    topicMusic(),
    topicEducation(),
    topicFiction(),
    topicLeisure(),
    topicSpirituality(),
    topicKidsfamily(),
)
