package eu.kanade.tachiyomi.extension.ja.rawkuma

import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
class PaginationDto(
    val totalPages: Int,
)

@Serializable
class SeriesListDto(
    private val data: List<SeriesDto>,
    private val pagination: PaginationDto,
) {
    fun toMangasPage(page: Int) = MangasPage(data.map { it.toSManga() }, page < pagination.totalPages)
}

@Serializable
class SeriesDto(
    private val slug: String,
    private val title: String,
    private val coverUrl: String? = null,
) {
    fun toSManga() = SManga.create().apply {
        url = slug
        this.title = this@SeriesDto.title
        thumbnailUrl = coverUrl
    }
}

@Serializable
class SeriesDetailsDto(
    private val slug: String,
    private val title: String,
    private val altTitles: List<String> = emptyList(),
    private val synopsis: String? = null,
    private val status: String? = null,
    private val rating: String? = null,
    private val views: Long? = null,
    private val coverUrl: String? = null,
    private val authors: List<CreditDto> = emptyList(),
    private val artists: List<CreditDto> = emptyList(),
    private val genres: List<GenreDto> = emptyList(),
) {
    fun toSManga() = SManga.create().apply {
        url = slug
        title = this@SeriesDetailsDto.title
        thumbnailUrl = coverUrl
        author = authors.takeIf { it.isNotEmpty() }?.joinToString { it.name }
        artist = artists.takeIf { it.isNotEmpty() }?.joinToString { it.name }
        description = synopsis
        altTitles = this@SeriesDetailsDto.altTitles
        genres = this@SeriesDetailsDto.genres.map { it.name }
        status = when (this@SeriesDetailsDto.status) {
            "ongoing" -> SManga.Status.ONGOING
            "completed" -> SManga.Status.COMPLETED
            "hiatus" -> SManga.Status.ON_HIATUS
            else -> SManga.Status.UNKNOWN
        }
        this.rating = this@SeriesDetailsDto.rating?.toDoubleOrNull()?.let { SManga.Rating.of(it, 10) }
        stats = SManga.Stats(views = views)
    }
}

@Serializable
class CreditDto(
    val name: String,
)

@Serializable
class GenreDto(
    val name: String,
    val slug: String,
)

@Serializable
class ChapterListDto(
    private val data: List<ChapterDto>,
) {
    fun toSChapterList(slug: String) = data
        .sortedByDescending { it.number }
        .map { it.toSChapter(slug) }
}

@Serializable
class ChapterDto(
    private val number: Double,
    private val title: String? = null,
    private val publishedAt: String? = null,
) {
    fun toSChapter(slug: String) = SChapter.create().apply {
        url = "series/$slug/chapter/${number.toString().removeSuffix(".0")}"
        name = buildString {
            append("Chapter ", number.toString().removeSuffix(".0"))
            title?.let { append(": ", it) }
        }
        chapterNumber = number.toFloat()
        dateUpload = Instant.tryParse(publishedAt)
    }
}

@Serializable
class ChapterDetailsDto(
    private val images: List<ImageDto>,
) {
    fun toPageList() = images
        .sortedBy { it.imageIndex }
        .mapIndexed { index, image -> Page(index, imageUrl = image.url) }
}

@Serializable
class ImageDto(
    val imageIndex: Int,
    val url: String,
)

@Serializable
class LegacyUrlDto(
    val slug: String,
)
