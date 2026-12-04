package xyz.fieldatlas.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.fieldatlas.proof.ProofFact
import xyz.fieldatlas.proof.ProofOrigin
import xyz.fieldatlas.proof.ProofState
import xyz.fieldatlas.ui.markdown.MarkdownBlock
import xyz.fieldatlas.ui.markdown.MarkdownInline
import xyz.fieldatlas.ui.markdown.parseAnswerMarkdown
import xyz.fieldatlas.ui.markdown.shortSourceTitle
import xyz.fieldatlas.ui.more.phoneFacts
import xyz.fieldatlas.ui.presentation.displayVersion
import xyz.fieldatlas.ui.research.answerCardPreview
import xyz.fieldatlas.ui.research.readableHours
import xyz.fieldatlas.assets.InstalledAsset
import xyz.fieldatlas.assets.KnowledgeCatalog
import xyz.fieldatlas.assets.PackType
import xyz.fieldatlas.ui.presentation.knowledgeCategory
import xyz.fieldatlas.ui.presentation.knowledgeOrder
import xyz.fieldatlas.ui.presentation.toAssetCardModel

class UiPolishTest {
    @Test fun mapHoursReadAsPlainWords() {
        assertEquals("Daily 12:00–23:00", readableHours("Mo-Su 12:00-23:00"))
        assertEquals("Mon–Fri 09:00–19:00 · Sat 09:00–14:00", readableHours("Mo-Fr 09:00-19:00; Sa 09:00-14:00"))
        assertEquals("Sat–Sun, holidays 13:00–23:00", readableHours("Sa-Su,PH 13:00-23:00"))
        assertEquals("Sun closed", readableHours("Su off"))
        assertEquals("Open 24 hours", readableHours("24/7"))
        // Guide text is not OpenStreetMap syntax: "We" is not Wednesday, "off" is not closed.
        assertEquals("Mo-Fr 17:00–19:00 happy hour, 50% off drinks", readableHours("Mo-Fr 17:00-19:00 happy hour, 50% off drinks"))
        assertEquals("We open at 9", readableHours("We open at 9"))
        assertEquals("Mon–Fri 09:00–12:00, 13:00–18:00", readableHours("Mo-Fr 09:00-12:00,13:00-18:00"))
        // An unfamiliar rule is still shown, not dropped.
        assertEquals("sunrise–sunset", readableHours("sunrise–sunset"))
    }

    @Test fun citationsFollowTheirSentencesPunctuation() {
        val inlines = (parseAnswerMarkdown("Keep the cord away from the worktop [S1]. Do not open the lid [S1][S2].").single()
            as MarkdownBlock.Paragraph).content
        assertEquals(listOf(
            MarkdownInline.Text("Keep the cord away from the worktop."), MarkdownInline.Citation(1),
            MarkdownInline.Text(" Do not open the lid."), MarkdownInline.Citation(1), MarkdownInline.Citation(2),
        ), inlines)
    }

    @Test fun punctuationAfterBoldTextAlsoMovesBeforeTheCitation() {
        val inlines = (parseAnswerMarkdown("Fire **112** [S1].").single() as MarkdownBlock.Paragraph).content
        assertEquals(listOf(MarkdownInline.Text("Fire "), MarkdownInline.Strong(listOf(MarkdownInline.Text("112"))),
            MarkdownInline.Text("."), MarkdownInline.Citation(1)), inlines)
        val adjacent = (parseAnswerMarkdown("Fire **112**[S1].").single() as MarkdownBlock.Paragraph).content
        assertEquals(listOf(MarkdownInline.Text("Fire "), MarkdownInline.Strong(listOf(MarkdownInline.Text("112"))),
            MarkdownInline.Text("."), MarkdownInline.Citation(1)), adjacent)
    }

    @Test fun aFullStopAfterTwoCitationsStaysAfterThem() {
        val inlines = (parseAnswerMarkdown("Water boils at 100 °C [S1], [S2].").single() as MarkdownBlock.Paragraph).content
        assertEquals(listOf(MarkdownInline.Text("Water boils at 100 °C,"), MarkdownInline.Citation(1), MarkdownInline.Text(" "),
            MarkdownInline.Citation(2), MarkdownInline.Text(".")), inlines)
    }

    @Test fun aSourcesLicenceComesFromWhereItWasTaken() {
        assertEquals("CC BY-SA 4.0", xyz.fieldatlas.ui.presentation.licenceOfSource("https://en.wikipedia.org/w/index.php?oldid=1"))
        assertEquals("CC BY-SA 4.0", xyz.fieldatlas.ui.presentation.licenceOfSource("https://en.wikivoyage.org/wiki/Lyon"))
        assertEquals("ODbL 1.0", xyz.fieldatlas.ui.presentation.licenceOfSource("https://www.openstreetmap.org/node/1"))
        // A site that does not settle it gets no licence rather than a guessed one.
        assertEquals(null, xyz.fieldatlas.ui.presentation.licenceOfSource("https://example.org/paper"))
        assertEquals(null, xyz.fieldatlas.ui.presentation.licenceOfSource("Saved travel"))
    }

    @Test fun bothScreensCountCitedSourcesByDocument() {
        val a = xyz.fieldatlas.research.Evidence("doc", "doc:0", "Article", "https://en.wikipedia.org/a", "One.", 0.0)
        val b = a.copy(chunkId = "doc:1", text = "Two.")
        assertEquals(1, xyz.fieldatlas.ui.research.citedSourceDocuments("One [S1]. Two [S2].", listOf(a, b)))
    }

    @Test fun sourceLabelsAndVersionsReadCleanly() {
        assertEquals("Japanese phrasebook · Basics", shortSourceTitle("Japanese phrasebook — Phrase list > Basics"))
        assertEquals("ui-check-kettle-manual.txt", shortSourceTitle("ui-check-kettle-manual.txt"))
        assertEquals("2026.10.12", displayVersion("2026.10.12-native-compressed-preview"))
        assertEquals("1.2.0", displayVersion("1.2.0"))
        assertEquals("preview", displayVersion("preview"))
    }

    @Test fun phoneDetailsLeadWithWhatPeopleRead() {
        fun fact(label: String, value: String, state: ProofState = ProofState.Info) = ProofFact(label, value, ProofOrigin.OsReport, state)
        val (everyday, internals) = phoneFacts(listOf(fact("Device", "Xiaomi 23108RN04Y"), fact("Android API", "33"),
            fact("ABIs", "arm64-v8a"), fact("Physical memory", "6.01 GB"), fact("PSS", "1.77 GB"),
            fact("RSS", "Not measured", ProofState.Missing)))
        assertEquals(listOf("Device", "Android", "Memory"), everyday.map { it.label })
        assertEquals("13", everyday[1].value)
        assertEquals(listOf("ABIs", "PSS"), internals.map { it.label })
    }

    @Test fun aListAnswerPreviewNamesWhatFollows() {
        val preview = answerCardPreview("Nearest saved places to your current location:\n\n- **Apotek Sehat**, 27 km north-east [S1]")
        assertEquals("Nearest saved places to your current location: Apotek Sehat, 27 km north-east", preview)
    }

    @Test fun discoverAndLibraryListCollectionsByCategoryThenAToZ() {
        val catalog = KnowledgeCatalog.parse(java.io.File("src/main/assets/knowledge/catalog.json").readText()).packs
        val discover = catalog.sortedWith(knowledgeOrder({ knowledgeCategory(it.id, it.category) }, { it.title }))
            .map { it.id }
        val declared = catalog.associate { it.id to it.category }
        val installed = catalog.reversed().map { InstalledAsset(it.id, it.version, PackType.KNOWLEDGE, it.title, it.license, 1, "a", "/x") }
        val library = installed.sortedWith(knowledgeOrder({ knowledgeCategory(it.id, declared[it.id].orEmpty()) },
            { it.toAssetCardModel().title })).map { it.id }
        assertEquals(discover, library)
        assertEquals(listOf("wikipedia-encyclopedia", "encyclopedia-index", "osm-essentials", "wikivoyage-places", "osm-vegan-places",
            "wikivoyage-guides", "practical-skills", "world-knowledge-biology", "crypto-ethereum", "openstax-elementary-algebra",
            "openstax-introductory-statistics", "openstax-maths-stats"), discover)
    }
}
