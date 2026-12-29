package eu.kanade.tachiyomi.extension.ja.rawkuma

import eu.kanade.tachiyomi.source.model.Filter

class SortFilter :
    Filter.Sort(
        "Sort",
        sortValues.map { it.first }.toTypedArray(),
        Selection(0, false),
    ) {
    val value get() = sortValues[state?.index ?: 0].second
    val isAscending get() = state?.ascending == true

    companion object {
        private val sortValues = listOf(
            "Popularity" to "views",
            "Rating" to "rating",
            "Updated" to "updated",
            "Newest" to "created",
            "Title" to "title",
        )
    }
}

class GenreFilter(genres: List<GenreDto>) :
    SelectFilter(
        "Genre",
        listOf("Any" to "") + genres.map { it.name to it.slug },
    )

class StatusFilter :
    SelectFilter(
        "Status",
        listOf(
            "Any" to "",
            "Ongoing" to "ongoing",
            "Completed" to "completed",
            "On hiatus" to "hiatus",
        ),
    )

class TypeFilter :
    SelectFilter(
        "Type",
        listOf(
            "Any" to "",
            "Manga" to "manga",
            "Manhwa" to "manhwa",
            "Manhua" to "manhua",
        ),
    )

open class SelectFilter(displayName: String, private val options: List<Pair<String, String>>) : Filter.Select<String>(displayName, options.map { it.first }.toTypedArray()) {
    val selected get() = options[state].second.takeIf { it.isNotEmpty() }
}
