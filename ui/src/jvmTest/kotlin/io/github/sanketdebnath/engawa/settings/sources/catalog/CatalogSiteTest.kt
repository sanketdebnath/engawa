package io.github.sanketdebnath.engawa.settings.sources.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CatalogSiteTest {

	@Test
	fun `language versions of one site are grouped`() {
		val mangaFire = SiteId("MANGAFIRE", "MangaFire")
		assertEquals(mangaFire, siteOf("MANGAFIRE_EN", "MangaFire (English)", "en"))
		assertEquals(mangaFire, siteOf("MANGAFIRE_PTBR", "MangaFire Portuguese (Brazil)", "pt"))
		assertEquals(mangaFire, siteOf("MANGAFIRE_ESLA", "MangaFire Spanish (Latin)", "es"))
		val webtoons = SiteId("WEBTOONS", "Webtoons")
		assertEquals(webtoons, siteOf("WEBTOONS_EN", "Webtoons English", "en"))
		assertEquals(webtoons, siteOf("WEBTOONS_ID", "Webtoons Indonesia", "id"))
		assertEquals(SiteId("WEEBDEX", "WeebDex"), siteOf("WEEBDEX_JA", "WeebDex (日本語)", "ja"))
	}

	@Test
	fun `a version for all languages joins its site`() {
		val site = siteOf("XCOMIC", "XComic", "")
		assertEquals(site, siteOf("XCOMIC_ES_419", "XComic (Spanish, Latin America)", "es"))
		assertEquals(site, siteOf("XCOMIC_ZH_HK", "XComic (Chinese, Hong Kong)", "zh"))
	}

	@Test
	fun `different sites stay apart`() {
		assertNotEquals(siteOf("ZINMANGA_CC", "ZinManga.cc", "en"), siteOf("ZINMANGA_MS", "ZinManga.ms", "en"))
		assertNotEquals(siteOf("NHENTAI_TO", "NHentai.to", ""), siteOf("NHENTAI_XXX", "NHentai.xxx", ""))
		assertNotEquals(siteOf("MANHWA_ES", "Manhwa-Es", "es"), siteOf("MANHWAS_ES", "Manhwas.es", "es"))
		assertNotEquals(
			siteOf("WEBTOONS_EN", "Webtoons English", "en"),
			siteOf("LINEWEBTOONS_EN", "LineWebtoons English", "en"),
		)
	}

	@Test
	fun `a title without its language is left alone`() {
		assertEquals(
			SiteId("REAPERSCANS_FR", "ReaperScans.fr"),
			siteOf("REAPERSCANS_FR", "ReaperScans.fr", "fr"),
		)
		assertEquals(
			SiteId("YURIGARDEN_R18", "Yuri Garden (18+)"),
			siteOf("YURIGARDEN_R18", "Yuri Garden (18+)", "vi"),
		)
	}
}
