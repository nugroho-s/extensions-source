package eu.kanade.tachiyomi.extension.ja.rawkuma

import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.utils.tryParse
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
class Response<T>(
    val data: T,
)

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
    private val coverUrl: String?,
) {
    fun toSManga() = SManga(
        url = slug,
        title = title,
        thumbnailUrl = coverUrl,
    )
}

@Serializable
class SeriesDetailsDto(
    private val slug: String,
    private val title: String,
    private val altTitles: List<String> = emptyList(),
    private val synopsis: String?,
    private val status: String?,
    private val rating: String?,
    private val views: Long?,
    private val coverUrl: String?,
    private val authors: List<CreditDto> = emptyList(),
    private val artists: List<CreditDto> = emptyList(),
    private val genres: List<GenreDto> = emptyList(),
) {
    fun toSManga() = SManga(
        url = slug,
        title = title,
        thumbnailUrl = coverUrl,
        author = authors.takeIf { it.isNotEmpty() }?.joinToString { it.name },
        artist = artists.takeIf { it.isNotEmpty() }?.joinToString { it.name },
        description = synopsis,
        altTitles = altTitles,
        genres = genres.map { it.name },
        status = when (status) {
            "ongoing" -> SManga.Status.ONGOING
            "completed" -> SManga.Status.COMPLETED
            "hiatus" -> SManga.Status.ON_HIATUS
            else -> SManga.Status.UNKNOWN
        },
        rating = rating?.toDoubleOrNull()?.let { SManga.Rating.of(it, 10) },
        stats = SManga.Stats(views = views),
    )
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
    val number: Double,
    private val title: String?,
    private val publishedAt: String?,
) {
    fun toSChapter(slug: String): SChapter {
        val number = this.number.toString().removeSuffix(".0")

        return SChapter(
            url = "series/$slug/chapter/$number",
            name = buildString {
                append("Chapter ", number)
                title?.let { append(": ", it) }
            },
            number = this.number,
            dateUpload = Instant.tryParse(publishedAt),
        )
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
