package xyz.fieldatlas.assets

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeCatalogTest {
    @Test fun replacementIdsMustBeSafeUniqueAndNotSelfReferences() {
        val entry = KnowledgeCatalogRepositoryTest.entry("compressed")
        for (replaces in listOf("[\"compressed\"]", "[\"../old\"]", "[\"old\",\"old\"]")) {
            assertThrows(IllegalArgumentException::class.java) {
                KnowledgeCatalog.parse("""{"schemaVersion":1,"packs":[${entry.dropLast(1)},"replaces":$replaces}]}""")
            }
        }
    }
    @Test fun compressedDownloadSpaceMatchesExpandedPayloadAndResume() {
        val pack = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText()).packs
            .single { it.id == "wikipedia-encyclopedia" }
        assertEquals(34_990_585_497L, pack.downloadGrowthBytes())
        assertEquals(35_502_585_497L, pack.downloadFreeBytes())
        assertEquals(pack.downloadFreeBytes() - 1_000_000_000L, pack.downloadFreeBytes(1_000_000_000L))
        assertEquals(pack.downloadFreeBytes(), pack.downloadFreeBytes(-1))
        assertEquals(24_859_052_005L, pack.downloadFreeBytes(Long.MAX_VALUE))
        val legacy = pack.copy(bytes = 1000, installedBytes = null)
        assertEquals(2000L + StorageBudget.METADATA_RESERVE_BYTES, legacy.downloadGrowthBytes())
    }
    @Test fun expandedSizeIsOptionalForOldCatalogsAndStrictWhenProvided() {
        val entry = KnowledgeCatalogRepositoryTest.entry("compressed")
        fun catalog(size: Long) = """{"schemaVersion":1,"packs":[${entry.dropLast(1)},"installedBytes":$size}]}"""
        assertEquals(24_346_003_429L, KnowledgeCatalog.parse(catalog(24_346_003_429L)).packs.single().installedBytes)
        for (size in listOf(0L, -1L, 50_000_000_001L)) {
            assertThrows(IllegalArgumentException::class.java) { KnowledgeCatalog.parse(catalog(size)) }
        }
        assertEquals(null, KnowledgeCatalog.parse(KnowledgeCatalogRepositoryTest.catalog("legacy")).packs.single().installedBytes)
    }
    @Test fun catalogRejectsDefaultsTheTransferWouldReject() {
        val valid = KnowledgeCatalogRepositoryTest.catalog("astronomy")
        for (invalid in listOf(valid.replace(".fapack", ".fapack#fragment"),
            valid.replace("https://", "https://name:password@"),
            valid.replace("https://example.org", " https://example.org"),
            valid.replace("https://example.org", "https://example.org:65536"))) {
            assertThrows(IllegalArgumentException::class.java) { KnowledgeCatalog.parse(invalid) }
        }
    }
    @Test fun rejectsMalformedEntriesAndUnsupportedSchema() {
        val valid = KnowledgeCatalogRepositoryTest.catalog("astronomy")
        for (invalid in listOf(valid.replace("edition-a", "../unsafe"),
            valid.replace("a".repeat(64), "not-a-hash"), valid.replace("https://", "http://"),
            valid.replace("schemaVersion\":1", "schemaVersion\":2"))) {
            assertThrows(IllegalArgumentException::class.java) { KnowledgeCatalog.parse(invalid) }
        }
    }
    @Test fun rejectsEmptyOrOversizedCatalogsAndAcceptsBoundary() {
        assertThrows(IllegalArgumentException::class.java) {
            KnowledgeCatalog.parse("""{"schemaVersion":1,"packs":[]}""")
        }
        val entries = (1..500).joinToString(",") { KnowledgeCatalogRepositoryTest.entry("pack-$it") }
        assertEquals(500, KnowledgeCatalog.parse("""{"schemaVersion":1,"packs":[$entries]}""").packs.size)
        assertThrows(IllegalArgumentException::class.java) {
            KnowledgeCatalog.parse("""{"schemaVersion":1,"packs":[$entries,${KnowledgeCatalogRepositoryTest.entry("extra")}]}""")
        }
    }

    @Test fun bundledCatalogContainsVerifiedBiologyPack() {
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        val pack = catalog.packs.single { it.id == "world-knowledge-biology" }
        assertEquals("world-knowledge-biology", pack.id)
        assertEquals("2026.10.18", pack.version)
        assertEquals(1_075_685_456L, pack.bytes)
        assertEquals(2_855_220_193L, pack.installedBytes)
        assertEquals("e12287e4ea0a208876131ecec9d73fc45da1322db123c8721a5e6033478e4f66", pack.sha256)
        assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/7629d755538d1ed2296d5f90ca584fbfdd6ae908/world-knowledge-biology/2026.10.18/world-knowledge-biology-2026.10.18.fapack", pack.url)
        assertTrue(pack.recommended)
    }

    @Test fun travelDownloadMatchesPublishedArtifact() {
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        val pack = catalog.packs.single { it.id == "wikivoyage-places" }
        assertEquals("2026.09.1-leviathan", pack.version)
        assertEquals(215_077_879L, pack.bytes)
        assertEquals(650_272_768L, pack.installedBytes)
        assertEquals("c94daea43ae042048b7427fefc50abcee10a554a5a80fc359cc4fe9a273e8c63", pack.sha256)
        assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/a27528359563795169f6e0b818537642290efab5/wikivoyage-places/2026.09.1-leviathan/wikivoyage-places-2026.09.1-leviathan.fapack", pack.url)
    }

    @Test fun veganPlacesDownloadMatchesBuiltArtifact() {
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        val pack = catalog.packs.single { it.id == "osm-vegan-places" }
        assertEquals("2026.10.05-leviathan", pack.version)
        assertEquals(24_183_118L, pack.bytes)
        assertEquals(76_947_456L, pack.installedBytes)
        assertEquals("ace29e1c28492f88ed2c5f8dad58260ba3bbf6ea00fb21606ec720475c9ede7d", pack.sha256)
        assertEquals("ODbL-1.0", pack.license)
        assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/a27528359563795169f6e0b818537642290efab5/osm-vegan-places/2026.10.05-leviathan/osm-vegan-places-2026.10.05-leviathan.fapack", pack.url)
    }

    @Test fun essentialsDownloadMatchesBuiltArtifact() {
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        val pack = catalog.packs.single { it.id == "osm-essentials" }
        assertEquals("2026.10.05-leviathan", pack.version)
        assertEquals(986_143_236L, pack.bytes)
        assertEquals(3_620_782_080L, pack.installedBytes)
        assertEquals("f41811ed8fe4aa1883adb98a57cd75b60aaf30f918358eb3a5c391fc85f7e2d2", pack.sha256)
        assertEquals("ODbL-1.0", pack.license)
        assertEquals("Places", pack.category)
        assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/a27528359563795169f6e0b818537642290efab5/osm-essentials/2026.10.05-leviathan/osm-essentials-2026.10.05-leviathan.fapack", pack.url)
    }

    @Test fun hostedDownloadsArePinnedToARevision() {
        // A branch name such as "main" could later serve different bytes; the checksum would then
        // reject every download instead of the catalog keeping a working copy.
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        catalog.packs.filter { "huggingface.co" in it.url }.forEach { pack ->
            assertTrue(pack.url, Regex("/resolve/[0-9a-f]{40}/").containsMatchIn(pack.url))
        }
    }

    @Test fun theNewerCatalogKeepsEveryOlderEntryUnchanged() {
        // 1.4.7 and earlier read catalog.json; 1.4.8 reads catalog-2.json, which may only add packs older apps cannot use.
        val older = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText()).packs
        val newer = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog-2.json").readText()).packs
        assertEquals(older, newer.filter { pack -> older.any { it.id == pack.id } })
        assertTrue(newer.filterNot { pack -> older.any { it.id == pack.id } }.all { it.id.endsWith("-meaning") })
    }

    @Test fun wikimediaDownloadsMatchBuiltArtifactsAndCategories() {
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        val encyclopedia = catalog.packs.single { it.id == "wikipedia-encyclopedia" }
        assertEquals("2026.10.12-native-compressed-preview", encyclopedia.version)
        assertEquals(10_643_533_492L, encyclopedia.bytes)
        assertEquals(24_346_003_429L, encyclopedia.installedBytes)
        assertEquals("7d41d7fbe0419d703b03d3788a55109217ef57e6fac7754165cc8ccc37654d59", encyclopedia.sha256)
        assertEquals("Encyclopedia", encyclopedia.category)
        assertTrue(encyclopedia.url.startsWith("https://huggingface.co/datasets/0x94t3z/fieldatlas-encyclopedia/resolve/"))
        assertTrue(encyclopedia.url.endsWith("/encyclopedia-2026.10.12.fapack"))
        assertTrue(catalog.packs.none { it.id in setOf("simplewiki", "wikipedia-en-vital") })
        // The meaning-search companion sits with the Encyclopedia in Library, pinned to its upload.
        val meaning = catalog.packs.single { it.id == "encyclopedia-index" }
        assertEquals("Encyclopedia: search by meaning", meaning.title)
        assertEquals("Encyclopedia", meaning.category)
        assertEquals(244_396_881L, meaning.bytes)
        assertEquals(452_896_096L, meaning.installedBytes)
        assertEquals("2207866f20c6f51904ef39728ee4d52401dfa8b88ed2bcc42f84f2c8cf5f74db", meaning.sha256)
        assertTrue(meaning.url.endsWith("/encyclopedia-index/2026.11.02-leviathan/encyclopedia-index-2026.11.02-leviathan.fapack"))
        val guides = catalog.packs.single { it.id == "wikivoyage-guides" }
        assertEquals(289_828_270L, guides.bytes)
        assertEquals(660_324_352L, guides.installedBytes)
        assertEquals("e67ab97828da0d73266e462b1bff08acd61125140cf797202806cd83234805de", guides.sha256)
        assertEquals("Travel", guides.category)
        assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/a27528359563795169f6e0b818537642290efab5/wikivoyage-guides/2026.09.01-leviathan/wikivoyage-guides-2026.09.01-leviathan.fapack", guides.url)
        assertTrue(catalog.packs.all { it.category.isNotBlank() })
    }

    @Test fun cryptographyDownloadMatchesBuiltArtifact() {
        val catalog = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog.json").readText())
        val pack = catalog.packs.single { it.id == "crypto-ethereum" }
        assertEquals("2026.10.05-leviathan", pack.version)
        assertEquals(59_453_558L, pack.bytes)
        assertEquals(92_226_912L, pack.installedBytes)
        assertEquals("3457240f1c309da8dec2273d683eecf7480f3e3a638f8e6c7595a7800d1dd014", pack.sha256)
        assertEquals("Science", pack.category)
        assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/a27528359563795169f6e0b818537642290efab5/crypto-ethereum/2026.10.05-leviathan/crypto-ethereum-2026.10.05-leviathan.fapack", pack.url)
    }

    @Test fun practicalSkillsDownloadMatchesHostedArtifactInBothCatalogs() {
        for (name in listOf("catalog.json", "catalog-2.json")) {
            val pack = KnowledgeCatalog.parse(File("src/main/assets/knowledge/$name").readText()).packs.single { it.id == "practical-skills" }
            assertEquals("2026.11.14-leviathan", pack.version)
            assertEquals(760_913L, pack.bytes)
            assertEquals(2_150_360L, pack.installedBytes)
            assertEquals("19f5c8be66f4955fc99d0a70d47abe47edcb7980df3c9da83c46e679d53079f9", pack.sha256)
            assertEquals("LicenseRef-US-Government-Work", pack.license)
            assertEquals("How-to", pack.category)
            // Not marked recommended while the collection is new.
            assertFalse(pack.recommended)
            assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/c7d623e43d4c35db9036db8b21e4e47f5f70a0d3/practical-skills/2026.11.14-leviathan/practical-skills-2026.11.14-leviathan.fapack", pack.url)
        }
    }

    @Test fun prealgebraDownloadMatchesHostedArtifactInBothCatalogs() {
        for (name in listOf("catalog.json", "catalog-2.json")) {
            val pack = KnowledgeCatalog.parse(File("src/main/assets/knowledge/$name").readText()).packs.single { it.id == "openstax-maths-stats" }
            assertEquals("0.1.1-leviathan", pack.version)
            assertEquals("Mathematics: Prealgebra", pack.title)
            assertEquals(1_601_662L, pack.bytes)
            assertEquals(4_302_080L, pack.installedBytes)
            assertEquals("18b66f6bb4fe3ea02495f3cc126c3a80ff3ad8f296491899c78e07a52e5ae545", pack.sha256)
            assertEquals("CC-BY-4.0", pack.license)
            assertEquals("Science", pack.category)
            // Not marked recommended while the collection is new.
            assertFalse(pack.recommended)
            assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/b528aa8c6b759f2c97e58c61d90067241554db59/openstax-maths-stats/0.1.1-leviathan/openstax-maths-stats-0.1.1-leviathan.fapack", pack.url)
        }
    }

    @Test fun elementaryAlgebraDownloadMatchesHostedArtifactInBothCatalogs() {
        for (name in listOf("catalog.json", "catalog-2.json")) {
            val pack = KnowledgeCatalog.parse(File("src/main/assets/knowledge/$name").readText()).packs
                .single { it.id == "openstax-elementary-algebra" }
            assertEquals("0.1.0-leviathan", pack.version)
            assertEquals("Mathematics: Elementary algebra", pack.title)
            assertEquals(1_962_817L, pack.bytes)
            assertEquals(5_358_887L, pack.installedBytes)
            assertEquals("3b0273a6e86d2c8f748d7eda713d991723876a47002ae339f723197b07d8f736", pack.sha256)
            assertEquals("CC-BY-4.0", pack.license)
            assertEquals("Science", pack.category)
            // Not marked recommended while the collection is new.
            assertFalse(pack.recommended)
            assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/b78deef976e0ebc46f3904824105f19832e05259/openstax-elementary-algebra/0.1.0-leviathan/openstax-elementary-algebra-0.1.0-leviathan.fapack", pack.url)
        }
    }

    @Test fun introductoryStatisticsDownloadMatchesHostedArtifactInBothCatalogs() {
        for (name in listOf("catalog.json", "catalog-2.json")) {
            val pack = KnowledgeCatalog.parse(File("src/main/assets/knowledge/$name").readText()).packs
                .single { it.id == "openstax-introductory-statistics" }
            assertEquals("0.1.0-leviathan", pack.version)
            assertEquals("Mathematics: Introductory statistics", pack.title)
            assertEquals(1_872_927L, pack.bytes)
            assertEquals(5_056_210L, pack.installedBytes)
            assertEquals("0ff4caf21edd5ed73ee372d5f2c2f6a942f8658ee39ce83a5f51ff0ccf0e1cb8", pack.sha256)
            assertEquals("CC-BY-4.0", pack.license)
            assertEquals("Science", pack.category)
            // Not marked recommended while the collection is new.
            assertFalse(pack.recommended)
            assertEquals("https://huggingface.co/datasets/0x94t3z/fieldatlas-knowledge/resolve/45005d6173dfd07d68f9a8962462d161b8be1a18/openstax-introductory-statistics/0.1.0-leviathan/openstax-introductory-statistics-0.1.0-leviathan.fapack", pack.url)
        }
    }

    @Test fun rejectsDuplicateAndInsecureEntries() {
        val valid = """{"id":"biology","version":"1","title":"Biology","description":"Notes","license":"CC0","bytes":100,"sha256":"${"a".repeat(64)}","url":"https://example.org/biology.fapack"}"""
        assertThrows(IllegalArgumentException::class.java) {
            KnowledgeCatalog.parse("""{"schemaVersion":1,"packs":[$valid,$valid]}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            KnowledgeCatalog.parse("""{"schemaVersion":1,"packs":[${valid.replace("https://", "http://") }]}""")
        }
    }
}
