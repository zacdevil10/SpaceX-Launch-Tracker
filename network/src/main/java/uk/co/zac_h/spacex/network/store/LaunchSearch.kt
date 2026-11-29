package uk.co.zac_h.spacex.network.store

import uk.co.zac_h.spacex.network.launchlibrary.model.LaunchDetailedDto
import java.util.Locale

/**
 * Search over the launches stored on the device. It never calls Launch Library: a query is matched
 * against [searchText], a lower case column written when a launch is stored.
 */
internal object LaunchSearch {

    /** The most words of a query matched separately. Any further words stay joined to the last. */
    const val MAX_TERMS = 4

    /**
     * The words to look for, lower case, at most [MAX_TERMS]. Every one has to appear somewhere in
     * a launch's search text, in any order, so "starlink 10-12" finds "Starlink Group 10-12".
     * Empty when the query is blank.
     */
    fun terms(query: String): List<String> =
        query.lowercase(Locale.ROOT)
            .trim()
            .split(WHITESPACE, limit = MAX_TERMS)
            .filter { it.isNotEmpty() }

    /**
     * [terms] as the four arguments of the search query: each escaped for LIKE, and "" for a term
     * the query doesn't have, which matches every launch.
     */
    fun likeArguments(query: String): List<String> {
        val terms = terms(query).map(::escapeLike)
        return List(MAX_TERMS) { terms.getOrElse(it) { "" } }
    }

    /** Escapes LIKE's wildcards with a backslash, so "100%" is looked for as written. */
    private fun escapeLike(term: String): String =
        term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    private val WHITESPACE = Regex("\\s+")
}

/**
 * What a launch can be found by: its name and mission name, rocket, pad, launch site and mission
 * type, lower case and separated by line breaks so a match can't run from one into the next.
 */
internal fun LaunchDetailedDto.searchText(): String {
    val fields = listOfNotNull(
        name,
        mission?.name,
        rocket?.configuration?.name,
        rocket?.configuration?.fullName,
        pad?.name,
        pad?.location?.name,
        mission?.type,
        mission?.orbit?.name
    )
    return fields.map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString("\n")
}
