package com.brink.podcast.ui.onboarding

import com.brink.podcast.model.ChartPodcast

data class OnboardingShow(
    val id: String,
    val title: String,
    val author: String,
    val feedUrl: String = "",
    val appleId: String = "",
    val artworkUrl: String = "",
    val topicId: String,
) {
    val selectionKey: String
        get() = feedUrl.ifBlank { "apple:$appleId" }
}

data class OnboardingTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val genreKeywords: List<String>,
    val shows: List<OnboardingShow>,
)

object OnboardingCatalog {
    val baseTopics: List<OnboardingTopic> = listOf(
        OnboardingTopic(
            id = "tech",
            title = "Tech",
            subtitle = "Waveform · Acquired · Hard Fork",
            genreKeywords = listOf("technology", "tech"),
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
                    id = "hardfork",
                    title = "Hard Fork",
                    author = "The New York Times",
                    feedUrl = "https://feeds.simplecast.com/l2i9YnTd",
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
            ),
        ),
        OnboardingTopic(
            id = "business",
            title = "Business",
            subtitle = "Odd Lots · Founders · Unhedged",
            genreKeywords = listOf("business", "investing", "entrepreneurship", "management", "marketing"),
            shows = listOf(
                OnboardingShow(
                    id = "oddlots",
                    title = "Odd Lots",
                    author = "Bloomberg",
                    feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/" +
                        "8a94442e-5a74-4fa2-8b8d-ae27003a8d6b/982f5071-765c-403d-969d-ae27003a8d83/podcast.rss",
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
                    id = "unhedged",
                    title = "Unhedged",
                    author = "Financial Times",
                    feedUrl = "https://rss.acast.com/unhedged",
                    topicId = "business",
                ),
                OnboardingShow(
                    id = "mfm",
                    title = "My First Million",
                    author = "Sam Parr & Shaan Puri",
                    feedUrl = "https://feeds.megaphone.fm/HS2300184645",
                    topicId = "business",
                ),
                OnboardingShow(
                    id = "planetmoney",
                    title = "Planet Money",
                    author = "NPR",
                    feedUrl = "https://feeds.npr.org/510289/podcast.xml",
                    topicId = "business",
                ),
            ),
        ),
        OnboardingTopic(
            id = "news",
            title = "News",
            subtitle = "The Daily · Today, Explained · Up First",
            genreKeywords = listOf("news", "politics", "government"),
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
            subtitle = "Decoder · Search Engine · Song Exploder",
            genreKeywords = listOf("arts", "music", "tv", "film", "leisure", "fiction"),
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
        OnboardingTopic(
            id = "design",
            title = "Design",
            subtitle = "99% Invisible · Design Better · Dive Club",
            genreKeywords = listOf("design", "visual arts", "architecture"),
            shows = listOf(
                OnboardingShow(
                    id = "99pi",
                    title = "99% Invisible",
                    author = "Roman Mars · SiriusXM",
                    feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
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
                    id = "peptalk",
                    title = "Creative Pep Talk",
                    author = "Andy J. Pizza",
                    feedUrl = "https://feeds.megaphone.fm/creativepeptalk",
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
            id = "science",
            title = "Science",
            subtitle = "Radiolab · Ologies · Science Vs",
            genreKeywords = listOf("science", "nature", "physics", "astronomy"),
            shows = listOf(
                OnboardingShow(
                    id = "radiolab",
                    title = "Radiolab",
                    author = "WNYC Studios",
                    feedUrl = "https://feeds.simplecast.com/EmVW7VGp",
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
                    id = "sciencevs",
                    title = "Science Vs",
                    author = "Spotify Studios",
                    feedUrl = "https://feeds.megaphone.fm/sciencevs",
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
                    id = "shortwave",
                    title = "Short Wave",
                    author = "NPR",
                    feedUrl = "https://feeds.npr.org/510351/podcast.xml",
                    topicId = "science",
                ),
            ),
        ),
        OnboardingTopic(
            id = "comedy",
            title = "Comedy",
            subtitle = "Conan · SmartLess · Off Menu",
            genreKeywords = listOf("comedy", "improv", "stand-up"),
            shows = listOf(
                OnboardingShow(
                    id = "conan",
                    title = "Conan O'Brien Needs A Friend",
                    author = "Team Coco & Earwolf",
                    feedUrl = "https://feeds.simplecast.com/dHoohVNH",
                    topicId = "comedy",
                ),
                OnboardingShow(
                    id = "smartless",
                    title = "SmartLess",
                    author = "Jason Bateman, Sean Hayes, Will Arnett",
                    feedUrl = "https://feeds.simplecast.com/hNaQxRLh",
                    topicId = "comedy",
                ),
                OnboardingShow(
                    id = "offmenu",
                    title = "Off Menu with Ed Gamble and James Acaster",
                    author = "Plosive",
                    feedUrl = "https://rss.acast.com/offmenu",
                    topicId = "comedy",
                ),
                OnboardingShow(
                    id = "no-such-thing",
                    title = "No Such Thing As A Fish",
                    author = "No Such Thing As A Fish",
                    feedUrl = "https://audioboom.com/channels/2399216.rss",
                    topicId = "comedy",
                ),
                OnboardingShow(
                    id = "goodhang",
                    title = "Armchair Expert",
                    author = "Armchair Umbrella",
                    feedUrl = "https://feeds.simplecast.com/JGE3yC0V",
                    topicId = "comedy",
                ),
            ),
        ),
        OnboardingTopic(
            id = "sports",
            title = "Sports",
            subtitle = "The Bill Simmons Podcast · Football Weekly",
            genreKeywords = listOf("sports", "cricket", "football", "soccer", "basketball"),
            shows = listOf(
                OnboardingShow(
                    id = "billsimmons",
                    title = "The Bill Simmons Podcast",
                    author = "The Ringer",
                    feedUrl = "https://feeds.megaphone.fm/the-bill-simmons-podcast",
                    topicId = "sports",
                ),
                OnboardingShow(
                    id = "footballweekly",
                    title = "Football Weekly",
                    author = "The Guardian",
                    feedUrl = "https://www.theguardian.com/football/series/footballweekly/podcast.xml",
                    topicId = "sports",
                ),
                OnboardingShow(
                    id = "f1beyond",
                    title = "F1: Beyond The Grid",
                    author = "Formula 1",
                    feedUrl = "https://audioboom.com/channels/4964339.rss",
                    topicId = "sports",
                ),
                OnboardingShow(
                    id = "pardonmytake",
                    title = "Pardon My Take",
                    author = "Barstool Sports",
                    feedUrl = "https://mcsorleys.barstoolsports.com/feed/pardon-my-take",
                    topicId = "sports",
                ),
                OnboardingShow(
                    id = "tailenders",
                    title = "Tailenders",
                    author = "BBC Radio 5 Live",
                    feedUrl = "https://podcasts.files.bbci.co.uk/p02pcb4w.rss",
                    topicId = "sports",
                ),
            ),
        ),
        OnboardingTopic(
            id = "history",
            title = "History",
            subtitle = "The Rest Is History · Hardcore History",
            genreKeywords = listOf("history"),
            shows = listOf(
                OnboardingShow(
                    id = "restishistory",
                    title = "The Rest Is History",
                    author = "Goalhanger",
                    feedUrl = "https://feeds.megaphone.fm/GLT4787413333",
                    topicId = "history",
                ),
                OnboardingShow(
                    id = "hardcorehistory",
                    title = "Dan Carlin's Hardcore History",
                    author = "Dan Carlin",
                    feedUrl = "https://feeds.feedburner.com/dancarlin/history?format=xml",
                    topicId = "history",
                ),
                OnboardingShow(
                    id = "empire",
                    title = "Empire",
                    author = "Goalhanger",
                    feedUrl = "https://feeds.megaphone.fm/GLT9714949272",
                    topicId = "history",
                ),
                OnboardingShow(
                    id = "throughline",
                    title = "Throughline",
                    author = "NPR",
                    feedUrl = "https://feeds.npr.org/510333/podcast.xml",
                    topicId = "history",
                ),
                OnboardingShow(
                    id = "fallofciv",
                    title = "Fall of Civilizations Podcast",
                    author = "Paul Cooper",
                    feedUrl = "https://feeds.acast.com/public/shows/fallofcivilizations",
                    topicId = "history",
                ),
            ),
        ),
        OnboardingTopic(
            id = "health",
            title = "Health & Fitness",
            subtitle = "Huberman Lab · The Drive · ZOE",
            genreKeywords = listOf("health", "fitness", "nutrition", "medicine", "mental health"),
            shows = listOf(
                OnboardingShow(
                    id = "huberman",
                    title = "Huberman Lab",
                    author = "Scicomm Media",
                    feedUrl = "https://feeds.megaphone.fm/hubermanlab",
                    topicId = "health",
                ),
                OnboardingShow(
                    id = "peterattia",
                    title = "The Peter Attia Drive",
                    author = "Peter Attia, MD",
                    feedUrl = "https://peterattiadrive.libsyn.com/rss",
                    topicId = "health",
                ),
                OnboardingShow(
                    id = "zoe",
                    title = "ZOE Science & Nutrition",
                    author = "ZOE",
                    feedUrl = "https://feeds.megaphone.fm/ZOELIMITED5215836778",
                    topicId = "health",
                ),
                OnboardingShow(
                    id = "feelbetter",
                    title = "Feel Better, Live More",
                    author = "Dr Rangan Chatterjee",
                    feedUrl = "https://feeds.acast.com/public/shows/feelbetterlivemore",
                    topicId = "health",
                ),
                OnboardingShow(
                    id = "maintenance",
                    title = "Maintenance Phase",
                    author = "Aubrey Gordon & Michael Hobbes",
                    feedUrl = "https://feeds.buzzsprout.com/1411126.rss",
                    topicId = "health",
                ),
            ),
        ),
        OnboardingTopic(
            id = "truecrime",
            title = "True Crime",
            subtitle = "Crime Junkie · Serial · Darknet Diaries",
            genreKeywords = listOf("true crime", "crime"),
            shows = listOf(
                OnboardingShow(
                    id = "crimejunkie",
                    title = "Crime Junkie",
                    author = "audiochuck",
                    feedUrl = "https://feeds.simplecast.com/qm_9xx0g",
                    topicId = "truecrime",
                ),
                OnboardingShow(
                    id = "darknetdiaries",
                    title = "Darknet Diaries",
                    author = "Jack Rhysider",
                    feedUrl = "https://feeds.megaphone.fm/darknetdiaries",
                    topicId = "truecrime",
                ),
                OnboardingShow(
                    id = "serial",
                    title = "Serial",
                    author = "Serial Productions",
                    feedUrl = "https://feeds.simplecast.com/xl36XBC2",
                    topicId = "truecrime",
                ),
                OnboardingShow(
                    id = "criminal",
                    title = "Criminal",
                    author = "Vox Media Podcast Network",
                    feedUrl = "https://feeds.megaphone.fm/VMP7924982625",
                    topicId = "truecrime",
                ),
                OnboardingShow(
                    id = "casefile",
                    title = "Casefile True Crime",
                    author = "Casefile Presents",
                    feedUrl = "https://audioboom.com/channels/4997220.rss",
                    topicId = "truecrime",
                ),
            ),
        ),
        OnboardingTopic(
            id = "society",
            title = "Society & Self",
            subtitle = "Diary Of A CEO · Hidden Brain · Modern Wisdom",
            genreKeywords = listOf("society", "education", "self-improvement", "philosophy", "religion"),
            shows = listOf(
                OnboardingShow(
                    id = "doac",
                    title = "The Diary Of A CEO",
                    author = "Steven Bartlett",
                    feedUrl = "https://feeds.megaphone.fm/thediaryofaceo",
                    topicId = "society",
                ),
                OnboardingShow(
                    id = "hiddenbrain",
                    title = "Hidden Brain",
                    author = "Hidden Brain",
                    feedUrl = "https://feeds.simplecast.com/kwWc0lhf",
                    topicId = "society",
                ),
                OnboardingShow(
                    id = "modernwisdom",
                    title = "Modern Wisdom",
                    author = "Chris Williamson",
                    feedUrl = "https://feeds.megaphone.fm/modernwisdom",
                    topicId = "society",
                ),
                OnboardingShow(
                    id = "timferriss",
                    title = "The Tim Ferriss Show",
                    author = "Tim Ferriss",
                    feedUrl = "https://rss.art19.com/tim-ferriss-show",
                    topicId = "society",
                ),
                OnboardingShow(
                    id = "onpurpose",
                    title = "On Purpose with Jay Shetty",
                    author = "iHeartPodcasts",
                    feedUrl = "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/" +
                        "400f3c9d-4c8d-4908-8f0b-ab9600109242/a41b390c-7804-4b23-8b4d-ab9600109250/podcast.rss",
                    topicId = "society",
                ),
            ),
        ),
    )

    fun mergeRegionalAndGlobalCharts(
        localCharts: List<ChartPodcast>,
        globalCharts: List<ChartPodcast>,
    ): List<OnboardingTopic> {
        val interleaved = interleaveCharts(localCharts, globalCharts)
        if (interleaved.isEmpty()) return baseTopics
        return baseTopics.map { topic ->
            val matched = interleaved
                .filter { chart -> matchesTopic(chart.category, topic.genreKeywords) }
                .take(8)
                .map { chart ->
                    OnboardingShow(
                        id = "chart_${chart.appleId}",
                        title = chart.title,
                        author = chart.author,
                        appleId = chart.appleId,
                        artworkUrl = chart.artworkUrl,
                        topicId = topic.id,
                    )
                }
            val merged = buildList {
                val seenTitles = HashSet<String>()
                matched.forEach { show ->
                    if (seenTitles.add(show.title.lowercase())) add(show)
                }
                topic.shows.forEach { fallback ->
                    if (seenTitles.add(fallback.title.lowercase())) add(fallback)
                }
            }.take(10)
            val subtitle = merged.take(3).joinToString(" · ") { it.title }
            topic.copy(
                subtitle = subtitle.ifBlank { topic.subtitle },
                shows = merged,
            )
        }
    }

    private fun interleaveCharts(
        localCharts: List<ChartPodcast>,
        globalCharts: List<ChartPodcast>,
    ): List<ChartPodcast> {
        val result = ArrayList<ChartPodcast>(localCharts.size + globalCharts.size)
        val seenIds = HashSet<String>()
        val maxLen = maxOf(localCharts.size, globalCharts.size)
        for (i in 0 until maxLen) {
            localCharts.getOrNull(i)?.let { chart ->
                if (seenIds.add(chart.appleId)) result.add(chart)
            }
            globalCharts.getOrNull(i)?.let { chart ->
                if (seenIds.add(chart.appleId)) result.add(chart)
            }
        }
        return result
    }

    private fun matchesTopic(category: String, keywords: List<String>): Boolean {
        val normalized = category.trim().lowercase()
        if (normalized.isEmpty()) return false
        return keywords.any { keyword -> normalized.contains(keyword) }
    }
}

private val OpmlXmlUrlRegex = Regex("""xmlUrl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

internal fun parseOpmlFeedUrls(opmlContent: String): List<String> =
    OpmlXmlUrlRegex.findAll(opmlContent)
        .map { it.groupValues[1].trim() }
        .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
        .distinct()
        .toList()
