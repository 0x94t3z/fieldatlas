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
    private val addressLine = Regex("(?m)^Address: (.+)$")
    private val cuisineLine = Regex("(?m)^Cuisine: (.+)$")
    // A listing's own field labels and map position read as noise in a sentence ("is a local name", "at latitude 38.66").
    private val fieldTalk = Regex("(?i)\\b(?:latitude|longitude|coordinates?|local name|map data|snapshot|listing (?:last )?check\\w*)\\b|-?\\d{1,3}\\.\\d{4,}")
    private val bullet = Regex("^\\s*(?:[-*•–]|\\d{1,2}[.)])\\s+")
    // A sentence ends before a capital or a citation, and always after a citation: the next may open with "nomVnom Bistro".
    private val sentenceEnd = Regex("(?<=[.!?])\\s+(?=\\p{Lu}|\\[)|(?<=][.!?])\\s+")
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

    /** What the listings say, read once for a note: each place's own words, and what the others are called and serve. */
    private class Listed(val listings: List<Evidence>, question: String) {
        val asked = words(question)
        val cuisines = listings.flatMap { cuisineLine.find(it.text)?.groupValues?.get(1)?.let(::words).orEmpty() }.toSet()
        private val names = listings.associateWith(::nameIn)
        private val own = HashMap<Evidence, Set<String>>()
        fun named(place: Evidence): Regex? = names[place]
        fun backing(place: Evidence) = place.title + "\n" + place.text
        fun own(place: Evidence) = own.getOrPut(place) { words(backing(place)) }
        /** [text] without the listed places' names, the longest first: "Hostel 15" is a name, not a number said of "Hostel". */
        fun unnamed(text: String): String = names.values.filterNotNull().sortedByDescending { it.pattern.length }
            .fold(text) { rest, name -> name.replace(rest, " ") }
    }

    /**
     * Whether every number in [text] is one [backing] gives: the same figure, or the hour of a time it gives ("10" of
     * "10:00"). Part of a longer number is no match: "86" is not backed by the postcode "00186".
     */
    private fun figuresBacked(text: String, backing: String): Boolean {
        val given = figure.findAll(backing).map { it.value }.toSet()
        val allowed = given + given.map { it.substringBefore(':') }
        return figure.findAll(text).all { it.value in allowed }
    }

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
        if (!figuresBacked(rest, listed.backing(place)) || !wholeAddress(place, text, rest)) return false
        val said = word.findAll(rest).map { it.value }.toList()
        val capitalsBacked = said.drop(skipped).filter { it.first().isUpperCase() }.map(String::lowercase)
            .all { it in own || it in listed.asked || it.removeSuffix("s") in own }
        val dishesBacked = said.map(String::lowercase).all { dish ->
            val served = listed.cuisines.firstOrNull { it == dish || "${it}s" == dish } ?: return@all true
            served in own
        }
        return capitalsBacked && dishesBacked && (!veganPlace.containsMatchIn(rest) || taggedFullyVegan.containsMatchIn(place.text))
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
        val at = cited.map { place -> place to (listed.named(place)?.find(text)?.range ?: return false) }.sortedBy { it.second.first }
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
            val opened = if (index == 0 && ": " in raw && naming(raw.substringBefore(": ")).isEmpty()) raw.substringAfter(": ").trim() else raw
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
        val listed = Listed(listings, question)
        val kept = statements(text, listed, cutOff).flatMap { (statement, parts) ->
            parts?.takeWhile { holds(it, listed) } ?: listOfNotNull(statement.takeIf { holds(it, listed) })
        }
        return kept.take(MAX_SENTENCES).joinToString(" ").trim().takeIf(String::isNotEmpty)
    }
}
