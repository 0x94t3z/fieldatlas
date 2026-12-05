package xyz.fieldatlas.assets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelChoiceTest {
    private val eightGb = 7_500_000_000L
    private val twelveGb = 11_760_000_000L
    private val sixGb = 6_008_807_424L
    private val fourGb = 3_790_000_000L

    private fun model(id: String, active: Boolean = false, version: String = "1.0.0") = InstalledAsset(
        id = id, version = version, type = PackType.MODEL, title = "$id title", license = "Apache-2.0",
        installedBytes = 1, manifestSha256 = "a".repeat(64), rootPath = "/unused/$id", active = active,
    )

    // A larger model that needs a 6 GB phone; no such download is offered now, but one installed
    // from a file or an earlier version is still held to its memory floor.
    private val largerOffer = ModelOffers.recommended.copy(id = "larger-test", name = "Larger model",
        minimumMemoryBytes = 5_500_000_000L, minimumMemoryLabel = "6 GB")
    private fun offerFor(id: String) = if (id == largerOffer.id) largerOffer else ModelOffers.byId(id)
    private fun chooseModel(models: List<InstalledAsset>, memory: Long, unfinished: String?) =
        chooseModel(models, memory, unfinished, ::offerFor)

    private val reader = model(ModelOffers.recommended.id)
    private val larger = model(largerOffer.id, active = true)

    @Test fun theSelectedModelLoadsWhenThePhoneHasTheMemory() {
        val choice = chooseModel(listOf(reader, larger), eightGb, unfinishedLoad = null)
        assertSame(larger, choice.pack)
        assertNull(choice.notice)
    }

    @Test fun withNothingSelectedTheFirstModelLoads() {
        assertSame(reader, chooseModel(listOf(reader, larger.copy(active = false)), eightGb, null).pack)
    }

    @Test fun aPhoneWithoutTheMemoryGetsTheRecommendedModelAndIsTold() {
        val choice = chooseModel(listOf(larger, reader), fourGb, null)
        assertSame(reader, choice.pack)
        assertEquals("Larger model needs a phone with 6 GB of memory or more, so Qwen3.5 2B reader answers instead.", choice.notice)
    }

    @Test fun withoutTheRecommendedModelTheReasonIsTheError() {
        val error = assertThrows(IllegalStateException::class.java) { chooseModel(listOf(larger), fourGb, null) }
        assertTrue(error.message!!, error.message!!.startsWith("Larger model needs a phone with 6 GB of memory or more."))
        assertTrue(error.message!!, "Download Qwen3.5 2B reader in Library" in error.message!!)
    }

    @Test fun aLoadTheAppDidNotSurviveFallsBackOnce() {
        val choice = chooseModel(listOf(reader, larger), eightGb, modelLoadKey(larger))
        assertSame(reader, choice.pack)
        assertEquals("Field Atlas closed while loading Larger model last time, so Qwen3.5 2B reader answers instead. Choose Larger model here to try it again.", choice.notice)
    }

    @Test fun anUnfinishedLoadOfAnotherModelOrVersionIsIgnored() {
        assertSame(larger, chooseModel(listOf(reader, larger), eightGb, "${larger.id}:0.9.0").pack)
        assertSame(larger, chooseModel(listOf(reader, larger), eightGb, modelLoadKey(reader)).pack)
    }

    @Test fun theRecommendedModelNeverFallsBack() {
        val selected = reader.copy(active = true)
        val choice = chooseModel(listOf(selected, larger.copy(active = false)), eightGb, modelLoadKey(selected))
        assertSame(selected, choice.pack)
        assertNull(choice.notice)
    }

    @Test fun withNothingToFallBackToAnInterruptedModelIsTriedAgainQuietly() {
        val choice = chooseModel(listOf(larger), eightGb, modelLoadKey(larger))
        assertSame(larger, choice.pack)
        // Tried again, since it is all there is, with no note about the earlier load.
        assertNull(choice.notice)
    }

    @Test fun anImportedModelIsNamedByItsTitle() {
        val imported = model("minicpm5-1b-q4-k-m", active = true)
        val choice = chooseModel(listOf(reader, imported), sixGb, modelLoadKey(imported))
        assertSame(reader, choice.pack)
        assertTrue(choice.notice!!, "loading minicpm5-1b-q4-k-m title last time" in choice.notice!!)
    }

    @Test fun noModelIsAnError() {
        assertThrows(IllegalStateException::class.java) { chooseModel(emptyList(), eightGb, null) }
    }

    @Test fun aLargerModelThatFitsTakesOverOnceDownloaded() {
        // The 4B fetched on a 12 GB phone that answered with Qwen3.5 2B is used from then on.
        assertTrue(takesOver(ModelOffers.larger, ModelOffers.compact.id, twelveGb))
        // Below 12 GB the 4B is not recommended (since 1.4.7): downloaded, it waits in Library until chosen.
        assertFalse(takesOver(ModelOffers.larger, ModelOffers.compact.id, eightGb))
        // Nothing in use yet: the download is the model.
        assertTrue(takesOver(ModelOffers.recommended, null, eightGb))
        // The 2B fetched as a fallback while the 4B answers waits in Library.
        assertFalse(takesOver(ModelOffers.recommended, ModelOffers.larger.id, eightGb))
        // The 4B fits a 6 GB phone but is not recommended there: downloaded, it waits in Library until chosen. A 4 GB
        // phone keeps the 2B. A model the app does not offer is left alone.
        assertFalse(takesOver(ModelOffers.larger, ModelOffers.recommended.id, sixGb))
        // The only model on the phone is the one used, whatever its size.
        assertTrue(takesOver(ModelOffers.larger, null, sixGb))
        assertFalse(takesOver(ModelOffers.larger, ModelOffers.recommended.id, fourGb))
        assertFalse(takesOver(ModelOffers.larger, "imported-model", eightGb))
    }

    // 5 Dec 2026 audit: the reader, offered first on every phone, was replaced by any larger model downloaded after it.
    @Test fun theReaderIsNotReplacedByALargerDownload() {
        for (memory in listOf(fourGb, sixGb, eightGb, twelveGb, 16_000_000_000L)) {
            assertFalse(takesOver(ModelOffers.compact, ModelOffers.recommended.id, memory))
            assertFalse(takesOver(ModelOffers.larger, ModelOffers.recommended.id, memory))
        }
        // The reader fetched where Qwen3.5 2B, the default before 1.5.0, answers is used from then on.
        assertTrue(takesOver(ModelOffers.recommended, ModelOffers.compact.id, sixGb))
        assertTrue(takesOver(ModelOffers.recommended, ModelOffers.compact.id, twelveGb))
    }

    // Gemma 4 26B, retired in 1.4.3, stayed selected on a phone after updates (3 Dec 2026).
    private val gemma = model(ModelOffers.largest.id, active = true)
    private val fourB = model(ModelOffers.larger.id)

    @Test fun aRetiredModelGivesWayToTheBestOfferedOneInstalled() {
        // With no smaller model on the phone, the 4B answers on 12 GB.
        val choice = chooseModel(listOf(gemma, fourB), twelveGb, null, ::offerFor)
        assertSame(fourB, choice.pack)
        assertEquals("Gemma 4 26B is no longer offered: on a phone it can take far too long to answer, so " +
            "${ModelOffers.larger.name} answers instead. Choose Gemma 4 26B here to use it again.", choice.notice)
        // Since 1.5.0 the smaller model setup offers first is preferred on every phone.
        assertSame(reader, chooseModel(listOf(gemma, reader, fourB), twelveGb, null, ::offerFor).pack)
        assertSame("the 4B is not recommended on 6 GB: the reader answers", reader,
            chooseModel(listOf(gemma, reader, fourB), sixGb, null, ::offerFor).pack)
    }

    @Test fun aRetiredModelChosenAgainIsKept() {
        val choice = chooseModel(listOf(gemma, reader), twelveGb, null, ::offerFor, keepRetired = true)
        assertSame(gemma, choice.pack)
        assertNull(choice.notice)
    }

    @Test fun aRetiredModelAloneStaysWithANoteToDownloadTheRecommendedOne() {
        val choice = chooseModel(listOf(gemma), twelveGb, null, ::offerFor)
        assertSame(gemma, choice.pack)
        assertTrue(choice.notice!!, "Download ${ModelOffers.recommended.name} in Library" in choice.notice!!)
    }

    @Test fun onlyTheModelNoLongerOfferedIsRetired() {
        assertTrue(isRetiredModel(ModelOffers.largest.id))
        assertFalse(isRetiredModel(ModelOffers.recommended.id))
        assertFalse(isRetiredModel(ModelOffers.larger.id))
        assertFalse("an imported model is not retired", isRetiredModel("imported-own-model"))
    }

    // A phone set up before the reader was the default has Qwen3.5 2B: a failed larger load falls back to it.
    @Test fun aPhoneWithTheEarlierDefaultFallsBackToIt() {
        val earlier = model(ModelOffers.compact.id)
        val choice = chooseModel(listOf(earlier, larger), eightGb, modelLoadKey(larger))
        assertSame(earlier, choice.pack)
        assertEquals("Field Atlas closed while loading Larger model last time, so Qwen3.5 2B answers instead. " +
            "Choose Larger model here to try it again.", choice.notice)
        assertEquals("a small model loads unguarded", earlier.id,
            chooseModel(listOf(earlier.copy(active = true), larger.copy(active = false)), eightGb, modelLoadKey(earlier)).pack.id)
    }

    @Test fun aRetiredModelGivesWayToTheReaderOverTheEarlierDefault() {
        val reader = model(ModelOffers.recommended.id)
        val earlier = model(ModelOffers.compact.id)
        assertSame(reader, chooseModel(listOf(gemma, earlier, reader), sixGb, null, ::offerFor).pack)
    }
}
