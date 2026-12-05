package xyz.fieldatlas.research

/**
 * What a question ends with when the model is too slow for the phone it runs on. Any model file can be imported, and a
 * model that keeps reading or writing slowly never trips the no-progress guard: on 4 Dec 2026 one question was still
 * being answered after 73 minutes. The run is stopped instead, and the page shows what the search had already found.
 */
internal object SlowModelAnswer {
    /**
     * A run whose model has not begun its answer after this long, not counting a model load, is stopped. On a 6 GB phone
     * the 4B took 141 to 489 s an answer, most of it writing, which is not counted against this limit once begun.
     */
    const val WAIT_MILLIS = 5 * 60_000L
    /** A run still writing after this long, not counting a model load, is stopped with what it wrote. */
    const val LIMIT_MILLIS = 15 * 60_000L
    /** How long a model load may run uncounted; past it the limits count again, so a load that hangs still ends. */
    const val LOAD_ALLOWANCE_MILLIS = 10 * 60_000L
    /** The reader's short note under a list of places is given up after this long; the list is already the answer. */
    const val NOTE_MILLIS = 2 * 60_000L

    const val ADVICE = "_If this keeps happening, choose a smaller model in Library._"
    private const val QUOTE_CHARS = 320

    data class Result(val text: String, val sources: List<Evidence>, val cited: Set<String>)

    private fun minutes(millis: Long): String = (millis / 60_000L).coerceAtLeast(1L).let { if (it == 1L) "1 minute" else "$it minutes" }

    /**
     * The answer for a run stopped before the model wrote anything. Text the app had already placed ([lead], a source's
     * own words) stays as it is. Otherwise the closest passage is quoted: the one picked for the question ([preview],
     * when [previewChosen]) or the first the search settled on, never a row of map fields. Its sentence that answers
     * the question is quoted when one plainly does, otherwise its opening.
     */
    fun unstarted(question: String, lead: String, sources: List<Evidence>, preview: Evidence?, previewChosen: Boolean, waitedMillis: Long,
                  stillWorking: Boolean = false): Result {
        val waited = minutes(waitedMillis)
        val stopped = if (stillWorking) "The model was still working on its answer after $waited, so it was stopped"
            else "The model was stopped after $waited without starting its answer"
        if (lead.isNotBlank()) return Result(
            lead.trimEnd() + "\n\n_" + (if (stillWorking) "The model was still working on its answer after $waited, so it was stopped."
                else "The model had not added its answer after $waited, so it was stopped.") + "_ $ADVICE",
            sources, AnswerText.citationAudit(lead, sources.size).citedSourceIds,
        )
        val picked = if (previewChosen) preview else sources.firstOrNull() ?: preview
        val best = (listOfNotNull(picked) + sources + listOfNotNull(preview)).firstOrNull { !VenueLookup.onlyListings(listOf(it)) && quote(question, it) != null }
            ?: return Result("$stopped, and the search found no passage for this question in your saved sources.\n\n$ADVICE",
                sources, emptySet())
        val listed = if (sources.any { it.chunkId == best.chunkId }) sources else listOf(best) + sources
        val id = "S${listed.indexOfFirst { it.chunkId == best.chunkId } + 1}"
        return Result(
            "$stopped. This is the closest passage the search found in your saved sources, not a written answer:\n\n" +
                "> ${quote(question, best)} [$id]\n\n$ADVICE",
            listed, setOf(id),
        )
    }

    /** [shown], the answer as far as the model wrote it, marked unfinished. */
    fun unfinished(shown: String, limitMillis: Long): String = shown.trimEnd() +
        "\n\n_Stopped after ${minutes(limitMillis)} while the model was still writing, so the answer above is unfinished._ $ADVICE"

    private fun quote(question: String, passage: Evidence): String? {
        val text = MathText.display(EvidenceRelevance.passageText(passage.text))
        val flat = text.replace(Regex("\\s+"), " ").trim()
        if (flat.isEmpty()) return null
        return (AnswerSentence.pick(question, text) ?: SourceLead.leadText(text))?.replace(Regex("\\s+"), " ")?.trim()?.takeIf(String::isNotEmpty)
            ?: if (flat.length <= QUOTE_CHARS) flat else flat.take(QUOTE_CHARS).substringBeforeLast(' ') + "…"
    }
}
