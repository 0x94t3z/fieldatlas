package xyz.fieldatlas.research

/**
 * The short note a passage reader adds under a list of places the app already showed: the instant answer first, then
 * the model's reading of it (the order asked for on 3 Dec 2026). The list stays the answer. A note is kept only as far
 * as the listings back it: on 4 Dec 2026 an unchecked note gave one restaurant in Rome the address of the one listed
 * before it, and called another by its description instead of its name.
 */
object ListingNote {
    /** Tokens for the note: two or three sentences. */
    const val MAX_TOKENS = 160
    private const val MAX_SENTENCES = 3

    private val citation = Regex("\\[S(\\d+)]")
    private val figure = Regex("\\d+(?:[.:,]\\d+)*")
    private val word = Regex("\\p{L}[\\p{L}\\p{M}]*")
    private val taggedFullyVegan = Regex("(?i)\\bfully vegan\\b")
    // Words that call the place itself vegan. "Vegan options", "vegan burgers" say less and are left to the listing's text.
    private val veganPlace = Regex("(?i)(?:\\b(?:fully|entirely|completely|all)|100%)[- ]vegan\\b|\\b(?:is|are) vegan\\b|" +
        "\\bvegan[- ](?:restaurants?|caf[eé]s?|places?|baker(?:y|ies)|shops?|bistros?|bars?|eater(?:y|ies)|spots?|joints?|diners?|stalls?|hotels?|hostels?)\\b")
    private val placeLine = Regex("(?m)^Place: (.+)$")
    private val destinationLine = Regex("(?m)^Destination: (.+)$")
    // Lines about the listing rather than the place: a revision date backs no "26 seats".
    private val aboutTheListing = Regex("(?im)^(?:Source page revision|Map data snapshot|Listing last checked|Latitude|Longitude|Local name):.*$")
    // A sentence that says what a place does not have or do is not checked against what its listing does say, so it is
    // not shown: "Max has no vegan options" was kept on 5 Dec 2026.
    // "No. 10 Cochrane Street" is an address, not a negation.
    private val negation = Regex("(?i)\\bno\\b(?!\\.?\\s*\\d)|\\b(?:not|never|none|nothing|without|cannot)\\b|n['’]t\\b")
    private val dayWord = Regex("(?i)\\b(?:mondays?|tuesdays?|wednesdays?|thursdays?|fridays?|saturdays?|sundays?|weekdays?|weekends?|daily|every day)\\b")
    // Kinds of cooking and diets a note may say a place offers; each must be in that place's own listing.
    private val cuisineWord = Regex("(?i)\\b(?:chinese|japanese|thai|indian|italian|mexican|korean|vietnamese|french|greek|turkish|" +
        "lebanese|ethiopian|spanish|american|mediterranean|middle eastern|african|asian|western|nepal(?:i|ese)|indonesian|" +
        "malaysian|persian|swedish|finnish|nordic|scandinavian|german|portuguese|brazilian|peruvian|caribbean|filipino|" +
        "russian|polish|georgian|moroccan|tex[- ]mex|cantonese|sichuan|szechuan|vegetarian|halal|kosher|gluten[- ]free|organic)\\b")
    private val clockHour = Regex("(?i)\\b(\\d{1,2})(?::(\\d{2}))?\\s*([ap])\\.?\\s?m\\b\\.?")
    private val addressLine = Regex("(?m)^Address: (.+)$")
    // A listing's own field labels and map position read as noise in a sentence ("is a local name", "at latitude 38.66").
    private val fieldTalk = Regex("(?i)\\b(?:latitude|longitude|coordinates?|local name|map data|snapshot|listing (?:last )?check\\w*)\\b|-?\\d{1,3}\\.\\d{4,}")
    private val bullet = Regex("^\\s*(?:[-*•–]|\\d{1,2}[.)])\\s+")
    // A sentence ends before a capital or a citation, and always after a citation: the next may open with "nomVnom Bistro".
    // A citation after a full stop belongs to the sentence before it ("open until 10 p.m. [S1].").
    private val sentenceEnd = Regex("(?<=[.!?])\\s+(?=\\p{Lu})|(?<=][.!?])\\s+")
    private val closingCitations = Regex("((?:\\s*\\[S\\d+])+)\\s*[.!?]?\\s*$")
    private val ended = Regex("[.!?]$")

    /** The name a listing gives its place: its "Place:" line, or its title after the destination. */
    private fun placeName(listing: Evidence): String =
        placeLine.find(listing.text)?.groupValues?.get(1)?.trim() ?: listing.title.substringAfter(" — ").trim()

    private fun plain(text: String): String = text.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun words(text: String): Set<String> = word.findAll(text).map { it.value.lowercase() }.toSet()

    /** Finds a listing's place name as a note writes it: any case, any punctuation between its words, never inside a longer word. */
    private fun nameIn(listing: Evidence): Regex? = plain(placeName(listing)).split(' ').filter(String::isNotEmpty).takeIf { it.isNotEmpty() }
        ?.joinToString("[^\\p{L}\\p{N}]+", "(?i)(?<![\\p{L}\\p{N}])", "(?![\\p{L}\\p{N}])") { Regex.escape(it) }?.let(::Regex)

    /**
     * What the listings say, read once for a note: each place's own words, and where the places are. The town may be named
     * freely; any other name, street or kind of food must come from the listing of the place it is said of. Until 5 Dec
     * 2026 every word of the question was allowed too, so "Max serves Chinese food" passed under "chinese restaurants in
     * haparanda" although nothing listed is Chinese.
     */
    private class Listed(val listings: List<Evidence>) {
        val towns = listings.flatMap { place ->
            words(destinationLine.find(place.text)?.groupValues?.get(1).orEmpty()) + words(place.title.substringBefore(" — ", ""))
        }.toSet()
        private val names = listings.associateWith(::nameIn)
        private val own = HashMap<Evidence, Set<String>>()
        fun named(place: Evidence): Regex? = names[place]
        fun backing(place: Evidence) = place.title + "\n" + aboutTheListing.replace(place.text, "")
        fun own(place: Evidence) = own.getOrPut(place) { words(backing(place)) }
        /** [text] without the listed places' names, the longest first: "Hostel 15" is a name, not a number said of "Hostel". */
        fun unnamed(text: String): String = names.values.filterNotNull().sortedByDescending { it.pattern.length }
            .fold(text) { rest, name -> name.replace(rest, " ") }
        /**
         * Every listed place named in [text], where: the longest names first, none inside another ("Max" is not found in
         * "Max Burgers").
         */
        fun mentions(text: String): List<Pair<Evidence, IntRange>> {
            val found = mutableListOf<Pair<Evidence, IntRange>>()
            names.entries.filter { it.value != null }.sortedByDescending { placeName(it.key).length }.forEach { (place, name) ->
                // A one-word name ("Pizza", "Hotel", "Café", "Max") counts only written with a capital: "a pizza restaurant"
                // and "near a hotel" name no listed place (5 Dec 2026 re-audit).
                // A name the listing writes in lower case ("veganeero") is matched as written.
                val listed = placeName(place).trim()
                val oneWord = !listed.contains(Regex("\\s")) && listed.firstOrNull()?.isUpperCase() == true
                name!!.findAll(text).filter { m -> !oneWord || text[m.range.first].isUpperCase() || !text[m.range.first].isLetter() }.forEach { m ->
                    if (found.none { (_, r) -> m.range.first <= r.last && r.first <= m.range.last }) found += place to m.range
                }
            }
            return found.sortedBy { it.second.first }
        }
    }

    /**
     * Whether every number in [text] is one [backing] gives: the same figure, or the hour of a time it gives ("10" of
     * "10:00"). Part of a longer number is no match: "86" is not backed by the postcode "00186".
     */
    private fun figuresBacked(text: String, backing: String): Boolean {
        val given = figure.findAll(backing).map { it.value }.toSet()
        // A time must be one the listing gives, on the side of its hours the sentence puts it: "until 11 pm" is not backed
        // by "10:00-22:00", nor "closes at 10 am", 10:00 being when it opens.
        val opens = HashSet<Int>(); val closes = HashSet<Int>()
        hoursRange.findAll(backing).forEach { r -> opens += minutesOf(r.groupValues[1], r.groupValues[2]); closes += minutesOf(r.groupValues[3], r.groupValues[4]) }
        val times = (clockHour.findAll(text).map { m ->
            val h = m.groupValues[1].toInt()
            val hour = if (m.groupValues[3].equals("p", true)) (if (h == 12) 12 else h + 12) else (if (h == 12) 0 else h)
            m to hour * 60 + (m.groupValues[2].toIntOrNull() ?: 0)
        } + clock24.findAll(text).filter { m -> clockHour.findAll(text).none { c -> c.range.first <= m.range.first && m.range.last <= c.range.last } }
            .map { m -> m to minutesOf(m.groupValues[1], m.groupValues[2]) }).toList()
        // In a range the sentence quotes ("08:00-19:30", "9 am-10 pm") the first time is the opening one and the second
        // the closing one.
        val quoted = (hoursRange.findAll(text).map { r -> r.groups[1]!!.range.first to r.groups[3]!!.range.first } +
            clockRange.findAll(text).map { r -> r.groups[1]!!.range.first to r.groups[4]!!.range.first }).toList()
        if (times.any { (m, minutes) ->
                val before = text.substring(0, m.range.first)
                val side = quoted.firstNotNullOfOrNull { (opening, closing) ->
                    when (m.range.first) { opening -> "from"; closing -> "until"; else -> null }
                } ?: sideWord.findAll(before).lastOrNull()?.value?.lowercase()
                // As the listing writes it ("9PM", "8:30AM") or as a 24-hour time ("21:00"), whatever the phone's language.
                val known = Regex("(?<!\\d)0?${minutes / 60}:" + String.format(java.util.Locale.ROOT, "%02d", minutes % 60) + "(?!\\d)").containsMatchIn(backing) ||
                    m.value.replace(Regex("[\\s.]"), "").lowercase() in backing.replace(Regex("[\\s.]"), "").lowercase()
                when {
                    side in closingWords && closes.isNotEmpty() -> minutes !in closes
                    side in openingWords && opens.isNotEmpty() -> minutes !in opens
                    else -> !known
                }
            }) return false
        val rest = clock24.replace(clockHour.replace(text, " "), " ")
        val allowed = given + given.map { it.substringBefore(':') }
        return figure.findAll(rest).all { it.value in allowed }
    }

    private val hoursRange = Regex("(\\d{1,2}):(\\d{2})\\s*[-–]\\s*(\\d{1,2}):(\\d{2})")
    private val clockRange = Regex("(?i)\\b(\\d{1,2})(?::\\d{2})?\\s*([ap])\\.?\\s?m\\.?\\s*[-–]\\s*()(\\d{1,2})(?::\\d{2})?\\s*[ap]\\.?\\s?m\\b")

    /**
     * Whether the days [text] names are the listing's: "open until 15:00 on weekdays" is not backed by a listing whose
     * 15:00 is Saturday's. A day the sentence names must be in the hours as written, or as the listing abbreviates it.
     */
    private fun daysBacked(text: String, backing: String): Boolean {
        val hours = backing.lineSequence().filter { it.startsWith("Hours") }.joinToString(" ").lowercase()
        // The hours by group ("Mo-Fr 18:00-02:00; Sa 12:00-15:00"): a day said beside a time must be the day of a group
        // that gives that time.
        val groups = hours.split(';', '\n')
        val times = clock24.findAll(text).map { it.value.trimStart('0').ifEmpty { "0" } }.toList()
        return dayWord.findAll(text).all { m ->
            val day = m.value.lowercase()
            val within = groups.filter { group -> times.isEmpty() || times.any { t -> Regex("(?<!\\d)0?${Regex.escape(t)}(?!\\d)").containsMatchIn(group) } }
            within.any { group -> dayIn(day, group) }
        }
    }

    private fun dayIn(day: String, hours: String): Boolean = when {
        day == "daily" || day == "every day" -> Regex("\\b(?:daily|every day|mo-su|24/7)\\b").containsMatchIn(hours) || !Regex("\\b(?:mo|tu|we|th|fr|sa|su)\\b").containsMatchIn(hours)
        day.startsWith("weekday") -> "mo-fr" in hours || "weekday" in hours || "mo-su" in hours
        day.startsWith("weekend") -> Regex("\\bsa\\s*[-,]\\s*su\\b|weekend|mo-su").containsMatchIn(hours)
        else -> day.take(2) in Regex("[a-z]+").findAll(hours).map { it.value.take(2) }.toSet() || day.removeSuffix("s") in hours
    }
    private val clock24 = Regex("(?<![\\d:])(\\d{1,2}):(\\d{2})(?![\\d:])")
    private val sideWord = Regex("(?i)\\b(?:opens?|opening|from|closes?|closing|until|till|to)\\b")
    private val closingWords = setOf("close", "closes", "closing", "until", "till", "to")
    private val openingWords = setOf("open", "opens", "opening", "from")
    private fun minutesOf(hour: String, minute: String): Int = (hour.toIntOrNull() ?: 0) % 24 * 60 + (minute.toIntOrNull() ?: 0)

    /** Whether every food, cuisine and diet [text] names is in [place]'s own listing: "Max serves sushi" needs sushi there. */
    private fun termsBacked(text: String, place: String): Boolean {
        val listing = place.lowercase()
        val implied = impliedFood.filter { (kind, _) -> kind.containsMatchIn(place) }.flatMap { it.second }.toSet()
        return (VenueLookup.servedFood.findAll(text) + cuisineWord.findAll(text)).all { m ->
            val term = m.value.lowercase()
            val stem = term.removeSuffix("es").takeIf { term.endsWith("ches") || term.endsWith("shes") } ?: term.removeSuffix("s")
            if (stem in implied || term in implied) return@all true
            // A whole word, or the end of one ("burger" in "hamburgers"), never inside one ("tea" in "steak", "pie" in
            // "pierogi"), and not where the listing says the place has none ("no vegetarian dishes").
            Regex("(?<![\\p{L}])\\p{L}{0,6}?${Regex.escape(stem)}(?:e?s)?(?![\\p{L}])").findAll(listing).any { found ->
                !Regex("\\b(?:no|not|without|non)\\b[^.;,\\n]{0,20}$").containsMatchIn(listing.substring(0, found.range.first))
            }
        }
    }

    // What a kind of place serves without saying so: a café coffee, a bar beer, a restaurant lunch and dinner.
    private val impliedFood = listOf(
        Regex("(?im)^Type: (?:cafe|café|coffee shop)$|^Cuisine: .*\\bcoffee") to setOf("coffee", "tea", "cake", "pastry", "pastrie", "breakfast", "brunch", "snack"),
        Regex("(?im)^Type: (?:bar|pub|biergarten)$") to setOf("beer", "wine", "cocktail", "drink"),
        Regex("(?im)^Type: (?:restaurant|fast food|food court)$|^Category: Eat$") to setOf("lunch", "dinner", "meal", "food"),
        Regex("(?im)^Type: (?:bakery|bakery shop|pastry)$") to setOf("bread", "cake", "pastry", "pastrie", "croissant", "coffee"),
    )

    /**
     * An address is given whole or not at all: where [text] uses a number from [listing]'s address, the address up to
     * its first comma must be there too ("สานเสน 6 66, 10200" was quoted as "66, 10200" on 4 Dec 2026).
     */
    private fun wholeAddress(listing: Evidence, text: String, unnamed: String): Boolean {
        val address = addressLine.find(listing.text)?.groupValues?.get(1)?.trim() ?: return true
        val numbers = figure.findAll(address).map { it.value }.toSet()
        if (figure.findAll(unnamed).none { it.value in numbers }) return true
        return plain(address.substringBefore(',')) in plain(text)
    }

    /**
     * Whether [place]'s listing backs what [text] says of it: its numbers, its address whole, every street, district or
     * other name written with a capital (after the first [skipped] words, capital by position), no dish another listing
     * serves and this one does not, and "vegan" of the place itself only where it is tagged fully vegan. The names of
     * listed places are not read as claims, and the question's own words may be repeated.
     */
    private fun backs(place: Evidence, text: String, skipped: Int, listed: Listed): Boolean {
        val own = listed.own(place)
        val rest = listed.unnamed(text)
        val backing = listed.backing(place)
        // A time's hour is no house number: "from 11:30 am to 10 pm" at "No. 10 Cochrane Street".
        val untimed = clock24.replace(clockHour.replace(rest, " "), " ")
        if (!figuresBacked(rest, backing) || !wholeAddress(place, text, untimed) || !termsBacked(rest, backing) || !daysBacked(rest, backing)) return false
        val said = word.findAll(rest).map { it.value }.toList()
        val capitalsBacked = said.drop(skipped).filter { it.first().isUpperCase() }.map(String::lowercase)
            // A day's name is checked by daysBacked, against the hours.
            .all { it in own || it in listed.towns || it.removeSuffix("s") in own || dayWord.matches(it) }
        return capitalsBacked && (!veganPlace.containsMatchIn(rest) || taggedFullyVegan.containsMatchIn(place.text))
    }

    private val joining = setOf("and", "or", "the")

    /**
     * Whether a statement may be shown: it ends, cites listed places and names each as its listing does, recites no field
     * label or map position, and each thing it says is backed by the listing of the place it says it of. What follows a
     * place's name, up to the next place named, is said of that place, and of every place named with it ("A, B and C are
     * fully vegan"); what comes before the first name is said of them all. Read as a whole, "Mille idee di pizza at Via
     * delle Vigne 86d, and Briciole di Pane at Via delle Vigne 86d [S3][S4]" passed on 5 Dec 2026, because one of the two
     * listings does give that address.
     */
    private fun holds(statement: String, listed: Listed): Boolean {
        val cited = citation.findAll(statement).mapNotNull { it.groupValues[1].toIntOrNull()?.let { n -> listed.listings.getOrNull(n - 1) } }
            .distinct().toList()
        if (cited.isEmpty() || !ended.containsMatchIn(statement.trim()) || fieldTalk.containsMatchIn(statement)) return false
        val text = citation.replace(statement, " ")
        // A name is no negation: "Gyoza no Osho".
        if (negation.containsMatchIn(listed.unnamed(text))) return false
        // Every place named must be cited and every place cited named: "Minerva is a cafe, and Max is fully vegan [S2]"
        // named Max uncited, and was checked against Minerva's listing until 5 Dec 2026.
        val at = listed.mentions(text)
        if (at.isEmpty() || at.any { it.first !in cited } || cited.any { place -> at.none { it.first == place } }) return false
        if (!cited.all { backs(it, text.substring(0, at.first().second.first), skipped = 1, listed) }) return false
        var first = 0
        while (first < at.size) {
            var last = first
            // Names with nothing but a comma or "and" between them share what is said after the last of them.
            while (last + 1 < at.size && (at[last + 1].second.first <= at[last].second.last ||
                    words(text.substring(at[last].second.last + 1, at[last + 1].second.first)).all { it in joining })) last++
            val said = text.substring(at[first].second.first, at.getOrNull(last + 1)?.second?.first ?: text.length)
            if (!(first..last).all { backs(at[it].first, said, skipped = 0, listed) }) return false
            first = last + 1
        }
        return true
    }

    /**
     * [text] as the statements to check, each with the parts it lists places in, if it does. The reader often answers a
     * request for places with a bullet per place, or with one sentence that names every place between semicolons and
     * cites them all at its end (two of six answers for Singapore on 5 Dec 2026): checked as one sentence, "fully vegan"
     * then stood beside six citations and the whole true answer was dropped.
     */
    private fun statements(text: String, listed: Listed, cutOff: Boolean): List<Pair<String, List<String>?>> {
        val lines = text.lines().filter(String::isNotBlank)
        return lines.flatMapIndexed { index, line ->
            val item = bullet.containsMatchIn(line)
            // What the token limit cut is the last sentence as written, before any of it is taken apart.
            val sentences = bullet.replace(line, "").trim().split(sentenceEnd).map(String::trim).filter(String::isNotEmpty)
                .let { if (cutOff && index == lines.lastIndex) it.dropLast(1) else it }
            // A bullet is whole as written; only its full stop may be missing.
            (if (item && sentences.isNotEmpty() && !ended.containsMatchIn(sentences.last()) && citation.containsMatchIn(sentences.last()))
                sentences.dropLast(1) + (sentences.last() + ".") else sentences).map { it to parts(it, listed) }
        }
    }

    /**
     * The parts of a sentence that lists places between semicolons, each ending with the citation of the place it names;
     * null when the sentence is no such list: a part names no cited place and has no citation of its own, or a semicolon
     * stands inside brackets, as in opening hours ("Mo-Fr 10:00-22:00; Sa-Su 09:00-22:00").
     */
    private fun parts(sentence: String, listed: Listed): List<String>? {
        if (';' !in sentence) return null
        val closing = closingCitations.find(sentence)
        val shared = closing?.let { citation.findAll(it.value).mapNotNull { c -> c.groupValues[1].toIntOrNull() }.distinct().toList() }.orEmpty()
        val pieces = (if (closing != null) sentence.removeRange(closing.range) else sentence.trim().trimEnd('.', '!', '?'))
            .split(';').map(String::trim).filter(String::isNotEmpty)
        if (pieces.size < 2 || pieces.any { piece -> piece.count { it == '(' } != piece.count { it == ')' } }) return null
        val naming = { piece: String -> shared.filter { n -> listed.listings.getOrNull(n - 1)?.let(listed::named)?.containsMatchIn(piece) == true } }
        return pieces.mapIndexed { index, raw ->
            // "Singapore has several places listed: VeganBurg, a …" opens the list; its words before the colon name no place.
            val opened = if (index == 0 && ": " in raw && listed.mentions(raw.substringBefore(": ")).isEmpty()) raw.substringAfter(": ").trim() else raw
            val piece = opened.replace(Regex("^(?i:and|or)\\s+"), "")
            val own = citation.findAll(piece).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
            val cites = own.ifEmpty { naming(piece) }.ifEmpty { return null }
            // "the Rodin Museum, in a …" now opens a statement; a name is left as its listing writes it ("nomVnom Bistro").
            val opensWithName = cites.any { n -> listed.listings.getOrNull(n - 1)?.let(listed::named)?.find(piece)?.range?.first == 0 }
            val worded = if (opensWithName) piece else piece.replaceFirstChar(Char::uppercaseChar)
            if (own.isNotEmpty()) "$worded." else worded + " " + cites.joinToString("") { "[S$it]" } + "."
        }
    }

    /**
     * [raw] as it may be shown, or null when nothing of it holds. A statement stays only if [holds] passes it. A bullet
     * list, or one sentence listing places between semicolons, is read place by place, and such a sentence only up to its
     * first part that does not hold: a later part may lean on it ("which has relocated to that address"). A sentence
     * [cutOff] by the token limit is dropped, and the note is three statements at most: it refines a list, it does not
     * repeat it.
     */
    fun checked(raw: String, question: String, listings: List<Evidence>, cutOff: Boolean = false): String? {
        val text = AnswerText.finalized(AnswerChecks.removeOnlineAdvice(raw, question), listings.size).trim()
        if (text.isBlank()) return null
        val listed = Listed(listings)
        val kept = statements(text, listed, cutOff).flatMap { (statement, parts) ->
            parts?.takeWhile { holds(it, listed) } ?: listOfNotNull(statement.takeIf { holds(it, listed) })
        }
        return kept.take(MAX_SENTENCES).joinToString(" ").trim().takeIf(String::isNotEmpty)
    }
}
