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
    private val fullyVegan = Regex("(?i)\\bfully vegan\\b")
    private val placeLine = Regex("(?m)^Place: (.+)$")
    private val addressLine = Regex("(?m)^Address: (.+)$")
    // A listing's own field labels and map position read as noise in a sentence ("is a local name", "at latitude 38.66").
    private val fieldTalk = Regex("(?i)\\b(?:latitude|longitude|coordinates?|local name|map data|snapshot|listing (?:last )?check\\w*)\\b|-?\\d{1,3}\\.\\d{4,}")

    /** The name a listing gives its place: its "Place:" line, or its title after the destination. */
    private fun placeName(listing: Evidence): String =
        placeLine.find(listing.text)?.groupValues?.get(1)?.trim() ?: listing.title.substringAfter(" — ").trim()

    /**
     * An address is given whole or not at all: where [sentence] uses a number from [listing]'s address, the address up to
     * its first comma must be there too ("สานเสน 6 66, 10200" was quoted as "66, 10200" on 4 Dec 2026).
     */
    private fun wholeAddress(listing: Evidence, sentence: String, said: String): Boolean {
        val address = addressLine.find(listing.text)?.groupValues?.get(1)?.trim() ?: return true
        val numbers = figure.findAll(address).map { it.value }.toSet()
        if (figure.findAll(citation.replace(sentence, "")).none { it.value in numbers }) return true
        return plain(address.substringBefore(',')) in said
    }

    private fun plain(text: String): String = text.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /**
     * [raw] as it may be shown, or null when nothing of it holds. A sentence stays only if it cites listed places, names
     * each place it cites as the listing does, gives no number its cited listings do not give and no address in part, and
     * does not recite field labels or map coordinates; "fully vegan" is said only of a place tagged so. A sentence [cutOff] by the token limit is dropped, and the note is three sentences at
     * most: it refines a list, it does not repeat it.
     */
    fun checked(raw: String, question: String, listings: List<Evidence>, cutOff: Boolean = false): String? {
        val text = AnswerText.finalized(AnswerChecks.removeOnlineAdvice(raw, question), listings.size).trim()
        if (text.isBlank()) return null
        val sentences = text.split(Regex("(?<=[.!?])\\s+(?=\\p{Lu}|\\[)")).let { if (cutOff) it.dropLast(1) else it }
        val kept = sentences.filter { sentence ->
            val cited = citation.findAll(sentence).mapNotNull { it.groupValues[1].toIntOrNull()?.let { n -> listings.getOrNull(n - 1) } }.toList()
            if (cited.isEmpty() || !Regex("[.!?]$").containsMatchIn(sentence.trim())) return@filter false
            val said = plain(sentence)
            val backing = cited.joinToString("\n") { it.title + "\n" + it.text }
            cited.all { plain(placeName(it)) in said } && !fieldTalk.containsMatchIn(sentence) &&
                figure.findAll(citation.replace(sentence, "")).all { it.value in backing } &&
                cited.all { wholeAddress(it, sentence, said) } &&
                (!fullyVegan.containsMatchIn(sentence) || cited.all { fullyVegan.containsMatchIn(it.text) })
        }
        return kept.take(MAX_SENTENCES).joinToString(" ").trim().takeIf(String::isNotEmpty)
    }
}
