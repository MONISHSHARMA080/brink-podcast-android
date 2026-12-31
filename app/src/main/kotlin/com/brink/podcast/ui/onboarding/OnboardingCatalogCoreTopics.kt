package com.brink.podcast.ui.onboarding

private const val ART_PREFIX = "https://is1-ssl.mzstatic.com/image/thumb/"

internal fun curatedOnboardingShow(
    id: String,
    title: String,
    author: String,
    feedUrl: String,
    appleId: String,
    artworkPath: String,
    topicId: String,
): OnboardingShow = OnboardingShow(
    id = id,
    title = title,
    author = author,
    feedUrl = feedUrl,
    appleId = appleId,
    artworkUrl = ART_PREFIX + artworkPath,
    topicId = topicId,
)

private fun topicTech(): OnboardingTopic = OnboardingTopic(
    id = "tech",
    title = "Tech",
    subtitle = "Waveform · Acquired · Hard Fork",
    genreKeywords = listOf("technology", "tech"),
    shows = listOf(
        curatedOnboardingShow(
            id = "waveform",
            title = "Waveform: The MKBHD Podcast",
            author = "Vox Media Podcast Network",
            feedUrl = "https://feeds.megaphone.fm/STU4418364045",
            appleId = "1474429475",
            artworkPath = "Podcasts211/v4/41/05/7a/41057aba-90a5-679e-9750-05a9b05b0544/mza_18207446647865039831.jpg/300x300bb" +
                ".jpg",
            topicId = "tech",
        ),
        curatedOnboardingShow(
            id = "acquired",
            title = "Acquired",
            author = "Ben Gilbert & David Rosenthal",
            feedUrl = "https://feeds.transistor.fm/acquired",
            appleId = "1050462261",
            artworkPath = "Podcasts211/v4/a8/e1/de/a8e1deff-9f88-4e55-a541-b0dc793c0cdc/mza_11539673419613154037.jpg/300x300bb" +
                ".jpg",
            topicId = "tech",
        ),
        curatedOnboardingShow(
            id = "hardfork",
            title = "Hard Fork",
            author = "The New York Times",
            feedUrl = "https://feeds.simplecast.com/l2i9YnTd",
            appleId = "1528594034",
            artworkPath = "Podcasts221/v4/de/c5/20/dec52092-6be0-9007-875c-6aa8e690a905/mza_12490014444602578825.jpg/300x300bb" +
                ".jpg",
            topicId = "tech",
        ),
        curatedOnboardingShow(
            id = "vergecast",
            title = "The Vergecast",
            author = "The Verge",
            feedUrl = "https://feeds.megaphone.fm/vergecast",
            appleId = "430333725",
            artworkPath = "Podcasts211/v4/1d/64/cd/1d64cd45-4497-ee37-0e35-df108046d9e6/mza_781548057726205094.jpg/300x300bb.jpg",
            topicId = "tech",
        ),
        curatedOnboardingShow(
            id = "allin",
            title = "All-In Podcast",
            author = "Chamath, Jason, Sacks & Friedberg",
            feedUrl = "https://feeds.libsyn.com/254861/rss",
            appleId = "1502871393",
            artworkPath = "Podcasts124/v4/c7/d2/92/c7d292ea-44b3-47ff-2f5e-74fa5b23db6c/mza_7005270671777648882.png/300x300bb." +
                "jpg",
            topicId = "tech",
        ),
    ),
)

private fun topicBusiness(): OnboardingTopic = OnboardingTopic(
    id = "business",
    title = "Business",
    subtitle = "Odd Lots · Founders · Unhedged",
    genreKeywords = listOf("business", "investing", "entrepreneurship", "management", "marketing"),
    shows = listOf(
        curatedOnboardingShow(
            id = "oddlots",
            title = "Odd Lots",
            author = "Bloomberg",
            feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/8a94442e-5a74-4fa2-8b8d-ae2" +
                "7003a8d6b/982f5071-765c-403d-969d-ae27003a8d83/podcast.rss",
            appleId = "1056200096",
            artworkPath = "Podcasts211/v4/f3/99/6a/f3996a52-e4a4-bf0d-b7d6-e376c4058568/mza_15550359494736224565.jpg/300x300bb" +
                ".jpg",
            topicId = "business",
        ),
        curatedOnboardingShow(
            id = "founders",
            title = "Founders",
            author = "David Senra",
            feedUrl = "https://feeds.transistor.fm/founders",
            appleId = "1141877104",
            artworkPath = "Podcasts211/v4/ed/71/4f/ed714f67-f095-a4ef-f38e-d8c02300666a/mza_11432355988627368701.jpg/300x300bb" +
                ".jpg",
            topicId = "business",
        ),
        curatedOnboardingShow(
            id = "unhedged",
            title = "Unhedged",
            author = "Financial Times",
            feedUrl = "https://rss.acast.com/unhedged",
            appleId = "1691284824",
            artworkPath = "Podcasts211/v4/fe/d9/f2/fed9f2fc-6f96-d135-a361-5878698ca3c4/mza_1172847971990761957.jpeg/300x300bb" +
                ".jpg",
            topicId = "business",
        ),
        curatedOnboardingShow(
            id = "mfm",
            title = "My First Million",
            author = "Sam Parr & Shaan Puri",
            feedUrl = "https://feeds.megaphone.fm/HS2300184645",
            appleId = "1469759170",
            artworkPath = "Podcasts221/v4/2a/5e/4d/2a5e4df0-8f2f-c5c7-1be9-4d220778f967/mza_12868536899493151042.jpeg/300x300b" +
                "b.jpg",
            topicId = "business",
        ),
        curatedOnboardingShow(
            id = "planetmoney",
            title = "Planet Money",
            author = "NPR",
            feedUrl = "https://feeds.npr.org/510289/podcast.xml",
            appleId = "290783428",
            artworkPath = "Podcasts211/v4/85/df/53/85df5334-0fae-28a9-2bc4-b97b81061d0e/mza_10839245066228881011.jpg/300x300bb" +
                ".jpg",
            topicId = "business",
        ),
    ),
)

private fun topicNews(): OnboardingTopic = OnboardingTopic(
    id = "news",
    title = "News",
    subtitle = "The Daily · Today, Explained · Up First",
    genreKeywords = listOf("news", "politics", "government"),
    shows = listOf(
        curatedOnboardingShow(
            id = "thedaily",
            title = "The Daily",
            author = "The New York Times",
            feedUrl = "https://feeds.simplecast.com/54nAGcIl",
            appleId = "1200361736",
            artworkPath = "Podcasts221/v4/ab/64/66/ab6466a9-9a7d-e20e-7a3d-bc5be37d29ce/mza_15084852813176276273.jpg/300x300bb" +
                ".jpg",
            topicId = "news",
        ),
        curatedOnboardingShow(
            id = "explained",
            title = "Today, Explained",
            author = "Vox",
            feedUrl = "https://feeds.megaphone.fm/VMP5705694065",
            appleId = "1346207297",
            artworkPath = "Podcasts211/v4/57/bc/e4/57bce477-b6e7-ba7d-5bca-6289f3f32e26/mza_17986217629149107841.jpeg/300x300b" +
                "b.jpg",
            topicId = "news",
        ),
        curatedOnboardingShow(
            id = "upfirst",
            title = "Up First",
            author = "NPR",
            feedUrl = "https://feeds.npr.org/510318/podcast.xml",
            appleId = "1222114325",
            artworkPath = "Podcasts211/v4/0e/35/25/0e352569-e694-81d9-ea55-5f935981c15a/mza_1788275989855583986.png/300x300bb." +
                "jpg",
            topicId = "news",
        ),
        curatedOnboardingShow(
            id = "economist",
            title = "The Intelligence",
            author = "The Economist",
            feedUrl = "https://rss.acast.com/theintelligencepodcast",
            appleId = "1449631195",
            artworkPath = "Podcasts221/v4/63/dd/cf/63ddcf01-0ea9-b6da-72f0-67fe5bba6ff7/mza_9059330379365777168.jpeg/300x300bb" +
                ".jpg",
            topicId = "news",
        ),
        curatedOnboardingShow(
            id = "pivot",
            title = "Pivot",
            author = "Kara Swisher & Scott Galloway",
            feedUrl = "https://feeds.megaphone.fm/pivot",
            appleId = "1073226719",
            artworkPath = "Podcasts221/v4/13/22/39/1322397a-976e-3c8f-7764-91cc38d0dd70/mza_12130189257448841692.jpeg/300x300b" +
                "b.jpg",
            topicId = "news",
        ),
    ),
)

private fun topicCulture(): OnboardingTopic = OnboardingTopic(
    id = "culture",
    title = "Culture",
    subtitle = "Decoder · Search Engine · Song Exploder",
    genreKeywords = listOf("arts", "performing arts", "books", "food", "fashion", "culture"),
    shows = listOf(
        curatedOnboardingShow(
            id = "decoder",
            title = "Decoder with Nilay Patel",
            author = "The Verge",
            feedUrl = "https://feeds.megaphone.fm/recodedecode",
            appleId = "1011668648",
            artworkPath = "Podcasts211/v4/45/b2/ea/45b2ea67-03e4-2eb9-b333-fdcd9ead3f80/mza_1465024791640209731.jpg/300x300bb." +
                "jpg",
            topicId = "culture",
        ),
        curatedOnboardingShow(
            id = "searchengine",
            title = "Search Engine",
            author = "PJ Vogt",
            feedUrl = "https://feeds.megaphone.fm/search-engine",
            appleId = "1614253637",
            artworkPath = "Podcasts211/v4/90/5b/62/905b6220-b426-6e2d-b97c-9f0a16ed31c4/mza_1372109499010593679.jpeg/300x300bb" +
                ".jpg",
            topicId = "culture",
        ),
        curatedOnboardingShow(
            id = "songexploder",
            title = "Song Exploder",
            author = "Hrishikesh Hirway",
            feedUrl = "https://feeds.megaphone.fm/songexploder",
            appleId = "788236947",
            artworkPath = "Podcasts221/v4/05/7b/35/057b3588-c74c-0334-d8ef-c6b8166d4afc/mza_12324100546486323942.jpg/300x300bb" +
                ".jpg",
            topicId = "culture",
        ),
        curatedOnboardingShow(
            id = "freakonomics",
            title = "Freakonomics Radio",
            author = "Freakonomics Radio Network",
            feedUrl = "https://feeds.simplecast.com/Y8lFb__9",
            appleId = "354668519",
            artworkPath = "Podcasts115/v4/f7/0c/c5/f70cc540-ce36-d96f-b111-c970aad5505c/mza_17703422762227531425.jpg/300x300bb" +
                ".jpg",
            topicId = "culture",
        ),
        curatedOnboardingShow(
            id = "ezra",
            title = "The Ezra Klein Show",
            author = "The New York Times",
            feedUrl = "https://feeds.simplecast.com/82FI35Px",
            appleId = "1548604447",
            artworkPath = "Podcasts221/v4/9d/ca/35/9dca35d8-e7d2-7e4f-63b5-c2ff4973a3f5/mza_16891544429738729361.jpg/300x300bb" +
                ".jpg",
            topicId = "culture",
        ),
    ),
)

private fun topicDesign(): OnboardingTopic = OnboardingTopic(
    id = "design",
    title = "Design",
    subtitle = "99% Invisible · Design Better · Dive Club",
    genreKeywords = listOf("design", "visual arts", "architecture"),
    shows = listOf(
        curatedOnboardingShow(
            id = "99pi",
            title = "99% Invisible",
            author = "Roman Mars · SiriusXM",
            feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
            appleId = "394775318",
            artworkPath = "Podcasts211/v4/79/d0/35/79d035ea-9043-b43e-7380-33cd47bd968b/mza_2606971010425550919.jpg/300x300bb." +
                "jpg",
            topicId = "design",
        ),
        curatedOnboardingShow(
            id = "designbetter",
            title = "Design Better",
            author = "The Curiosity Department",
            feedUrl = "https://feeds.simplecast.com/1s_4a58n",
            appleId = "1266839739",
            artworkPath = "Podcasts221/v4/b1/49/70/b149707b-416e-a9e9-d054-34591c915424/mza_10163662345082686528.jpeg/300x300b" +
                "b.jpg",
            topicId = "design",
        ),
        curatedOnboardingShow(
            id = "peptalk",
            title = "Creative Pep Talk",
            author = "Andy J. Pizza",
            feedUrl = "https://feeds.megaphone.fm/creativepeptalk",
            appleId = "929743897",
            artworkPath = "Podcasts211/v4/57/71/6b/57716be1-f4d7-28b4-c680-aedbca8d7e61/mza_3733534962498424170.jpeg/300x300bb" +
                ".jpg",
            topicId = "design",
        ),
        curatedOnboardingShow(
            id = "designmatters",
            title = "Design Matters",
            author = "Debbie Millman",
            feedUrl = "https://feeds.megaphone.fm/designmatters",
            appleId = "328074695",
            artworkPath = "Podcasts115/v4/f5/a1/92/f5a192ba-e932-ca00-c014-6426d73931e1/mza_11459321327818220529.jpg/300x300bb" +
                ".jpg",
            topicId = "design",
        ),
        curatedOnboardingShow(
            id = "diveclub",
            title = "Dive Club",
            author = "Ridd",
            feedUrl = "https://feeds.transistor.fm/dive-club",
            appleId = "1686414242",
            artworkPath = "Podcasts211/v4/e8/95/23/e8952365-580e-36cf-6edb-f3495e6d6650/mza_17891313632392964837.jpg/300x300bb" +
                ".jpg",
            topicId = "design",
        ),
    ),
)

private fun topicScience(): OnboardingTopic = OnboardingTopic(
    id = "science",
    title = "Science",
    subtitle = "Radiolab · Ologies · Science Vs",
    genreKeywords = listOf("science", "nature", "physics", "astronomy"),
    shows = listOf(
        curatedOnboardingShow(
            id = "radiolab",
            title = "Radiolab",
            author = "WNYC Studios",
            feedUrl = "https://feeds.simplecast.com/EmVW7VGp",
            appleId = "152249110",
            artworkPath = "Podcasts211/v4/2b/b2/4d/2bb24d28-f3bb-916f-6bf3-9e125ba5219b/mza_4476298389845914795.jpg/300x300bb." +
                "jpg",
            topicId = "science",
        ),
        curatedOnboardingShow(
            id = "ologies",
            title = "Ologies with Alie Ward",
            author = "Alie Ward",
            feedUrl = "https://feeds.simplecast.com/FO6kxYGj",
            appleId = "1278815517",
            artworkPath = "Podcasts125/v4/44/4e/42/444e42f6-1ce8-1e7b-2d50-4ed506c27004/mza_18370866018545460916.jpg/300x300bb" +
                ".jpg",
            topicId = "science",
        ),
        curatedOnboardingShow(
            id = "sciencevs",
            title = "Science Vs",
            author = "Spotify Studios",
            feedUrl = "https://feeds.megaphone.fm/sciencevs",
            appleId = "1051557000",
            artworkPath = "Podcasts211/v4/62/15/18/621518e5-8eb3-392b-25a7-e7444aab86b6/mza_815589518502039493.jpg/300x300bb.jpg",
            topicId = "science",
        ),
        curatedOnboardingShow(
            id = "lex",
            title = "Lex Fridman Podcast",
            author = "Lex Fridman",
            feedUrl = "https://lexfridman.com/feed/podcast/",
            appleId = "1434243584",
            artworkPath = "Podcasts211/v4/ea/42/d7/ea42d7b1-8d4e-dd97-da5d-c508756550ca/mza_16782152345430036863.jpg/300x300bb" +
                ".jpg",
            topicId = "science",
        ),
        curatedOnboardingShow(
            id = "shortwave",
            title = "Short Wave",
            author = "NPR",
            feedUrl = "https://feeds.npr.org/510351/podcast.xml",
            appleId = "1482575855",
            artworkPath = "Podcasts221/v4/17/27/45/17274534-c924-edae-c6ca-c412724c96ae/mza_4098925705315309992.jpg/300x300bb." +
                "jpg",
            topicId = "science",
        ),
    ),
)

private fun topicComedy(): OnboardingTopic = OnboardingTopic(
    id = "comedy",
    title = "Comedy",
    subtitle = "Conan · SmartLess · Off Menu",
    genreKeywords = listOf("comedy", "improv", "stand-up"),
    shows = listOf(
        curatedOnboardingShow(
            id = "conan",
            title = "Conan O'Brien Needs A Friend",
            author = "Team Coco & Earwolf",
            feedUrl = "https://feeds.simplecast.com/dHoohVNH",
            appleId = "1438054347",
            artworkPath = "Podcasts221/v4/c6/02/8a/c6028ab7-bffd-db83-53e4-34a4ea9bef21/mza_16944101310108746053.jpg/300x300bb" +
                ".jpg",
            topicId = "comedy",
        ),
        curatedOnboardingShow(
            id = "smartless",
            title = "SmartLess",
            author = "Jason Bateman, Sean Hayes, Will Arnett",
            feedUrl = "https://feeds.simplecast.com/hNaQxRLh",
            appleId = "1521578868",
            artworkPath = "Podcasts211/v4/b1/93/5f/b1935f9f-35be-9144-e813-626bd8dabfb4/mza_4132654708551836825.jpg/300x300bb." +
                "jpg",
            topicId = "comedy",
        ),
        curatedOnboardingShow(
            id = "offmenu",
            title = "Off Menu with Ed Gamble and James Acaster",
            author = "Plosive",
            feedUrl = "https://rss.acast.com/offmenu",
            appleId = "1442950743",
            artworkPath = "Podcasts116/v4/c4/dc/de/c4dcdec7-fbea-749e-7a03-bbe27db17137/mza_4311127974403693339.jpeg/300x300bb" +
                ".jpg",
            topicId = "comedy",
        ),
        curatedOnboardingShow(
            id = "no-such-thing",
            title = "No Such Thing As A Fish",
            author = "No Such Thing As A Fish",
            feedUrl = "https://audioboom.com/channels/2399216.rss",
            appleId = "840986946",
            artworkPath = "Podcasts211/v4/6f/9b/4c/6f9b4c39-3c1a-d7c7-9264-b0ed14579e08/mza_7947053701740283670.png/300x300bb." +
                "jpg",
            topicId = "comedy",
        ),
        curatedOnboardingShow(
            id = "goodhang",
            title = "Armchair Expert",
            author = "Armchair Umbrella",
            feedUrl = "https://feeds.simplecast.com/JGE3yC0V",
            appleId = "1345682353",
            artworkPath = "Podcasts211/v4/f0/13/8f/f0138f4b-8bc3-0a64-2c11-ef566840f60f/mza_3062409012210474882.jpeg/300x300bb" +
                ".jpg",
            topicId = "comedy",
        ),
    ),
)

private fun topicSports(): OnboardingTopic = OnboardingTopic(
    id = "sports",
    title = "Sports",
    subtitle = "The Bill Simmons Podcast · Football Weekly",
    genreKeywords = listOf("sports", "cricket", "football", "soccer", "basketball"),
    shows = listOf(
        curatedOnboardingShow(
            id = "billsimmons",
            title = "The Bill Simmons Podcast",
            author = "The Ringer",
            feedUrl = "https://feeds.megaphone.fm/the-bill-simmons-podcast",
            appleId = "1043699613",
            artworkPath = "Podcasts211/v4/cc/80/7a/cc807ada-eefc-d962-fb19-514a729249ce/mza_4622982796810028676.jpg/300x300bb." +
                "jpg",
            topicId = "sports",
        ),
        curatedOnboardingShow(
            id = "footballweekly",
            title = "Football Weekly",
            author = "The Guardian",
            feedUrl = "https://www.theguardian.com/football/series/footballweekly/podcast.xml",
            appleId = "188674007",
            artworkPath = "Podcasts211/v4/13/3b/31/133b319e-f63e-e834-14c0-365b5b5b164f/mza_1139718417983416843.jpg/300x300bb." +
                "jpg",
            topicId = "sports",
        ),
        curatedOnboardingShow(
            id = "f1beyond",
            title = "F1: Beyond The Grid",
            author = "Formula 1",
            feedUrl = "https://audioboom.com/channels/4964339.rss",
            appleId = "1405972616",
            artworkPath = "Podcasts221/v4/4c/e5/2a/4ce52ae5-6cf4-dd14-212c-524bfab25f6d/mza_6368282204401067494.png/300x300bb." +
                "jpg",
            topicId = "sports",
        ),
        curatedOnboardingShow(
            id = "pardonmytake",
            title = "Pardon My Take",
            author = "Barstool Sports",
            feedUrl = "https://mcsorleys.barstoolsports.com/feed/pardon-my-take",
            appleId = "1089022756",
            artworkPath = "Podcasts221/v4/35/74/6a/35746a0c-7687-7dde-ff04-338d93e78303/mza_10377078556009223546.jpg/300x300bb" +
                ".jpg",
            topicId = "sports",
        ),
        curatedOnboardingShow(
            id = "tailenders",
            title = "Tailenders",
            author = "BBC Radio 5 Live",
            feedUrl = "https://podcasts.files.bbci.co.uk/p02pcb4w.rss",
            appleId = "1017349610",
            artworkPath = "Podcasts221/v4/3f/0f/9c/3f0f9c83-7d8c-37a7-2666-c6c416d67dfb/mza_13595139835480102287.jpg/300x300bb" +
                ".jpg",
            topicId = "sports",
        ),
    ),
)

private fun topicHistory(): OnboardingTopic = OnboardingTopic(
    id = "history",
    title = "History",
    subtitle = "The Rest Is History · Hardcore History",
    genreKeywords = listOf("history"),
    shows = listOf(
        curatedOnboardingShow(
            id = "restishistory",
            title = "The Rest Is History",
            author = "Goalhanger",
            feedUrl = "https://feeds.megaphone.fm/GLT4787413333",
            appleId = "1537788786",
            artworkPath = "Podcasts211/v4/12/e4/4e/12e44e6e-f250-0621-75c4-668fda6c48a3/mza_9347628783012573828.jpg/300x300bb." +
                "jpg",
            topicId = "history",
        ),
        curatedOnboardingShow(
            id = "hardcorehistory",
            title = "Dan Carlin's Hardcore History",
            author = "Dan Carlin",
            feedUrl = "https://feeds.feedburner.com/dancarlin/history?format=xml",
            appleId = "173001861",
            artworkPath = "Podcasts115/v4/49/b7/eb/49b7eb32-8f08-6fac-aadb-2f002131fe5f/mza_15196161972010256532.jpg/300x300bb" +
                ".jpg",
            topicId = "history",
        ),
        curatedOnboardingShow(
            id = "empire",
            title = "Empire",
            author = "Goalhanger",
            feedUrl = "https://feeds.megaphone.fm/GLT9714949272",
            appleId = "1639561921",
            artworkPath = "Podcasts221/v4/4e/14/2a/4e142a60-af0d-3f39-8cd3-5bf1ae485c77/mza_2027185649371574312.jpg/300x300bb." +
                "jpg",
            topicId = "history",
        ),
        curatedOnboardingShow(
            id = "throughline",
            title = "Throughline",
            author = "NPR",
            feedUrl = "https://feeds.npr.org/510333/podcast.xml",
            appleId = "1451109634",
            artworkPath = "Podcasts221/v4/da/c1/8e/dac18e58-b4c2-525a-2322-b4ec96ee5008/mza_3318470252564262999.jpg/300x300bb." +
                "jpg",
            topicId = "history",
        ),
        curatedOnboardingShow(
            id = "fallofciv",
            title = "Fall of Civilizations Podcast",
            author = "Paul Cooper",
            feedUrl = "https://feeds.acast.com/public/shows/fallofcivilizations",
            appleId = "1449884495",
            artworkPath = "Podcasts113/v4/0a/06/85/0a0685c1-86d4-6f5d-27e4-75e1771d0bae/mza_3060333100547218575.jpg/300x300bb." +
                "jpg",
            topicId = "history",
        ),
    ),
)

private fun topicHealth(): OnboardingTopic = OnboardingTopic(
    id = "health",
    title = "Health & Fitness",
    subtitle = "Huberman Lab · The Drive · ZOE",
    genreKeywords = listOf("health", "fitness", "nutrition", "medicine", "mental health"),
    shows = listOf(
        curatedOnboardingShow(
            id = "huberman",
            title = "Huberman Lab",
            author = "Scicomm Media",
            feedUrl = "https://feeds.megaphone.fm/hubermanlab",
            appleId = "1545953110",
            artworkPath = "Podcasts221/v4/9a/d3/19/9ad31912-0b5a-a16e-2d7c-9fd074698b9c/mza_8994222203629500925.jpg/300x300bb." +
                "jpg",
            topicId = "health",
        ),
        curatedOnboardingShow(
            id = "peterattia",
            title = "The Peter Attia Drive",
            author = "Peter Attia, MD",
            feedUrl = "https://peterattiadrive.libsyn.com/rss",
            appleId = "1400828889",
            artworkPath = "Podcasts211/v4/89/b8/c0/89b8c0bb-f65c-66ef-8b96-fffea8f0cf5f/mza_872007510196734520.png/300x300bb.jpg",
            topicId = "health",
        ),
        curatedOnboardingShow(
            id = "zoe",
            title = "ZOE Science & Nutrition",
            author = "ZOE",
            feedUrl = "https://feeds.megaphone.fm/ZOELIMITED5215836778",
            appleId = "1611216298",
            artworkPath = "Podcasts221/v4/83/21/fa/8321fa07-c424-c95e-25f8-b99d952b074e/mza_11331013497668602482.jpeg/300x300b" +
                "b.jpg",
            topicId = "health",
        ),
        curatedOnboardingShow(
            id = "feelbetter",
            title = "Feel Better, Live More",
            author = "Dr Rangan Chatterjee",
            feedUrl = "https://feeds.acast.com/public/shows/feelbetterlivemore",
            appleId = "1333552422",
            artworkPath = "Podcasts221/v4/82/14/44/8214441d-06f9-5beb-79d6-2c95ed1448cc/mza_2571811512276130369.jpg/300x300bb." +
                "jpg",
            topicId = "health",
        ),
        curatedOnboardingShow(
            id = "maintenance",
            title = "Maintenance Phase",
            author = "Aubrey Gordon & Michael Hobbes",
            feedUrl = "https://feeds.buzzsprout.com/1411126.rss",
            appleId = "1535408667",
            artworkPath = "Podcasts211/v4/d3/23/3c/d3233ce4-e1e6-710c-141a-dad45b263c7d/mza_17331100152243008221.jpg/300x300bb" +
                ".jpg",
            topicId = "health",
        ),
    ),
)

internal fun buildCoreOnboardingTopics(): List<OnboardingTopic> = listOf(
    topicTech(),
    topicBusiness(),
    topicNews(),
    topicCulture(),
    topicDesign(),
    topicScience(),
    topicComedy(),
    topicSports(),
    topicHistory(),
    topicHealth(),
)
