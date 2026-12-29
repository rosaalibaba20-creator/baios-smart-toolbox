package ir.baios.toolbox.search

import ir.baios.toolbox.baiospage.BaiosCategory
import ir.baios.toolbox.catalog.CatalogDescriptor
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomEntry
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.secondmemory.SecondMemoryNote

/** Sources supported by the local on-device global search screen. */
enum class SearchResultKind(val labelFa: String) {
    TOOL("ابزار"),
    BAIOS_SECTION("بخش بایوس"),
    NOTE("یادداشت"),
    REMINDER("یادآوری")
}

/** Filter chips on the global search screen. */
enum class SearchFilter(val labelFa: String, val kind: SearchResultKind? = null) {
    ALL("همه", null),
    TOOLS("ابزارها", SearchResultKind.TOOL),
    BAIOS("بایوس", SearchResultKind.BAIOS_SECTION),
    NOTES("یادداشت‌ها", SearchResultKind.NOTE),
    REMINDERS("یادآوری‌ها", SearchResultKind.REMINDER)
}

/** One local search hit. Personal and business hits never cross room boundaries. */
data class SearchResult(
    val id: String,
    val kind: SearchResultKind,
    val title: String,
    val subtitle: String,
    val room: AppRoom? = null,
    val targetId: String? = null,
    val source: String
)

data class GlobalSearchSnapshot(
    val query: String,
    val room: AppRoom,
    val allMatches: List<SearchResult>,
    val filtered: List<SearchResult>
) {
    fun countFor(filter: SearchFilter): Int =
        if (filter.kind == null) allMatches.size
        else allMatches.count { it.kind == filter.kind }
}

/**
 * Pure local global search engine.
 * - Searches toolbox tools, BAIOS page sections, on-device notes (room entries + second memory),
 *   and on-device reminders.
 * - Strictly isolates LIFE and BUSINESS room records: records from the other room are always discarded.
 * - Zero network, message, call, payment, or shop connection side effects.
 */
object GlobalSearchEngine {
    /** Keeps the business room inaccessible until activated inside the app. */
    fun resolveVisibleRoom(state: RoomState, requested: AppRoom?): AppRoom {
        if (requested == AppRoom.BUSINESS && !state.businessActivated) return AppRoom.LIFE
        if (requested != null) return requested
        return if (state.activeRoom == AppRoom.BUSINESS && !state.businessActivated) {
            AppRoom.LIFE
        } else {
            state.activeRoom
        }
    }

    /** Normalizes Persian/Arabic characters, ZWNJ, digits, and whitespace for reliable matching. */
    fun normalize(raw: String): String = raw
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200C', ' ')
        .map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }
        .joinToString("")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()

    private fun matches(needle: String, vararg fields: String): Boolean {
        if (needle.isEmpty()) return true
        return fields.any { normalize(it).contains(needle) }
    }

    fun search(
        query: String,
        room: AppRoom,
        filter: SearchFilter = SearchFilter.ALL,
        tools: List<CatalogDescriptor>,
        baiosCategories: List<BaiosCategory>,
        roomEntries: List<RoomEntry>,
        secondMemoryNotes: List<SecondMemoryNote>,
        reminders: List<RoomReminder>
    ): GlobalSearchSnapshot {
        val needle = normalize(query)
        val hits = ArrayList<SearchResult>()

        // 1. Toolbox tools (shared local catalog)
        tools.forEach { tool ->
            val keywordsText = tool.keywords.joinToString(" ")
            if (matches(needle, tool.title, tool.description, tool.id, keywordsText)) {
                hits += SearchResult(
                    id = "tool:${tool.id}",
                    kind = SearchResultKind.TOOL,
                    title = tool.title,
                    subtitle = tool.description.ifBlank { "ابزار محلی جعبه‌ابزار" },
                    room = null,
                    targetId = tool.id,
                    source = "tool"
                )
            }
        }

        // 2. BAIOS page sections (shared local catalog)
        baiosCategories.forEach { category ->
            category.items.forEach { item ->
                if (matches(needle, item.title, item.routeFa, category.title, item.status.titleFa)) {
                    hits += SearchResult(
                        id = "baios:${item.id}",
                        kind = SearchResultKind.BAIOS_SECTION,
                        title = item.title,
                        subtitle = "${category.title} • ${item.status.titleFa}",
                        room = null,
                        targetId = item.action,
                        source = "baios"
                    )
                }
            }
        }

        // 3. Room notes (STRICTLY isolated to [room])
        roomEntries.filter { it.room == room }.forEach { entry ->
            if (matches(needle, entry.text)) {
                hits += SearchResult(
                    id = "room-note:${entry.id}",
                    kind = SearchResultKind.NOTE,
                    title = entry.text,
                    subtitle = "یادداشت اتاق «${room.titleFa}»",
                    room = room,
                    targetId = entry.id,
                    source = "room_note"
                )
            }
        }

        // 4. Second memory notes (STRICTLY isolated to [room])
        secondMemoryNotes.filter { it.room == room }.forEach { note ->
            val tagsText = note.tags.joinToString("، ")
            if (matches(needle, note.text, tagsText, note.dateNumericFa, note.dateLongFa)) {
                val meta = buildList {
                    add("حافظه دوم • ${room.titleFa}")
                    add(note.dateNumericFa)
                    if (tagsText.isNotBlank()) add(tagsText)
                }.joinToString(" • ")
                hits += SearchResult(
                    id = "memory:${note.id}",
                    kind = SearchResultKind.NOTE,
                    title = note.text,
                    subtitle = meta,
                    room = room,
                    targetId = note.id,
                    source = "second_memory"
                )
            }
        }

        // 5. Reminders (STRICTLY isolated to [room])
        reminders.filter { it.room == room }.forEach { reminder ->
            if (matches(needle, reminder.title, reminder.dateNumericFa, reminder.dateLongFa, reminder.timeLabel, reminder.repeatLabelFa)) {
                val statusLabel = if (reminder.isDone) "انجام‌شده" else "فعال"
                hits += SearchResult(
                    id = "reminder:${reminder.id}",
                    kind = SearchResultKind.REMINDER,
                    title = reminder.title,
                    subtitle = "یادآوری ${room.titleFa} • ${reminder.dateNumericFa} ساعت ${reminder.timeLabel} • $statusLabel",
                    room = room,
                    targetId = reminder.id,
                    source = "reminder"
                )
            }
        }

        val filtered = if (filter.kind == null) hits else hits.filter { it.kind == filter.kind }
        return GlobalSearchSnapshot(
            query = query,
            room = room,
            allMatches = hits,
            filtered = filtered
        )
    }
}
