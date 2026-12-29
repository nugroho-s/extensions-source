package eu.kanade.tachiyomi.extension.ja.rawkuma

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import keiyoushi.annotation.Source
import keiyoushi.network.Fetch
import keiyoushi.network.get
import keiyoushi.source.KeiSource
import keiyoushi.source.model.SMangaUpdate
import keiyoushi.utils.firstInstance
import keiyoushi.utils.firstInstanceOrNull
import keiyoushi.utils.parseAs
import keiyoushi.utils.toJsonElement
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

@Source
abstract class Rawkuma : KeiSource() {
    override val supportsFilterFetching = true

    // Popular + Latest
    override suspend fun getPopularMangaList(page: Int) =
        getSeriesList(page, seriesListUrl(page) { addQueryParameter("sort", "views") })

    override suspend fun getLatestMangaList(page: Int) =
        getSeriesList(page, seriesListUrl(page) { addQueryParameter("sort", "updated") })

    private suspend fun getSeriesList(page: Int, url: HttpUrl): MangasPage =
        client.get(url, Fetch.XHR).parseAs<SeriesListDto>().toMangasPage(page)

    private fun seriesListUrl(page: Int, block: HttpUrl.Builder.() -> Unit): HttpUrl =
        "$baseUrl$API_URL/series".toHttpUrl().newBuilder()
            .addQueryParameter("page", page.toString())
            .addQueryParameter("limit", PAGE_SIZE.toString())
            .apply(block)
            .build()

    // Search
    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host) return null
        if (url.pathSegments.getOrNull(0) != "series") return null
        val slug = url.pathSegments.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null

        return getMangaDetails(slug)
    }

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val sort = filters.firstInstance<SortFilter>()

        val url = seriesListUrl(page) {
            addQueryParameter("q", query.trim())
            addQueryParameter("sort", sort.value)
            addQueryParameter("order", if (sort.isAscending) "asc" else "desc")
            filters.firstInstanceOrNull<GenreFilter>()?.selected?.let { addQueryParameter("genre", it) }
            filters.firstInstanceOrNull<StatusFilter>()?.selected?.let { addQueryParameter("status", it) }
            filters.firstInstanceOrNull<TypeFilter>()?.selected?.let { addQueryParameter("type", it) }
        }

        return getSeriesList(page, url)
    }

    // Details + Chapters
    override fun getMangaUrl(manga: SManga) = "$baseUrl/series/${manga.slug()}"

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val slug = manga.slug()

        return SMangaUpdate(
            manga = { if (fetchDetails) getMangaDetails(slug) else manga },
            chapters = { if (fetchChapters) getChapterList(slug) else chapters },
        )
    }

    private suspend fun getMangaDetails(slug: String): SManga =
        client.get("$baseUrl$API_URL/series/$slug", Fetch.XHR).parseAs<SeriesDetailsDto>().toSManga()

    private suspend fun getChapterList(slug: String): List<SChapter> =
        client.get("$baseUrl$API_URL/series/$slug/chapters", Fetch.XHR).parseAs<ChapterListDto>().toSChapterList(slug)

    // Pages
    override suspend fun getPageList(chapter: SChapter): List<Page> =
        client.get("$baseUrl$API_URL/${chapter.url}", Fetch.XHR).parseAs<ChapterDetailsDto>().toPageList()

    // Filters
    override suspend fun fetchFilterData(): JsonElement =
        client.get("$baseUrl$API_URL/genres", Fetch.XHR).parseAs<List<GenreDto>>().toJsonElement()

    override fun getFilterList(data: JsonElement?): FilterList {
        val filters = mutableListOf(SortFilter(), StatusFilter(), TypeFilter())

        data?.let { filters.add(GenreFilter(it.parseAs<List<GenreDto>>())) }

        return FilterList(filters)
    }

    // URL forms stored by the WordPress-based versions of this extension
    private fun SManga.slug() = if (url.startsWith("{")) {
        url.parseAs<LegacyUrlDto>().slug
    } else {
        url.trim('/').substringAfterLast('/')
    }

    companion object {
        private const val API_URL = "/api/v1"
        private const val PAGE_SIZE = 24
    }
}
