package com.brink.podcast.ui.onboarding

data class OnboardingShow(
    val id: String,
    val title: String,
    val author: String,
    val feedUrl: String,
    val artworkUrl: String = "",
    val topicId: String,
)

data class OnboardingTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val shows: List<OnboardingShow>,
)

object OnboardingStarterCatalog {
    val topics: List<OnboardingTopic> = listOf(
        OnboardingTopic(
            id = "tech",
            title = "Tech",
            subtitle = "Waveform · Acquired · Vergecast",
            shows = listOf(
                OnboardingShow(
                    id = "waveform",
                    title = "Waveform: The MKBHD Podcast",
                    author = "Vox Media Podcast Network",
                    feedUrl = "https://feeds.megaphone.fm/STU4418364045",
                    topicId = "tech",
                ),
                OnboardingShow(
                    id = "acquired",
                    title = "Acquired",
                    author = "Ben Gilbert & David Rosenthal",
                    feedUrl = "https://feeds.transistor.fm/acquired",
                    topicId = "tech",
                ),
                OnboardingShow(
                    id = "vergecast",
                    title = "The Vergecast",
                    author = "The Verge",
                    feedUrl = "https://feeds.megaphone.fm/vergecast",
                    topicId = "tech",
                ),
                OnboardingShow(
                    id = "allin",
                    title = "All-In Podcast",
                    author = "Chamath, Jason, Sacks & Friedberg",
                    feedUrl = "https://feeds.libsyn.com/254861/rss",
                    topicId = "tech",
                ),
                OnboardingShow(
                    id = "hardfork",
                    title = "Hard Fork",
                    author = "The New York Times",
                    feedUrl = "https://feeds.simplecast.com/l2i9YnTd",
                    topicId = "tech",
                ),
            ),
        ),
        OnboardingTopic(
            id = "design",
            title = "Design",
            subtitle = "99% Invisible · Design Better",
            shows = listOf(
                OnboardingShow(
                    id = "99pi",
                    title = "99% Invisible",
                    author = "Roman Mars · SiriusXM",
                    feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
                    topicId = "design",
                ),
                OnboardingShow(
                    id = "peptalk",
                    title = "Creative Pep Talk",
                    author = "Andy J. Pizza",
                    feedUrl = "https://feeds.megaphone.fm/creativepeptalk",
                    topicId = "design",
                ),
                OnboardingShow(
                    id = "designbetter",
                    title = "Design Better",
                    author = "The Curiosity Department",
                    feedUrl = "https://feeds.simplecast.com/1s_4a58n",
                    topicId = "design",
                ),
                OnboardingShow(
                    id = "designmatters",
                    title = "Design Matters",
                    author = "Debbie Millman",
                    feedUrl = "https://feeds.megaphone.fm/designmatters",
                    topicId = "design",
                ),
                OnboardingShow(
                    id = "diveclub",
                    title = "Dive Club",
                    author = "Ridd",
                    feedUrl = "https://feeds.transistor.fm/dive-club",
                    topicId = "design",
                ),
            ),
        ),
        OnboardingTopic(
            id = "business",
            title = "Business",
            subtitle = "Daily Brief · Odd Lots · Unhedged",
            shows = listOf(
                OnboardingShow(
                    id = "dailybrief",
                    title = "The Daily Brief",
                    author = "Zerodha Markets",
                    feedUrl = "https://anchor.fm/s/f6e33f28/podcast/rss",
                    topicId = "business",
                ),
                OnboardingShow(
                    id = "oddlots",
                    title = "Odd Lots",
                    author = "Bloomberg",
                    feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/8a94442e-5a74-4fa2-8b8d-ae27003a8d6b/982f5071-765c-403d-969d-ae27003a8d83/podcast.rss",
                    topicId = "business",
                ),
                OnboardingShow(
                    id = "unhedged",
                    title = "Unhedged",
                    author = "Financial Times",
                    feedUrl = "https://rss.acast.com/unhedged",
                    topicId = "business",
                ),
                OnboardingShow(
                    id = "founders",
                    title = "Founders",
                    author = "David Senra",
                    feedUrl = "https://feeds.transistor.fm/founders",
                    topicId = "business",
                ),
                OnboardingShow(
                    id = "mfm",
                    title = "My First Million",
                    author = "Sam Parr & Shaan Puri",
                    feedUrl = "https://feeds.megaphone.fm/HS2300184645",
                    topicId = "business",
                ),
            ),
        ),
        OnboardingTopic(
            id = "science",
            title = "Science",
            subtitle = "Radiolab · Huberman · Ologies",
            shows = listOf(
                OnboardingShow(
                    id = "radiolab",
                    title = "Radiolab",
                    author = "WNYC Studios",
                    feedUrl = "https://feeds.simplecast.com/EmVW7VGp",
                    topicId = "science",
                ),
                OnboardingShow(
                    id = "huberman",
                    title = "Huberman Lab",
                    author = "Scicomm Media",
                    feedUrl = "https://feeds.megaphone.fm/hubermanlab",
                    topicId = "science",
                ),
                OnboardingShow(
                    id = "ologies",
                    title = "Ologies with Alie Ward",
                    author = "Alie Ward",
                    feedUrl = "https://feeds.simplecast.com/FO6kxYGj",
                    topicId = "science",
                ),
                OnboardingShow(
                    id = "lex",
                    title = "Lex Fridman Podcast",
                    author = "Lex Fridman",
                    feedUrl = "https://lexfridman.com/feed/podcast/",
                    topicId = "science",
                ),
                OnboardingShow(
                    id = "sciencevs",
                    title = "Science Vs",
                    author = "Spotify Studios",
                    feedUrl = "https://feeds.megaphone.fm/sciencevs",
                    topicId = "science",
                ),
            ),
        ),
        OnboardingTopic(
            id = "news",
            title = "News",
            subtitle = "The Daily · Explained · Pivot",
            shows = listOf(
                OnboardingShow(
                    id = "thedaily",
                    title = "The Daily",
                    author = "The New York Times",
                    feedUrl = "https://feeds.simplecast.com/54nAGcIl",
                    topicId = "news",
                ),
                OnboardingShow(
                    id = "explained",
                    title = "Today, Explained",
                    author = "Vox",
                    feedUrl = "https://feeds.megaphone.fm/VMP5705694065",
                    topicId = "news",
                ),
                OnboardingShow(
                    id = "upfirst",
                    title = "Up First",
                    author = "NPR",
                    feedUrl = "https://feeds.npr.org/510318/podcast.xml",
                    topicId = "news",
                ),
                OnboardingShow(
                    id = "economist",
                    title = "The Intelligence",
                    author = "The Economist",
                    feedUrl = "https://rss.acast.com/theintelligencepodcast",
                    topicId = "news",
                ),
                OnboardingShow(
                    id = "pivot",
                    title = "Pivot",
                    author = "Kara Swisher & Scott Galloway",
                    feedUrl = "https://feeds.megaphone.fm/pivot",
                    topicId = "news",
                ),
            ),
        ),
        OnboardingTopic(
            id = "culture",
            title = "Culture",
            subtitle = "Decoder · Song Exploder",
            shows = listOf(
                OnboardingShow(
                    id = "decoder",
                    title = "Decoder with Nilay Patel",
                    author = "The Verge",
                    feedUrl = "https://feeds.megaphone.fm/recodedecode",
                    topicId = "culture",
                ),
                OnboardingShow(
                    id = "searchengine",
                    title = "Search Engine",
                    author = "PJ Vogt",
                    feedUrl = "https://feeds.megaphone.fm/search-engine",
                    topicId = "culture",
                ),
                OnboardingShow(
                    id = "songexploder",
                    title = "Song Exploder",
                    author = "Hrishikesh Hirway",
                    feedUrl = "https://feeds.megaphone.fm/songexploder",
                    topicId = "culture",
                ),
                OnboardingShow(
                    id = "freakonomics",
                    title = "Freakonomics Radio",
                    author = "Freakonomics Radio Network",
                    feedUrl = "https://feeds.simplecast.com/Y8lFb__9",
                    topicId = "culture",
                ),
                OnboardingShow(
                    id = "ezra",
                    title = "The Ezra Klein Show",
                    author = "The New York Times",
                    feedUrl = "https://feeds.simplecast.com/82FI35Px",
                    topicId = "culture",
                ),
            ),
        ),
    )

    val allShowsByFeed: Map<String, OnboardingShow> =
        topics.flatMap { it.shows }.associateBy { it.feedUrl }
}

private val OpmlXmlUrlRegex = Regex("""xmlUrl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

internal fun parseOpmlFeedUrls(opmlContent: String): List<String> =
    OpmlXmlUrlRegex.findAll(opmlContent)
        .map { it.groupValues[1].trim() }
        .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
        .distinct()
        .toList()
