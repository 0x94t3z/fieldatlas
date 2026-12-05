package xyz.fieldatlas.assets

/** An answer model the app can download, pinned to one verified file. */
data class ModelOffer(
    val id: String,
    val version: String,
    /** Short name for setup and Library. */
    val name: String,
    /** Manifest title, as in the model's registry file under models/. */
    val title: String,
    val license: String,
    val bytes: Long,
    val sha256: String,
    val url: String,
    val description: String,
    /** A few words beside the size in Library's list: what sets it apart. */
    val line: String = "",
    /** Setup's line on what choosing it trades, as measured: how it answers and how often it gets details wrong. */
    val tradeOff: String = "",
    /** Phones reporting less total memory are not offered this model and do not load it. */
    val minimumMemoryBytes: Long = 0,
    /** The memory a buyer would see on the box, for messages: "6 GB". */
    val minimumMemoryLabel: String = "",
    /** Tokens this model may reason for before an answer from its own knowledge; 0: it answers straight away. */
    val thinkingBudget: Int = 0,
    /**
     * Whether an ordinary question is answered from this model's own knowledge, with the passages found listed
     * under it, instead of from the passages alone. The 2B knows too little for it: on 40 sealed questions (set 37,
     * two blind rounds) it fell from 26.0% to 20.6% of web-and-AI answers, with four times the grader annotations.
     */
    val knowledgeFirst: Boolean = false,
    /**
     * Whether this model writes a first-aid answer for the situation asked about, with the official guide as its source,
     * instead of the app showing the guide as published. On 40 fresh first-aid questions (set 45, ten blind graders)
     * Gemma 4 26B went from 20 to 32 good answers with fewer flagged unsafe (2 to 1); the 4B given the same made more
     * errors (1.35 wrong details per answer) and 9 unsafe answers, so it keeps the published guides.
     */
    val writesFirstAid: Boolean = false,
    /**
     * Whether this model was trained to answer from numbered passages, cite them and say when they do not answer. Its
     * answer is written in one turn and shown as it is written; a model without that training has its draft reviewed
     * in a second turn before it is shown.
     */
    val readsPassages: Boolean = false,
    /**
     * Whether llama.cpp copies this model's weights into its faster in-memory layouts when loading. The copy cannot be
     * reclaimed by Android: Gemma's took 5.9 GB on a 12 GB phone and got the app killed while loading; mapped from the
     * file instead it needed 0.56 GB and wrote just as fast (13.6 against 13.8 tokens a second).
     */
    val repackWeights: Boolean = true,
    /** Phones reporting less memory load this model without the repacked copy, whatever [repackWeights] says. */
    val repackMinimumMemoryBytes: Long = 0,
    /**
     * Phones reporting less memory are still offered this model, with a warning, but it is never their recommended
     * choice and never takes over by itself (see [takesOver]).
     */
    val recommendedMinimumMemoryBytes: Long = 0,
) {
    fun fits(deviceMemoryBytes: Long): Boolean = deviceMemoryBytes >= minimumMemoryBytes

    /** Whether this is a model to recommend on this phone, not only one it can load. */
    fun recommendedOn(deviceMemoryBytes: Long): Boolean = fits(deviceMemoryBytes) && deviceMemoryBytes >= recommendedMinimumMemoryBytes

    /** Loads on this phone but answers slowly there; the person is told before choosing it. */
    fun slowOn(deviceMemoryBytes: Long): Boolean = fits(deviceMemoryBytes) && !recommendedOn(deviceMemoryBytes)

    /** Whether this phone loads the model with llama.cpp's repacked copy of the weights. */
    fun repacksOn(deviceMemoryBytes: Long): Boolean = repackWeights && deviceMemoryBytes >= repackMinimumMemoryBytes
}

object ModelOffers {
    /**
     * Qwen3.5 2B as published, from models/compact-qwen3.5-2b.example.json: the default until 1.4.11. Where the saved
     * passages say too little it also answers from what it knows, marked unverified. Phones that have it keep it.
     */
    val compact = ModelOffer(
        id = "qwen3.5-2b-q4-k-m",
        version = "1.0.0",
        name = "Qwen3.5 2B",
        title = "Qwen3.5 2B — Q4_K_M Compact",
        license = "Apache-2.0",
        bytes = 1_396_198_496L,
        sha256 = "57a1085840f497d764a7fc5d346922dbde961efb54cc792ea81d694fd846a1d8",
        url = "https://huggingface.co/bartowski/Qwen_Qwen3.5-2B-GGUF/resolve/7d26695454df6de5fbcce2e58681e62dae06ce43/Qwen_Qwen3.5-2B-Q4_K_M.gguf",
        description = "Qwen3.5 2B as published. It answers from your saved passages, with citations, and where they say " +
            "too little, from what it knows, marked as not checked. Runs on phones with 4 GB of memory.",
        line = "Also answers from memory",
        tradeOff = "Answers from your saved passages, and from memory where they say too little.",
    )

    /**
     * The fuller choice where it fits, from models/compact-qwen3.5-4b.example.json. Answering from its own knowledge it
     * reached 41.8% of web-and-AI answers on 40 sealed questions (set 37, two blind rounds) against 26.0% for the 2B
     * answering from the passages, but with more wrong details: 1.93 grader annotations per answer against 0.69. (Citing
     * the passages, it drew 0.30 against the 2B's 0.62 on sets 28 and 29; that is no longer how it answers.) With
     * llama.cpp's repacked copy of the weights it needs about 3.1 GB that
     * Android cannot reclaim, which left a 6 GB Redmi 13C 0.43 GB of free memory; mapped from the file instead it needs
     * 0.3 GB and left 3.2 GB free, reading 3.3 and writing 2.2 tokens a second (against 8.0 and 2.6), so a knowledge
     * answer takes about three minutes there. 6 GB phones report about 5,900,000,000 bytes and 4 GB phones about
     * 3,800,000,000; from 8 GB (about 7,500,000,000) there is room for the faster copy.
     */
    val larger = ModelOffer(
        id = "qwen3.5-4b-q4-k-m",
        version = "1.0.0",
        name = "Qwen3.5 4B",
        title = "Qwen3.5 4B — Q4_K_M",
        license = "Apache-2.0",
        bytes = 3_013_027_808L,
        sha256 = "13c16f426047e2de38cd075bdade4a7bcbc8c774384876f677740cda65f8a983",
        url = "https://huggingface.co/bartowski/Qwen_Qwen3.5-4B-GGUF/resolve/4168f45a16a1290d65a4ec0fa312ae917a4c15d6/Qwen_Qwen3.5-4B-Q4_K_M.gguf",
        description = "Fuller answers, from what it knows rather than from your saved passages, with more details to " +
            "check than Qwen3.5 2B: check what matters in the passages listed under each answer. Slower to answer.",
        line = "Fuller answers, slower",
        tradeOff = "Fuller answers from what it knows. More details to check.",
        minimumMemoryBytes = 5_000_000_000L,
        minimumMemoryLabel = "6 GB",
        repackMinimumMemoryBytes = 7_000_000_000L,
        // On a 6 GB Redmi 13C, mapped from its file, answers took 3 to 6 minutes in airplane mode (24 Oct, six questions asked twice)
        // and one took 47 minutes with Wi-Fi on and other apps awake, while Android was killing apps for memory.
        // From 1.4.7 to 1.4.11 the 2B was the recommended choice below 12 GB, and since 1.5.0 the reader is on every phone;
        // the 4B stays available, with that warning below 12 GB. On 12 GB phones
        // contributors timed it at 27 s to 1.5 min (OnePlus 13R) and up to 5.5 min (POCO X6 Neo); fast answers from the saved
        // passages come first (2 Nov 2026), so the 4B is recommended only where it is quick enough.
        recommendedMinimumMemoryBytes = 11_000_000_000L,
        // From its own knowledge: 33.7% -> 41.8% on set 37, 39.8% -> 56-58% on set 34 (two blind rounds each).
        knowledgeFirst = true,
    )

    /**
     * The most accurate choice, for phones with 12 GB of memory, from models/compact-gemma-4-26b-a4b.example.json: a
     * mixture of experts that reads about 4B of its 26B parameters for each word, so it answers about as fast as the
     * 4B while knowing far more. Answering from its own knowledge and reasoning first it scored 82.5% of web-and-AI
     * answers on 24 sealed questions (set 33, two blind rounds), against 62.0% for the 4B, with 0.23 grader annotations
     * per answer. The 10.5 GB file is mapped from storage, not copied; 12 GB phones report about 11,500,000,000 bytes.
     *
     * No longer offered since 1.4.3: on a 16 GB Oppo Find X9 Ultra (1 Nov 2026) it gave no answer in over 50 minutes
     * while the 4B answered in about 8 seconds, and it had only been timed on an emulator. Kept so a copy already on a
     * phone, or imported, still loads mapped from its file: as an unknown model a 12 GB phone would copy all of it.
     */
    val largest = ModelOffer(
        id = "gemma-4-26b-a4b-ud-q2-k-xl",
        version = "1.0.0",
        name = "Gemma 4 26B",
        title = "Gemma 4 26B-A4B — UD-Q2_K_XL",
        license = "Apache-2.0",
        bytes = 10_546_934_240L,
        sha256 = "2a1d26dfe6ea00a467940a5728316af6edb366bbdba950d65b85d232392fb658",
        url = "https://huggingface.co/unsloth/gemma-4-26B-A4B-it-GGUF/resolve/c099eb48e663fd284577b04978a94ffccb261841/gemma-4-26B-A4B-it-UD-Q2_K_XL.gguf",
        description = "No longer offered: on a real phone it can take far too long to answer. The Qwen3.5 2B reader is " +
            "recommended instead; you can remove this model in Library to free 10.55 GB.",
        line = "No longer offered",
        tradeOff = "No longer offered: on a real phone it can take far too long to answer.",
        minimumMemoryBytes = 10_500_000_000L,
        minimumMemoryLabel = "12 GB",
        thinkingBudget = 2048,
        knowledgeFirst = true,
        writesFirstAid = true,
        repackWeights = false,
    )

    /**
     * Qwen3.5 2B fine-tuned to read: it answers from the numbered passages it is given, cites them, and says plainly when
     * they do not answer, from models/compact-fieldatlas-reader-2b.example.json. The winner of the reader bounty (poidh
     * #45, claim 401, trained by lufiaq): on the 68 sealed questions it answered 86.8% correctly against 36.8% for
     * Qwen3.5 2B, and was graded 8.1 to 8.2 of 10 against 5.1 to 5.5 in the blind reads. On 30 app questions on the Mac
     * (4 Dec 2026) it answered about twice as fast and replaced quote dumps and unverified explanations with cited
     * answers; where no passage answers it says so instead of answering from memory. The default from 1.5.0 (owner's
     * decision, 4 Dec 2026): smaller models that read the sources were the ask of the 3 Dec feedback. Checked in the app
     * on an emulator (downloaded, verified, cited answers in 15 to 19 s); not yet timed on a phone.
     */
    val recommended = ModelOffer(
        id = "fieldatlas-reader-qwen3.5-2b-q4-k-m",
        version = "1.0.0",
        name = "Qwen3.5 2B reader",
        title = "Field Atlas reader — Qwen3.5 2B fine-tune, Q4_K_M",
        license = "Apache-2.0",
        bytes = 1_312_164_768L,
        sha256 = "42052067f9d2512d1a1df72a2f66b0a15fb6038d612d3cc2e2daf5728f16541b",
        url = "https://huggingface.co/lufiaq/fieldatlas-reader-qwen3.5-2b-gguf/resolve/79f01c4faf9b0a160e2ac902f9fd032324d3aba7/fieldatlas-reader-qwen3.5-2b-Q4_K_M.gguf",
        description = "The default model: Qwen3.5 2B trained to answer from your saved passages. It cites them, says " +
            "plainly when they do not answer instead of answering from memory, and runs on phones with 4 GB of memory.",
        line = "Reads your sources, cites them",
        tradeOff = "Answers only from your saved passages, with citations. Says so when they don't answer.",
        readsPassages = true,
    )

    /**
     * The reader first on every phone, Qwen3.5 2B, and the 4B on phones with the memory for it. Gemma 4 E2B was tried as a
     * second choice;
     * asked 20 fresh questions in the app on a Redmi 13C and graded blind, it scored 3.75 of 10 against 4.65 for
     * Qwen3.5 2B, answering "the excerpts do not contain this" where Qwen explained.
     */
    val offered = listOf(recommended, compact, larger)

    /** Every model the app recognises: the offered ones and [largest], which is no longer offered but may be on a phone. */
    val all = offered + largest

    /**
     * What setup offers this phone, best first: the reader on every phone (owner's decision, 5 Dec 2026: a small model
     * that reads the sources was the ask of the 3 Dec feedback), then the others it can load. Below 12 GB those are the
     * 2B, then the 4B with its warning; from 12 GB the 4B, then the 2B.
     */
    fun forDevice(deviceMemoryBytes: Long): List<ModelOffer> =
        offered.filter { it.fits(deviceMemoryBytes) }
            .sortedWith(compareByDescending<ModelOffer> { it.recommendedOn(deviceMemoryBytes) }.thenBy { PREFERENCE.indexOf(it) })

    /** Best first among the models a phone is recommended: the reader, then the 4B where it is quick enough, then the 2B. */
    private val PREFERENCE by lazy { listOf(recommended, larger, compact) }

    /** The small models: a load that failed or ran out of memory falls back to one of these, and they load unguarded. */
    val small: List<ModelOffer> by lazy { listOf(recommended, compact) }

    /** Said wherever a model that is slow on this phone can be chosen (setup, Library). */
    const val SLOW_ON_THIS_PHONE = "Slow on this phone's memory: answers take several minutes, and can take much longer " +
        "while other apps are open. The Qwen3.5 2B reader is recommended here."

    fun byId(id: String): ModelOffer? = all.firstOrNull { it.id == id }
}
