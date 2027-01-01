package ir.baios.toolbox.catalog

enum class CatalogPage { ALL, FAVORITES, RECENT }

data class CatalogDescriptor(
    val id: String,
    val title: String,
    val description: String,
    val keywords: List<String> = emptyList()
)

fun normalizeSearch(text: String): String = text
    .replace('ي', 'ی')
    .replace('ك', 'ک')
    .replace("\u200C", "")
    .trim()
    .lowercase()

fun findTools(
    tools: List<CatalogDescriptor>,
    page: CatalogPage,
    query: String,
    favorites: Set<String>,
    recent: List<String>
): List<CatalogDescriptor> {
    val candidates = when (page) {
        CatalogPage.ALL -> tools
        CatalogPage.FAVORITES -> tools.filter { it.id in favorites }
        CatalogPage.RECENT -> recent.distinct().mapNotNull { id -> tools.firstOrNull { it.id == id } }
    }
    val needle = normalizeSearch(query)
    return candidates.filter { tool ->
        needle.isEmpty() || listOf(tool.title, tool.description, tool.id)
            .plus(tool.keywords).any { normalizeSearch(it).contains(needle) }
    }
}
