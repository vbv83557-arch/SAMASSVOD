package com.samavod.vod

internal enum class FileManagerUiStatus {
    LOADING, EMPTY, CONTENT, OFFLINE_CACHED, ERROR, UNAUTHORIZED, REFRESHING, PARTIAL
}

internal enum class FileManagerSort(val key: String) {
    NAME("name"), DATE("date"), SIZE("size"), TYPE("type");

    companion object {
        /** Maps the persisted sort setting; unknown values fall back to name. */
        fun fromStored(value: String?): FileManagerSort =
            values().firstOrNull { it.key == SettingsPolicy.sortOrder(value) } ?: NAME
    }
}

internal enum class FileManagerAction {
    OPEN_FOLDER, COPY, CUT, PASTE, MOVE_TO_ACCOUNT, DOWNLOAD, PLAY_OR_OPEN,
    COPY_PATH, ADD_FAVORITE, DETAILS, SHARE_LINK, RENAME, EXPORT, DELETE,
    SELECT_ALL, CLEAR_SELECTION, REFRESH, LOAD_MORE
}

/**
 * UI-only fixture. Entries are the existing domain type; supportedActions must come from a
 * verified host capability mapping. No action is assumed to be supported by this renderer.
 */
internal data class FileManagerUiFixture(
    val status: FileManagerUiStatus,
    val entries: List<RemoteEntry> = emptyList(),
    val totalCount: Int? = null,
    val writable: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val clipboardCount: Int = 0,
    val hasMore: Boolean = false,
    val searchQuery: String = "",
    val sort: FileManagerSort = FileManagerSort.NAME,
    val descending: Boolean = false,
    /** Prompt 16 setting; host passes SettingsRepository.foldersFirst(). */
    val foldersFirst: Boolean = true,
    val gridView: Boolean = false,
    val supportedActions: Set<FileManagerAction> = emptySet(),
    val message: String? = null
)

internal data class FileManagerUiModel(
    val title: String,
    val searchHint: String,
    val searchQuery: String,
    val sort: FileManagerSort,
    val descending: Boolean,
    val foldersFirst: Boolean,
    val sortLabel: String,
    val directionLabel: String,
    val summaryLabel: String,
    val stateMessage: String?,
    val showProgress: Boolean,
    val showEntries: Boolean,
    val entries: List<RemoteEntry>,
    val layout: FileManagerLayout,
    val layoutColumns: Int,
    val entryRows: List<List<RemoteEntry>>,
    val layoutToggleLabel: String,
    val selectedPaths: Set<String>,
    val selectionActions: List<FileManagerAction>,
    val refreshEnabled: Boolean,
    val itemActions: Map<String, List<FileManagerAction>>,
    val hasMore: Boolean
)

internal object FileManagerUiPresentation {
    private val itemActionOrder = listOf(
        FileManagerAction.OPEN_FOLDER,
        FileManagerAction.COPY,
        FileManagerAction.CUT,
        FileManagerAction.PASTE,
        FileManagerAction.MOVE_TO_ACCOUNT,
        FileManagerAction.DOWNLOAD,
        FileManagerAction.PLAY_OR_OPEN,
        FileManagerAction.COPY_PATH,
        FileManagerAction.ADD_FAVORITE,
        FileManagerAction.DETAILS,
        FileManagerAction.SHARE_LINK
    )

    private val selectionActionOrder = listOf(
        FileManagerAction.SELECT_ALL,
        FileManagerAction.COPY,
        FileManagerAction.CUT,
        FileManagerAction.PASTE,
        FileManagerAction.MOVE_TO_ACCOUNT,
        FileManagerAction.RENAME,
        FileManagerAction.DETAILS,
        FileManagerAction.EXPORT,
        FileManagerAction.DELETE,
        FileManagerAction.CLEAR_SELECTION
    )

    fun present(input: FileManagerUiFixture, arabic: Boolean): FileManagerUiModel {
        val entries = RemoteEntrySorter.sort(input.entries, input.sort.key, input.descending, input.foldersFirst)
        // Hidden-entry statuses (EMPTY/ERROR/UNAUTHORIZED/LOADING) must not
        // count the supplied entries anywhere: not in the summary, not as
        // a selection, and not through selection actions.
        val entriesVisible = input.status in setOf(
            FileManagerUiStatus.CONTENT,
            FileManagerUiStatus.OFFLINE_CACHED,
            FileManagerUiStatus.REFRESHING,
            FileManagerUiStatus.PARTIAL
        )
        val visibleEntries = if (entriesVisible) entries else emptyList()
        val selectedPaths = selectedKeys(input, visibleEntries)
        val stateMessage = input.message?.takeIf { it.isNotBlank() }
            ?: if (input.status == FileManagerUiStatus.CONTENT && entries.isEmpty()) {
                if (arabic) "لم يتم تحميل عناصر." else "No entries loaded."
            } else defaultStateMessage(input.status, arabic)
        val showEntries = entriesVisible && entries.isNotEmpty()

        return FileManagerUiModel(
            title = if (arabic) "مدير الملفات" else "File manager",
            searchHint = if (arabic) "ابحث في الملفات والمجلدات" else "Search files and folders",
            searchQuery = input.searchQuery,
            sort = input.sort,
            descending = input.descending,
            foldersFirst = input.foldersFirst,
            sortLabel = sortLabel(input.sort, arabic),
            directionLabel = if (input.descending) {
                if (arabic) "تنازلي" else "Descending"
            } else {
                if (arabic) "تصاعدي" else "Ascending"
            },
            summaryLabel = summaryLabel(
                visibleEntries.size,
                // An EMPTY folder has a known zero total whatever stale
                // total the host passed beside it.
                if (input.status == FileManagerUiStatus.EMPTY) 0 else input.totalCount,
                arabic
            ),
            stateMessage = stateMessage,
            showProgress = input.status == FileManagerUiStatus.LOADING ||
                input.status == FileManagerUiStatus.REFRESHING,
            showEntries = showEntries,
            entries = if (showEntries) entries else emptyList(),
            layout = FileManagerLayoutPolicy.layout(input.gridView),
            layoutColumns = FileManagerLayoutPolicy.columns(input.gridView),
            entryRows = if (showEntries) FileManagerLayoutPolicy.rows(entries, input.gridView) else emptyList(),
            layoutToggleLabel = FileManagerLayoutPolicy.toggleLabel(input.gridView),
            selectedPaths = selectedPaths,
            selectionActions = if (entriesVisible) availableSelectionActions(input, visibleEntries, selectedPaths) else emptyList(),
            refreshEnabled = FileManagerAction.REFRESH in input.supportedActions,
            itemActions = if (showEntries) itemActions(entries, input) else emptyMap(),
            hasMore = input.hasMore && FileManagerAction.LOAD_MORE in input.supportedActions
        )
    }

    /**
     * Item actions depend only on whether the entry is a directory (plus the
     * fixture-wide clipboard/writable/supported inputs), so a large listing
     * has at most two distinct action lists. Compute each once and share the
     * instance instead of filtering the action order again for every entry;
     * the map is presized for the listing. Duplicate paths keep the last
     * entry's actions, exactly as associate{} did.
     */
    private fun itemActions(
        entries: List<RemoteEntry>,
        input: FileManagerUiFixture
    ): Map<String, List<FileManagerAction>> {
        var directoryActions: List<FileManagerAction>? = null
        var fileActions: List<FileManagerAction>? = null
        val result = LinkedHashMap<String, List<FileManagerAction>>(entries.size)
        for (entry in entries) {
            result[entry.path] = if (entry.isDir) {
                directoryActions ?: availableItemActions(isDir = true, input)
                    .also { directoryActions = it }
            } else {
                fileActions ?: availableItemActions(isDir = false, input)
                    .also { fileActions = it }
            }
        }
        return result
    }

    private fun availableItemActions(
        isDir: Boolean,
        input: FileManagerUiFixture
    ): List<FileManagerAction> = itemActionOrder.filter { action ->
        action in input.supportedActions && when (action) {
            FileManagerAction.OPEN_FOLDER -> isDir
            FileManagerAction.DOWNLOAD,
            FileManagerAction.PLAY_OR_OPEN,
            FileManagerAction.SHARE_LINK -> !isDir
            FileManagerAction.PASTE -> isDir && input.clipboardCount > 0 && input.writable
            FileManagerAction.CUT,
            FileManagerAction.MOVE_TO_ACCOUNT -> input.writable
            else -> true
        }
    }

    /**
     * Selection identity is the canonical path, shared by the model, the
     * action count and the select-all check: twin spellings of one entry
     * ("//Movies//movie.mp4/" beside "/Movies/movie.mp4", e.g. a restored
     * selection beside a fresh listing) counted as two selections, which
     * disabled single-selection DETAILS and kept SELECT_ALL offered after
     * everything was already selected. Blank and root paths select nothing
     * actionable, so they never enable copy/cut/delete on their own.
     */
    private fun selectedKeys(
        input: FileManagerUiFixture,
        entries: List<RemoteEntry>
    ): Set<String> {
        // A selected path that is not among the visible entries selects
        // nothing: DETAILS/COPY/DELETE must not light up for a ghost.
        val entryKeys = entries.mapTo(linkedSetOf()) { resolveDotDot(it.path) }
        return input.selectedPaths
            .map { resolveDotDot(it) }
            .filterTo(linkedSetOf()) { it.isNotBlank() && it != "/" && it in entryKeys }
    }

    /**
     * Selection identity resolves ".." segments (clamped at the root) on
     * top of the canonical path, so "/Movies/../secret.mp4" selects the
     * same entry as "/secret.mp4" instead of a phantom twin. This is
     * presentation-local: RemoteInventoryPolicy.canonicalPath keeps ".."
     * as written for stored inventory rows.
     */
    private fun resolveDotDot(path: String): String {
        val segments = mutableListOf<String>()
        for (segment in RemoteInventoryPolicy.canonicalPath(path).split('/')) {
            when {
                segment.isEmpty() || segment == "." -> Unit
                segment == ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments += segment
            }
        }
        return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
    }

    private fun availableSelectionActions(
        input: FileManagerUiFixture,
        entries: List<RemoteEntry>,
        selected: Set<String>
    ): List<FileManagerAction> {
        val count = selected.size
        return selectionActionOrder.filter { action ->
            action in input.supportedActions && when (action) {
                FileManagerAction.SELECT_ALL -> entries.isNotEmpty() &&
                    !entries.all { resolveDotDot(it.path) in selected }
                FileManagerAction.CLEAR_SELECTION -> count > 0
                FileManagerAction.COPY,
                FileManagerAction.EXPORT -> count > 0
                FileManagerAction.CUT,
                FileManagerAction.MOVE_TO_ACCOUNT,
                FileManagerAction.RENAME,
                FileManagerAction.DELETE -> count > 0 && input.writable
                FileManagerAction.DETAILS -> count == 1
                FileManagerAction.PASTE -> input.clipboardCount > 0 && input.writable
                                else -> true
            }
        }
    }

    private fun summaryLabel(loaded: Int, total: Int?, arabic: Boolean): String {
        // The loaded entries are ground truth: a total smaller than the
        // loaded count (or negative) is reconciled up to it instead of
        // being silently dropped for the unknown-total wording.
        val safeTotal = total?.let { maxOf(it, loaded) }
        return when {
            safeTotal == null -> if (arabic) "العناصر المحمّلة: $loaded" else "Loaded items: $loaded"
            safeTotal == loaded -> if (arabic) "عدد العناصر: $loaded" else "Items: $loaded"
            arabic -> "تم تحميل $loaded من $safeTotal عنصرًا"
            else -> "Loaded $loaded of $safeTotal ${EnglishPlural.items(safeTotal)}"
        }
    }

    private fun sortLabel(sort: FileManagerSort, arabic: Boolean): String = when (sort) {
        FileManagerSort.NAME -> if (arabic) "الاسم" else "Name"
        FileManagerSort.DATE -> if (arabic) "التاريخ" else "Date"
        FileManagerSort.SIZE -> if (arabic) "الحجم" else "Size"
        FileManagerSort.TYPE -> if (arabic) "النوع" else "Type"
    }

    private fun defaultStateMessage(status: FileManagerUiStatus, arabic: Boolean): String? = when (status) {
        FileManagerUiStatus.LOADING -> if (arabic) "جارٍ تحميل الملفات…" else "Loading files…"
        FileManagerUiStatus.EMPTY -> if (arabic) "هذا المجلد فارغ. ارجع لمجلد آخر أو حدّث القائمة." else "This folder is empty. Go back to another folder or refresh the listing."
        FileManagerUiStatus.CONTENT -> null
        FileManagerUiStatus.OFFLINE_CACHED ->
            if (arabic) "غير متصل؛ تُعرض قائمة محفوظة وقد لا تعكس أحدث تغييرات الخادم." else
                "Offline; showing a saved listing that may not reflect the latest server changes."
        FileManagerUiStatus.ERROR ->
            if (arabic) "تعذر تحميل محتويات المجلد. تحقق من الاتصال ثم أعد المحاولة." else "Could not load this folder. Check the connection and try again."
        FileManagerUiStatus.UNAUTHORIZED ->
            if (arabic) "انتهت الجلسة أو لا تملك صلاحية الوصول. أعد تسجيل الدخول أو تحقق من الصلاحيات." else "The session expired or access is not permitted. Sign in again or check your permissions."
        FileManagerUiStatus.REFRESHING ->
            if (arabic) "جارٍ تحديث القائمة…" else "Refreshing listing…"
        FileManagerUiStatus.PARTIAL ->
            if (arabic) "نتائج جزئية؛ قد لا تظهر كل العناصر." else "Partial results; some items may be missing."
    }
}
