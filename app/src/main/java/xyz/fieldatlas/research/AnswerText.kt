package xyz.fieldatlas.research

object AnswerText {
    const val MODEL_LABEL = "Model explanation—not verified against saved sources"
    private val callLines = listOf("**If this is an emergency, call your local emergency number first**", "**Call your local emergency number now**")

    /**
     * [answer] without the call line the app put above it (GuideAnswerCheck.callLine). The line alone is not an answer:
     * what is under it decides whether anything was answered, withheld or still to come.
     */
    fun withoutCallLine(answer: String): String {
        val text = answer.trimStart()
        return if (callLines.any(text::startsWith)) text.substringAfter("\n\n", "") else answer
    }
    private val quoteLine = Regex("^(?:[-*]\\s+)?[\"“](.+)[\"”]\\s*((?:\\[(?:S)?[0-9]+]\\s*)*)[.!]?\\s*$", RegexOption.IGNORE_CASE)
    private val inlineSourceHeading = Regex("(?im)^\\s*(?:#{1,6}\\s*)?(?:\\*\\*)?From saved sources(?:\\*\\*)?\\s*:(?:\\*\\*)?\\s*(?=[\"“])")
    private val danglingAttribution = Regex("(?i)according to sources?\\s+(?:\\[(?:S)?[0-9]+]\\s*)+,\\s*")
    // "…under Soviet control. **Key facts:**": a bold label the model runs on from a sentence is a line of its own.
    private val runOnLabel = Regex("(?<=[.!?:;)\\]\"”’])[ \\t]+(?=\\*\\*[^*\\n]{2,40}(?::\\*\\*|\\*\\*:)[ \\t]*(?:\\n|$))")

    /**
     * Mixed answers fail closed: only a verbatim quotation from the cited passage gets
     * a source link. An unnumbered quote may link one unique exact passage match.
     * This validates attribution, not the truth or completeness of a source.
     * Everything else remains useful model text, explicitly unverified and uncited.
     */
    fun mixed(raw: String, sources: List<Evidence>): String {
        val model = mutableListOf<String>()
        val quotes = mutableListOf<String>()
        var sourceSection = false
        val text = runOnLabel.replace(inlineSourceHeading.replace(normalizeReferences(visible(raw)), "From saved sources\n"), "\n")
        val lines = text.lines()
        lines.forEachIndexed { index, line ->
            val heading = line.trim().trim('#', '*', ' ', ':').lowercase()
            when (heading) {
                "from saved sources" -> sourceSection = true
                "model explanation", MODEL_LABEL.lowercase() -> sourceSection = false
                else -> {
                    // Hold a heading while it is streaming, rather than showing it as prose.
                    if (index == lines.lastIndex && heading.isNotEmpty() &&
                        listOf("from saved sources", "model explanation").any { it.startsWith(heading) }) {
                        return@forEachIndexed
                    }
                    val match = if (sourceSection) quoteLine.matchEntire(line.trim()) else null
                    val quote = match?.groupValues?.get(1).orEmpty()
                    val normalizedQuote = normalizeQuote(quote)
                    val hasExplicitCitation = !match?.groupValues?.get(2).isNullOrBlank()
                    val explicitNumbers = citationPattern.findAll(match?.groupValues?.get(2).orEmpty())
                        .mapNotNull { it.groupValues[1].toIntOrNull() }
                        .distinct().toList()
                    val eligible = if (!hasExplicitCitation) sources.indices.map { it + 1 } else explicitNumbers
                    val matches = eligible.filter { number ->
                        val passage = sources.getOrNull(number - 1)?.text
                        passage != null && normalizedQuote.length >= 12 &&
                            !citationPattern.containsMatchIn(quote) && !placeholderPattern.containsMatchIn(quote) &&
                            normalizeQuote(EvidenceRelevance.passageText(passage)).contains(normalizedQuote)
                    }
                    // Infer attribution only for an exact, uniquely matching quotation.
                    // Explicit wrong citations never get reassigned to another source.
                    val verifiedNumbers = if (hasExplicitCitation || matches.size == 1) matches else emptyList()
                    if (verifiedNumbers.isNotEmpty()) {
                        quotes += "- \"$quote\" " + verifiedNumbers.joinToString("") { "[S$it]" }
                    } else {
                        val withoutDanglingAttribution = line.replace(danglingAttribution, "")
                        val uncited = finalized(withoutDanglingAttribution, 0)
                            .replace(Regex("\\[(?:S)?[0-9#]*$", RegexOption.IGNORE_CASE), "")
                            .trim()
                        if (uncited.isNotEmpty()) model += uncited
                    }
                }
            }
        }
        return listOfNotNull(
            model.takeIf { it.isNotEmpty() }?.let { "## $MODEL_LABEL\n\n" + it.joinToString("\n") },
            quotes.takeIf { it.isNotEmpty() }?.let { "## From saved sources\n\n" + it.distinct().joinToString("\n") },
        ).joinToString("\n\n")
    }

    private fun normalizeQuote(value: String): String = value.replace(Regex("\\s+"), " ").trim()
    // A model's reasoning, never part of the answer: Qwen writes it in <think>, Gemma 4 in its "thought" channel.
    private val reasoningMarks = listOf("<think>" to "</think>", "<|channel>" to "<channel|>")
    private val citationPattern = Regex("\\[(?:S)?([+-]?\\p{Nd}+)]", RegexOption.IGNORE_CASE)
    private val placeholderPattern = Regex("\\[S#]", RegexOption.IGNORE_CASE)
    private val parenthesizedReferences = Regex(
        "\\(\\s*(?:sources?\\s*:\\s*)?S[+-]?\\p{Nd}+(?:\\s*[,;]\\s*S[+-]?\\p{Nd}+)*\\s*\\)",
        RegexOption.IGNORE_CASE,
    )
    private val sourceNumber = Regex("S([+-]?\\p{Nd}+)", RegexOption.IGNORE_CASE)
    // Explicit source lists only. Ordinary numeric lists such as [1, 2] are data.
    private val bracketedReferences = Regex(
        "\\[\\s*S[+-]?\\p{Nd}+(?:\\s*[,;]\\s*S?[+-]?\\p{Nd}+)+\\s*]", RegexOption.IGNORE_CASE)

    // A source ID written as prose ("the parameters from S1") after a referring word.
    private val bareReference = Regex("(?<=\\b(?:from|in|see|per|by|to|source)\\s)S(\\p{Nd}{1,2})\\b(?![-.]\\p{Nd})")

    // Only explicit S-number references qualify; ordinary parentheses remain prose.
    // Normalize before attribution checks, never instead of them.
    private fun normalizeReferences(text: String): String = parenthesizedReferences.replace(
        bracketedReferences.replace(text) { group ->
            Regex("[+-]?\\p{Nd}+").findAll(group.value).joinToString("") { "[S${it.value}]" }
        }) { group ->
        sourceNumber.findAll(group.value).joinToString("") { "[S${it.groupValues[1]}]" }
    }.replace(bareReference) { "[S${it.groupValues[1]}]" }

    data class CitationAudit(val citedSourceIds: Set<String>, val hasUnmappedCitation: Boolean)

    internal fun citationMarkerCount(raw: String): Int = citationPattern.findAll(normalizeReferences(visible(raw))).count()

    fun visible(raw: String): String {
        val visible = StringBuilder()
        var cursor = 0
        while (cursor < raw.length) {
            val opening = reasoningMarks.mapNotNull { (open, close) -> raw.indexOf(open, cursor).takeIf { it >= 0 }?.let { Triple(it, open, close) } }
                .minByOrNull { it.first }
            if (opening == null) {
                val remainder = raw.substring(cursor)
                // While streaming, the start of a reasoning mark is held back until it is complete.
                val held = reasoningMarks.maxOf { (open, _) ->
                    (open.length - 1 downTo 1).firstOrNull { length -> remainder.endsWith(open.take(length)) } ?: 0
                }
                visible.append(remainder.dropLast(held))
                break
            }
            val (at, open, close) = opening
            visible.append(raw, cursor, at)
            val closing = raw.indexOf(close, at + open.length)
            if (closing < 0) break
            cursor = closing + close.length
        }
        // The answer is shown as Markdown, never typeset: math the model writes in LaTeX is turned into plain symbols.
        return MathText.readable(visible.toString().trimStart())
    }

    /** Normalizes model citation variants and removes placeholders that cannot open a source. */
    // A quoted line (a guide or reference quoted by the app) is the source's own words: "change to S8"
    // and "the airport train (S1)" are transit lines there, not citations to normalise or drop.
    private val quotedLine = Regex("(?m)^[ \\t]*>.*$")

    fun finalized(raw: String, sourceCount: Int): String {
        val sourceRange = 1..sourceCount.coerceAtLeast(0)
        // Without sources (the model's own words in a mixed answer) no line quotes one, and no citation may stay.
        if (sourceCount <= 0) return finalizedText(visible(raw), sourceRange)
        val kept = mutableListOf<String>()
        val shielded = quotedLine.replace(visible(raw)) { line -> kept += line.value; "\u0000${kept.size - 1}\u0000" }
        return finalizedText(shielded, sourceRange).replace(Regex("\u0000(\\d+)\u0000")) { kept[it.groupValues[1].toInt()] }
    }

    private fun finalizedText(text: String, sourceRange: IntRange): String {
        return normalizeReferences(text)
            // Small models commonly emit [1] despite being asked for [S1]. Normalize it so the
            // same citation chip and source navigation work instead of showing dead punctuation.
            .replace(citationPattern) { match ->
                val number = match.groupValues[1].toIntOrNull()
                if (number != null && number in sourceRange) "[S$number]" else ""
            }
            .replace(placeholderPattern, "")
            // The same source cited twice in a row ("[S3][S3]", seen from the reader on 4 Dec 2026) is one citation.
            .replace(Regex("(\\[S(\\d+)])(?:\\s*,?\\s*\\[S\\2])+"), "$1")
            .replace(Regex("(?:,\\s*)+(?=[.!?])"), "")
            .replace(Regex("[ \\t]+(?=[.,;:])"), "")
            // Collapse runs inside a line only: leading spaces mark a nested list item.
            .replace(Regex("(?<=\\S)[ \\t]{2,}"), " ")
            .trim()
    }

    /** Uses the same citation rules as [finalized], so metrics describe clickable sources. */
    fun citationAudit(raw: String, sourceCount: Int): CitationAudit {
        val visible = normalizeReferences(visible(raw))
        val validRange = 1..sourceCount.coerceAtLeast(0)
        val cited = linkedSetOf<String>()
        var unmapped = placeholderPattern.containsMatchIn(visible)
        citationPattern.findAll(visible).forEach { match ->
            val number = match.groupValues[1].toIntOrNull()
            if (number != null && number in validRange) {
                cited += "S$number"
            } else {
                unmapped = true
            }
        }
        return CitationAudit(cited, unmapped)
    }
}
