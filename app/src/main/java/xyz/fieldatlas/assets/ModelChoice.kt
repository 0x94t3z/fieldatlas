package xyz.fieldatlas.assets

/** The model pack to load, and a note for the user when it is not the one they selected. */
data class ModelChoice(val pack: InstalledAsset, val notice: String? = null)

/** How a model pack is named in [chooseModel]'s unfinished-load record. */
fun modelLoadKey(pack: InstalledAsset): String = "${pack.id}:${pack.version}"

/**
 * Picks the installed model to load: the selected one, unless this phone has too little memory
 * for it or the app ended while loading it, or just after, last time ([unfinishedLoad], a
 * [modelLoadKey]). Then the recommended model answers instead when it is installed, because
 * running out of memory again can freeze or restart the phone.
 */
fun chooseModel(
    models: List<InstalledAsset>,
    deviceMemoryBytes: Long,
    unfinishedLoad: String?,
    offerFor: (String) -> ModelOffer? = ModelOffers::byId,
    /** The person chose the model no longer offered again in Library, after the app had moved them off it. */
    keepRetired: Boolean = false,
    retired: (String) -> Boolean = ::isRetiredModel,
): ModelChoice {
    val selected = models.firstOrNull { it.active } ?: models.firstOrNull()
        ?: error("Install a verified model pack first")
    // A model no longer offered stays selected after an update unless the app moves the phone off it: on 3 Dec 2026 a
    // phone still answered with Gemma 4 26B, retired in 1.4.3, and a question ran for over an hour. The best offered
    // model installed answers instead, and the note says how to go back.
    if (retired(selected.id) && !keepRetired) {
        val name = offerFor(selected.id)?.name ?: selected.title
        // In the order setup offers this phone the models (ModelOffers.forDevice), best first.
        val best = ModelOffers.forDevice(deviceMemoryBytes).map { it.id }
        val replacement = models.filter { model -> !retired(model.id) && offerFor(model.id)?.fits(deviceMemoryBytes) == true }
            .sortedBy { model -> best.indexOf(model.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
            .firstOrNull()
        return if (replacement != null) ModelChoice(replacement,
            "$name is no longer offered: on a phone it can take far too long to answer, so " +
                "${offerFor(replacement.id)?.name ?: replacement.title} answers instead. Choose $name here to use it again.")
        else ModelChoice(selected, "$name is no longer offered: on a phone it can take far too long to answer. " +
            "Download ${ModelOffers.recommended.name} in Library for much faster answers.")
    }
    val recommended = ModelOffers.recommended
    val offer = offerFor(selected.id)
    val tooLarge = offer != null && !offer.fits(deviceMemoryBytes)
    val small = ModelOffers.small
    val interrupted = small.none { it.id == selected.id } && unfinishedLoad == modelLoadKey(selected)
    if (!tooLarge && !interrupted) return ModelChoice(selected)
    val name = offer?.name ?: selected.title
    // A small model answers instead: the reader, or Qwen3.5 2B on a phone set up before the reader was the default.
    val fallback = small.firstNotNullOfOrNull { want ->
        models.firstOrNull { it.id == want.id && it.version == want.version } ?: models.firstOrNull { it.id == want.id }
    }
    val fallbackName = fallback?.let { offerFor(it.id)?.name ?: it.title } ?: recommended.name
    if (fallback == null) {
        check(!tooLarge) {
            "$name needs a phone with ${offer?.minimumMemoryLabel} of memory or more. " +
                "Download ${recommended.name} in Library to answer on this phone."
        }
        // Nothing smaller to fall back to: the model is simply tried again. A note about the earlier load only
        // worried people whose phone loaded it fine the second time, and there was nothing for them to do.
        return ModelChoice(selected)
    }
    // The fallback becomes the selected model, so the note says how to go back: it stays in Library until a model is chosen.
    return ModelChoice(fallback, if (tooLarge) {
        "$name needs a phone with ${offer?.minimumMemoryLabel} of memory or more, so $fallbackName answers instead."
    } else {
        "Field Atlas closed while loading $name last time, so $fallbackName answers instead. Choose $name here to try it again."
    })
}

/**
 * Whether a model just downloaded is used from then on: when nothing is in use ([activeId] null); when it is the reader
 * and Qwen3.5 2B, the default before 1.5.0, answers; or when it is recommended for this phone and larger than the one in
 * use, as the 4B fetched on a 12 GB phone that answered with the 2B. The reader, offered first on every phone since
 * 1.5.0, is never replaced this way: on 5 Dec 2026 a reader user who added Qwen3.5 2B, a larger file, was switched to it
 * without a word. A smaller model kept as a fallback, or one only allowed here (the 4B on a 6 GB phone), waits in
 * Library; a model the app does not offer is never replaced.
 */
fun takesOver(offer: ModelOffer, activeId: String?, deviceMemoryBytes: Long, offerFor: (String) -> ModelOffer? = ModelOffers::byId): Boolean {
    if (!offer.fits(deviceMemoryBytes)) return false
    if (activeId == null) return true
    if (activeId == offer.id) return false
    if (activeId == ModelOffers.recommended.id) return false
    if (offer.id == ModelOffers.recommended.id && activeId == ModelOffers.compact.id) return true
    // A model this phone is not recommended (the 4B on a 6 GB phone) waits in Library until it is chosen there.
    if (!offer.recommendedOn(deviceMemoryBytes)) return false
    val active = offerFor(activeId) ?: return false
    return offer.bytes > active.bytes
}

/** A model the app recognises but no longer offers ([ModelOffers.largest], Gemma 4 26B since 1.4.3). */
fun isRetiredModel(id: String): Boolean = ModelOffers.all.any { it.id == id } && ModelOffers.offered.none { it.id == id }
