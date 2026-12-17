package com.samavod.vod

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar

/** Isolated renderer. All navigation and mutations are delegated to the supplied callbacks. */
internal object FileManagerUiRenderer {
    fun render(
        context: Context,
        model: FileManagerUiModel,
        rtl: Boolean,
        onSearchChanged: (String) -> Unit,
        onSortChanged: (FileManagerSort, Boolean) -> Unit,
        onToggleSelection: (String, Boolean) -> Unit,
        onSelectionAction: (FileManagerAction) -> Unit,
        onItemAction: (RemoteEntry, FileManagerAction) -> Unit,
        onEntryClick: (RemoteEntry) -> Unit
    ): LinearLayout {
        val direction = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = direction
            setPadding(
                UiKit.dp(context, 16),
                UiKit.dp(context, 12),
                UiKit.dp(context, 16),
                UiKit.dp(context, 20)
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = direction
        }
        header.addView(UiKit.text(context, model.title, 22f, Ds.ink(), true), LinearLayout.LayoutParams(0, -2, 1f))
        if (model.refreshEnabled) {
            header.addView(UiKit.button(context, if (rtl) "تحديث" else "Refresh") {
                onSelectionAction(FileManagerAction.REFRESH)
            }.apply { tag = REFRESH_TAG })
        }
        root.addView(header)

        val search = EditText(context).apply {
            tag = SEARCH_TAG
            hint = model.searchHint
            setSingleLine(true)
            layoutDirection = direction
            textDirection = if (rtl) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
            UiKit.styleInput(this)
            setText(model.searchQuery)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    onSearchChanged(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, UiKit.dp(context, 50)).apply {
            topMargin = UiKit.dp(context, 10)
        })

        val sortRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = direction
        }
        FileManagerSort.values().forEach { sort ->
            sortRow.addView(
                UiKit.button(context, sortLabel(sort, rtl), sort == model.sort) {
                    onSortChanged(sort, model.descending)
                }.apply { tag = sortTag(sort); textSize = 12f * UiKit.textScale },
                LinearLayout.LayoutParams(0, UiKit.dp(context, 44), 1f).apply {
                    marginEnd = UiKit.dp(context, 4)
                    marginStart = UiKit.dp(context, 4)
                }
            )
        }
        sortRow.addView(
            UiKit.button(context, if (rtl) "↕" else "↕", false) {
                onSortChanged(model.sort, !model.descending)
            }.apply { tag = SORT_DIRECTION_TAG; contentDescription = model.directionLabel },
            LinearLayout.LayoutParams(UiKit.dp(context, 46), UiKit.dp(context, 44))
        )
        root.addView(sortRow, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = UiKit.dp(context, 8)
        })

        root.addView(UiKit.text(context, model.summaryLabel, 12f, Ds.muted()).apply {
            tag = SUMMARY_TAG
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = UiKit.dp(context, 8)
        })

        if (model.showProgress) {
            root.addView(ProgressBar(context).apply { tag = PROGRESS_TAG }, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = UiKit.dp(context, 8)
            })
        }
        model.stateMessage?.let { message ->
            root.addView(UiKit.card(context).apply {
                tag = STATUS_TAG
                addView(UiKit.text(context, message, 13f, Ds.muted(), true))
            }, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = UiKit.dp(context, 8)
            })
        }

        if (model.selectionActions.isNotEmpty()) {
            val selectionBar = LinearLayout(context).apply {
                tag = SELECTION_BAR_TAG
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = direction
            }
            model.selectionActions.forEach { action ->
                selectionBar.addView(
                    UiKit.button(context, actionLabel(action, rtl)) {
                        onSelectionAction(action)
                    }.apply {
                        tag = selectionActionTag(action)
                        textSize = 11f * UiKit.textScale
                        minWidth = UiKit.dp(context, 42)
                    },
                    LinearLayout.LayoutParams(0, UiKit.dp(context, 46), 1f).apply {
                        marginEnd = UiKit.dp(context, 3)
                        marginStart = UiKit.dp(context, 3)
                    }
                )
            }
            root.addView(selectionBar, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = UiKit.dp(context, 8)
            })
        }

        if (model.showEntries) {
            model.entries.forEach { entry ->
                val card = UiKit.card(context).apply {
                    tag = itemTag(entry.path)
                    isClickable = true
                    isFocusable = true
                    layoutDirection = direction
                    setOnClickListener { onEntryClick(entry) }
                    setOnLongClickListener {
                        onToggleSelection(entry.path, true)
                        true
                    }
                }
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = direction
                }
                val selected = entry.path in model.selectedPaths
                if (model.selectedPaths.isNotEmpty() || selected) {
                    row.addView(CheckBox(context).apply {
                        tag = selectionTag(entry.path)
                        isChecked = selected
                        setOnCheckedChangeListener { _, checked ->
                            onToggleSelection(entry.path, checked)
                        }
                    })
                }
                val details = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutDirection = direction
                }
                details.addView(UiKit.text(context, entry.name, 14f, Ds.ink(), true).apply {
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                })
                val metadata = metadataLabel(entry, rtl)
                if (metadata.isNotBlank()) {
                    details.addView(UiKit.text(context, metadata, 11f, Ds.muted()).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    })
                }
                row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
                card.addView(row)

                val actions = model.itemActions[entry.path].orEmpty()
                if (actions.isNotEmpty()) {
                    val actionRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutDirection = direction
                    }
                    actions.forEach { action ->
                        actionRow.addView(
                            UiKit.button(context, actionLabel(action, rtl)) {
                                onItemAction(entry, action)
                            }.apply {
                                tag = itemActionTag(entry.path, action)
                                textSize = 11f * UiKit.textScale
                            },
                            LinearLayout.LayoutParams(0, UiKit.dp(context, 42), 1f).apply {
                                marginEnd = UiKit.dp(context, 3)
                                marginStart = UiKit.dp(context, 3)
                            }
                        )
                    }
                    card.addView(actionRow)
                }
                root.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = UiKit.dp(context, 8)
                })
            }
        }

        if (model.hasMore) {
            root.addView(
                UiKit.button(context, if (rtl) "تحميل المزيد" else "Load more") {
                    onSelectionAction(FileManagerAction.LOAD_MORE)
                }.apply { tag = LOAD_MORE_TAG },
                LinearLayout.LayoutParams(-1, UiKit.dp(context, 46)).apply {
                    topMargin = UiKit.dp(context, 8)
                }
            )
        }
        return root
    }

    internal fun metadataLabel(entry: RemoteEntry, rtl: Boolean): String {
        if (entry.isDir) return if (rtl) "مجلد" else "Folder"
        val hasSize = entry.size >= 0L
        val hasModified = entry.modified.isNotBlank()
        return when {
            hasSize && hasModified -> "${entry.size} B • ${entry.modified}"
            hasSize -> "${entry.size} B"
            hasModified -> entry.modified
            else -> ""
        }
    }

    private fun sortLabel(sort: FileManagerSort, rtl: Boolean): String = when (sort) {
        FileManagerSort.NAME -> if (rtl) "الاسم" else "Name"
        FileManagerSort.DATE -> if (rtl) "التاريخ" else "Date"
        FileManagerSort.SIZE -> if (rtl) "الحجم" else "Size"
        FileManagerSort.TYPE -> if (rtl) "النوع" else "Type"
    }

    private fun actionLabel(action: FileManagerAction, rtl: Boolean): String = when (action) {
        FileManagerAction.OPEN_FOLDER -> if (rtl) "فتح" else "Open"
        FileManagerAction.COPY -> if (rtl) "نسخ" else "Copy"
        FileManagerAction.CUT -> if (rtl) "قص" else "Cut"
        FileManagerAction.PASTE -> if (rtl) "لصق" else "Paste"
        FileManagerAction.MOVE_TO_ACCOUNT -> if (rtl) "نقل" else "Move"
        FileManagerAction.DOWNLOAD -> if (rtl) "تنزيل" else "Download"
        FileManagerAction.PLAY_OR_OPEN -> if (rtl) "فتح الملف" else "Play / Open"
        FileManagerAction.COPY_PATH -> if (rtl) "نسخ المسار" else "Copy path"
        FileManagerAction.ADD_FAVORITE -> if (rtl) "مفضلة" else "Favorite"
        FileManagerAction.DETAILS -> if (rtl) "التفاصيل" else "Details"
        FileManagerAction.SHARE_LINK -> if (rtl) "مشاركة" else "Share"
        FileManagerAction.RENAME -> if (rtl) "إعادة تسمية" else "Rename"
        FileManagerAction.EXPORT -> if (rtl) "تصدير" else "Export"
        FileManagerAction.DELETE -> if (rtl) "حذف" else "Delete"
        FileManagerAction.SELECT_ALL -> if (rtl) "تحديد الكل" else "Select all"
        FileManagerAction.CLEAR_SELECTION -> if (rtl) "إلغاء التحديد" else "Clear"
        FileManagerAction.REFRESH -> if (rtl) "تحديث" else "Refresh"
        FileManagerAction.LOAD_MORE -> if (rtl) "المزيد" else "More"
    }

    fun itemTag(path: String) = "file-manager-item:$path"
    fun selectionTag(path: String) = "file-manager-select:$path"
    fun itemActionTag(path: String, action: FileManagerAction) = "file-manager-item-action:$path:$action"
    fun selectionActionTag(action: FileManagerAction) = "file-manager-selection-action:$action"
    fun sortTag(sort: FileManagerSort) = "file-manager-sort:$sort"

    const val REFRESH_TAG = "file-manager-refresh"
    const val SEARCH_TAG = "file-manager-search"
    const val STATUS_TAG = "file-manager-status"
    const val SUMMARY_TAG = "file-manager-summary"
    const val PROGRESS_TAG = "file-manager-progress"
    const val SELECTION_BAR_TAG = "file-manager-selection-bar"
    const val SORT_DIRECTION_TAG = "file-manager-sort-direction"
    const val LOAD_MORE_TAG = "file-manager-load-more"
}
