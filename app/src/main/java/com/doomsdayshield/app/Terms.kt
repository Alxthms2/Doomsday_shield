package com.doomsdayshield.app

/**
 * Keyword engine – same rules as the browser extension.
 *  light    → movie mention AND a spoiler-ish word
 *  balanced → any clear mention of the movie (default)
 *  strict   → also bare "doomsday" and cast / character names
 */
object Terms {

    private val MOVIE = listOf(
        "avengers doomsday", "avengers: doomsday", "avengers - doomsday",
        "#avengersdoomsday", "#doomsday", "avengersdoomsday", "avengers 5", "avengers v",
        "doctor doom", "dr doom", "dr. doom", "victor von doom", "von doom", "rdj doom",
        "doomsday spoiler", "doomsday spoilers", "doomsday leak", "doomsday leaks",
        "doomsday ending", "doomsday post credit", "doomsday post-credit", "doomsday cameo",
        "doomsday review", "doomsday reaction", "doomsday trailer", "doomsday box office"
    )

    private val CONTEXT = listOf(
        "marvel", "mcu", "avengers", "russo", "russos", "rdj", "downey", "secret wars",
        "fantastic four", "x-men", "xmen", "thor", "loki", "wakanda", "thunderbolts",
        "multiverse", "kevin feige", "feige", "disney"
    )

    private val SPOILER = listOf(
        "spoiler", "spoilers", "leak", "leaked", "leaks", "ending", "ends with", "dies", "died",
        "death", "killed", "kills", "cameo", "cameos", "post-credit", "post credit",
        "mid-credit", "mid credit", "end credit", "twist", "reveal", "revealed", "returns",
        "plot", "final battle", "funeral", "sacrifice", "who dies", "scene", "surprise"
    )

    private val PEOPLE = listOf(
        "robert downey jr", "downey jr", "chris hemsworth", "tom hiddleston", "anthony mackie",
        "sebastian stan", "letitia wright", "paul rudd", "florence pugh", "pedro pascal",
        "vanessa kirby", "joseph quinn", "ebon moss-bachrach", "simu liu", "winston duke",
        "tenoch huerta", "wyatt russell", "david harbour", "hannah john-kamen", "lewis pullman",
        "danny ramirez", "patrick stewart", "ian mckellen", "alan cumming", "rebecca romijn",
        "james marsden", "kelsey grammer", "channing tatum", "chris evans",
        "steve rogers", "sam wilson", "bucky barnes", "shuri", "ant-man", "scott lang",
        "yelena", "red guardian", "us agent", "u.s. agent", "sentry", "namor", "m'baku",
        "shang-chi", "reed richards", "sue storm", "johnny storm", "ben grimm", "the thing",
        "human torch", "invisible woman", "mister fantastic", "professor x", "charles xavier",
        "magneto", "nightcrawler", "mystique", "cyclops", "gambit", "beast", "latveria",
        "thor", "loki", "fantastic four", "x-men", "thunderbolts", "avengers",
        "new avengers", "scarlet witch", "wanda", "spider-man", "deadpool", "wolverine"
    )

    private val SPECIAL = Regex("""[.*+?^${'$'}{}()|\[\]\\]""")
    private val SPACES = Regex("\\s+")

    fun makeRegex(list: List<String>): Regex? {
        val parts = list
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }
            .map { term ->
                val escaped = SPECIAL.replace(term) { m -> "\\" + m.value }
                SPACES.replace(escaped) { "[\\s\\-_:]*" }
            }
        if (parts.isEmpty()) return null
        return Regex("(?:^|[^a-z0-9])(" + parts.joinToString("|") + ")(?=\$|[^a-z0-9])", RegexOption.IGNORE_CASE)
    }

    private val rxMovie = makeRegex(MOVIE)!!
    private val rxContext = makeRegex(CONTEXT)!!
    private val rxSpoiler = makeRegex(SPOILER)!!
    private val rxPeople = makeRegex(PEOPLE)!!
    private val rxBare = Regex("(?:^|[^a-z0-9])(doomsday)(?=\$|[^a-z0-9])", RegexOption.IGNORE_CASE)

    /** Returns the matched term (shown on the overlay) or null if the text looks safe. */
    fun classify(text: String?, level: String, custom: Regex?): String? {
        if (text == null || text.length < 4) return null
        val t = text.lowercase()

        custom?.find(t)?.let { return it.groupValues[1] }

        var movieHit: String? = rxMovie.find(t)?.groupValues?.get(1)
        if (movieHit == null) {
            val bare = rxBare.find(t)
            if (bare != null && (level == "strict" || rxContext.containsMatchIn(t))) movieHit = bare.groupValues[1]
        }

        if (level == "light") {
            if (movieHit == null) return null
            return if (rxSpoiler.containsMatchIn(t)) movieHit else null
        }
        if (movieHit != null) return movieHit
        if (level == "strict") rxPeople.find(t)?.let { return it.groupValues[1] }
        return null
    }
}
