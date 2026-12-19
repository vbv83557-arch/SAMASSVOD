package com.samavod.vod

import android.app.Activity
import android.content.Context
import android.app.Dialog
import androidx.core.graphics.drawable.toDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.inputmethod.EditorInfo

/**
 * A searchable Help Center index with separate topic pages and an in-dialog
 * navigation stack. The host Activity only needs to show this dialog.
 */
internal class HelpCenterDialog(
    private val activity: Activity
) {
    private lateinit var viewContext: Context
    private val navigation = HelpCenterNavigation(HelpCenterCatalog.guides.map { it.id }.toSet())
    private var query = ""
    private lateinit var dialog: Dialog
    private lateinit var headerTitle: TextView
    private lateinit var headerBack: TextView
    private lateinit var search: EditText
    private lateinit var scrollView: ScrollView
    private lateinit var content: LinearLayout
    private var directionLayoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null

    fun show(): Dialog {
        val arabic = LanguageManager.rtl(activity)
        // Build the custom hierarchy with the selected locale configuration.
        // The host Activity may be a plain Activity in tests or retain an older
        // configuration after an in-app language change.
        viewContext = LanguageManager.localized(activity)
        // Resolve the hierarchy from the saved language preference explicitly. A
        // locale-derived direction can resolve to LTR in a Dialog window whose
        // decor was created from the host Activity's older configuration.
        val desiredLayoutDirection = if (arabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val root = DirectionLockedLinearLayout(viewContext, desiredLayoutDirection).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }

        val header = LinearLayout(viewContext).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = desiredLayoutDirection
            gravity = Gravity.CENTER_VERTICAL
        }
        headerBack = UiKit.button(viewContext, if (arabic) "×" else "×") {
            if (navigation.back()) render() else dialog.dismiss()
        }.apply {
            minWidth = dp(44)
            contentDescription = if (arabic) "رجوع أو إغلاق" else "Back or close"
        }
        headerTitle = UiKit.text(
            viewContext,
            if (arabic) "مركز التعليمات" else "Help Center",
            19f,
            Ds.ink(),
            true
        )
        header.addView(headerBack, LinearLayout.LayoutParams(dp(48), dp(48)))
        header.addView(headerTitle, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header)

        search = EditText(viewContext).apply {
            hint = if (arabic) "ابحث في التعليمات" else "Search help topics"
            contentDescription = hint
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { view, _, _ -> view.clearFocus(); true }
            setSingleLine()
            UiKit.styleInput(this)
            // Apply explicit directions after shared styling so the widget cannot
            // retain the host Activity's default LTR direction.
            // EditText may retain an inherited LTR layoutDirection under
            // Robolectric/AlertDialog even when its text direction is RTL.
            // Set the input alignment explicitly so Arabic text and the cursor
            // start at the right edge independently of parent direction resolution.
            gravity = (if (arabic) Gravity.RIGHT else Gravity.LEFT) or Gravity.CENTER_VERTICAL
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    if (!navigation.isShowingTopic) renderIndex()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        })
        // Capture the exact parent that owns the EditText. This is also the
        // container located by the RTL test's parent traversal.
        val searchContainer = search.parent as LinearLayout

        val scroll = ScrollView(viewContext).apply {
            scrollView = this
            layoutDirection = desiredLayoutDirection
            isFillViewport = true
            clipToPadding = false
        }
        content = LinearLayout(viewContext).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = desiredLayoutDirection
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // AlertDialog may attach its custom view under a decor that has a
        // different locale direction. Keep the intended direction explicit
        // both during the show callback and immediately after show() returns.
        val applyDirections = {
            // AlertDialog's decor is a separate parent in the view hierarchy.
            // Set its direction as well as every custom-content container so a
            // later parent layout pass cannot resolve the content back to LTR.
            dialog.window?.decorView?.layoutDirection = desiredLayoutDirection
            root.layoutDirection = desiredLayoutDirection
            searchContainer.layoutDirection = desiredLayoutDirection
            header.layoutDirection = desiredLayoutDirection
            headerBack.layoutDirection = desiredLayoutDirection
            headerTitle.layoutDirection = desiredLayoutDirection
            search.layoutDirection = desiredLayoutDirection
            search.textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            scroll.layoutDirection = desiredLayoutDirection
            content.layoutDirection = desiredLayoutDirection
        }

        // AlertDialog's decor may resolve its child direction again after the
        // custom view's first layout. Re-apply after every parent/content layout;
        // setters are idempotent when the requested direction is already active.
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            applyDirections()
        }

        // Use a plain Dialog and attach the localized root directly to its content
        // frame. AlertDialog.Builder inserts extra alert-panel containers whose
        // inherited layout direction can override the custom hierarchy in Robolectric
        // and on devices after attachment.
        // Resolve the dialog theme from the localized base context. Passing the Activity's
        // already-instantiated Theme here can retain its pre-switch Resources configuration
        // and make the Window decor resolve to LTR even though the dialog content is Arabic.
        dialog = Dialog(viewContext, DialogThemes.themeResId()).apply {
            setContentView(root)
        }
        dialog.setCanceledOnTouchOutside(true)
        dialog.setOnDismissListener {
            directionLayoutListener?.let { listener ->
                dialog.window?.decorView?.viewTreeObserver?.takeIf { it.isAlive }
                    ?.removeOnGlobalLayoutListener(listener)
            }
            directionLayoutListener = null
        }
        dialog.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK &&
                event.action == KeyEvent.ACTION_UP &&
                navigation.back()
            ) {
                render()
                true
            } else {
                false
            }
        }
        dialog.setOnShowListener {
            // Re-apply direction to the dialog decor and custom content after
            // attachment, then once more after the decor's pending layout.
            val decor = dialog.window?.decorView
            decor?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                applyDirections()
            }
            // AlertDialog/its parent can resolve child direction during a later
            // traversal. Re-apply after the complete view tree has been laid out,
            // not only from individual view layout callbacks.
            directionLayoutListener = ViewTreeObserver.OnGlobalLayoutListener {
                applyDirections()
            }
            directionLayoutListener?.let { listener ->
                decor?.viewTreeObserver?.addOnGlobalLayoutListener(listener)
            }
            applyDirections()
            decor?.post { applyDirections() }
            root.post { applyDirections() }
            val metrics = activity.resources.displayMetrics
            val bounds = HelpCenterDialogLayout.bounds(
                metrics.widthPixels,
                metrics.heightPixels,
                metrics.density
            )
            dialog.window?.setLayout(bounds.widthPx, bounds.heightPx)
            dialog.window?.setBackgroundDrawable(Ds.card().toDrawable())
        }
        render()
        dialog.show()
        // Keep Robolectric and framework variants that dispatch OnShow at
        // different points consistent with the explicit language direction.
        applyDirections()
        root.post { applyDirections() }
        return dialog
    }

    private fun render() {
        val arabic = LanguageManager.rtl(activity)
        val guide = navigation.currentTopicId?.let { id ->
            HelpCenterCatalog.guides.firstOrNull { it.id == id }
        }
        if (navigation.isShowingTopic && guide == null) navigation.reset()

        headerBack.text = when {
            navigation.isShowingTopic -> if (arabic) "→" else "←"
            else -> "×"
        }
        headerBack.contentDescription = when {
            navigation.isShowingTopic -> if (arabic) "رجوع إلى الموضوع السابق" else "Back to previous topic"
            else -> if (arabic) "إغلاق مركز التعليمات" else "Close Help Center"
        }
        headerTitle.text = guide?.let { HelpCenterCatalog.title(it, arabic) }
            ?: if (arabic) "مركز التعليمات" else "Help Center"
        search.visibility = if (guide == null) View.VISIBLE else View.GONE
        content.removeAllViews()
        if (guide == null) renderIndex() else renderTopic(guide)
        // A topic opened from the bottom of the index (or the index reached
        // by going back) must start at its top, not at the old scroll offset.
        scrollView.scrollTo(0, 0)
        scrollView.post { scrollView.scrollTo(0, 0) }
    }

    private fun renderIndex() {
        content.removeAllViews()
        val arabic = LanguageManager.rtl(activity)
        content.addView(UiKit.text(
            viewContext,
            if (arabic) "إرشادات SAMAVOD • تحديث ${HelpCenterCatalog.VERSION}"
            else "SAMAVOD guides • Updated ${HelpCenterCatalog.VERSION}",
            12f,
            Ds.muted()
        ))
        val guides = HelpCenterCatalog.search(query)
        guides.forEach { guide ->
            val card = UiKit.card(viewContext).apply {
                setOnClickListener {
                    navigation.open(guide.id)
                    render()
                }
                isClickable = true
                isFocusable = true
                // Decorative emoji: announce the topic title only.
                contentDescription = HelpCenterCatalog.title(guide, arabic)
            }
            card.addView(UiKit.text(
                viewContext,
                "${HelpCenterCatalog.icon(guide)}  ${HelpCenterCatalog.title(guide, arabic)}",
                17f,
                Ds.ink(),
                true
            ))
            card.addView(UiKit.text(viewContext, HelpCenterCatalog.purpose(guide, arabic), 13f, Ds.muted()))
            card.addView(UiKit.button(
                viewContext,
                if (arabic) "فتح الموضوع" else "Open topic",
                primary = true
            ) {
                navigation.open(guide.id)
                render()
            })
            content.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            })
        }
        if (guides.isEmpty()) {
            content.addView(UiKit.text(
                viewContext,
                if (arabic) "لا توجد تعليمات مطابقة. جرّب كلمة أقصر أو امسح البحث لعرض كل المواضيع."
                else "No matching help topics. Try a shorter word or clear the search to see every topic.",
                14f,
                Ds.muted()
            ).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            })
        }
    }

    private fun renderTopic(guide: HelpGuide) {
        content.removeAllViews()
        val arabic = LanguageManager.rtl(activity)
        val intro = UiKit.card(viewContext)
        intro.addView(UiKit.text(
            viewContext,
            "${HelpCenterCatalog.icon(guide)}  ${HelpCenterCatalog.title(guide, arabic)}",
            20f,
            Ds.ink(),
            true
        ).apply { contentDescription = HelpCenterCatalog.title(guide, arabic) })
        intro.addView(UiKit.text(viewContext, HelpCenterCatalog.purpose(guide, arabic), 14f, Ds.ink()))
        content.addView(intro, cardLayout())

        addSection(
            if (arabic) "متى تستخدم هذه التعليمات؟" else "When to use this guide",
            HelpCenterCatalog.whenToUse(guide, arabic)
        )

        val steps = HelpCenterCatalog.steps(guide, arabic)
            .mapIndexed { index, step -> "${index + 1}. $step" }
            .joinToString("\n")
        addSection(if (arabic) "الخطوات" else "Steps", steps)
        addSection(if (arabic) "مثال" else "Example", HelpCenterCatalog.example(guide, arabic))

        HelpCenterCatalog.warning(guide, arabic).takeIf { it.isNotBlank() }?.let {
            addSection(if (arabic) "تنبيه" else "Warning", it)
        }

        val related = HelpCenterCatalog.related(guide)
        if (related.isNotEmpty()) {
            val card = UiKit.card(viewContext)
            card.addView(UiKit.text(
                viewContext,
                if (arabic) "موضوعات ذات صلة" else "Related topics",
                16f,
                Ds.ink(),
                true
            ))
            related.forEach { relatedGuide ->
                card.addView(UiKit.button(
                    viewContext,
                    "${HelpCenterCatalog.icon(relatedGuide)}  ${HelpCenterCatalog.title(relatedGuide, arabic)}"
                ) {
                    navigation.open(relatedGuide.id)
                    render()
                }.apply {
                    contentDescription = HelpCenterCatalog.title(relatedGuide, arabic)
                }, LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(6)
                })
            }
            content.addView(card, cardLayout())
        }
    }

    private fun addSection(title: String, body: String) {
        val card = UiKit.card(viewContext)
        card.addView(UiKit.text(viewContext, title, 15f, Ds.ink(), true))
        card.addView(UiKit.text(viewContext, body, 14f, Ds.ink()))
        content.addView(card, cardLayout())
    }

    private fun cardLayout() = LinearLayout.LayoutParams(-1, -2).apply {
        bottomMargin = dp(10)
    }

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt().coerceAtLeast(1)

}

/**
 * The dialog decor can dispatch a late RTL-property resolution while attaching
 * content. Keep the top-level content container pinned to the language selected
 * for this dialog even if a parent reports a conflicting resolved direction.
 */
private class DirectionLockedLinearLayout(
    context: Context,
    private val requiredDirection: Int
) : LinearLayout(context) {
    init {
        layoutDirection = requiredDirection
    }

    override fun onRtlPropertiesChanged(layoutDirection: Int) {
        super.onRtlPropertiesChanged(layoutDirection)
        // Re-check the View's resolved value itself. The callback argument may
        // describe a parent/configuration resolution that does not match the
        // explicit direction currently required by the selected app language.
        if (this.layoutDirection != requiredDirection) {
            setLayoutDirection(requiredDirection)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (layoutDirection != requiredDirection) {
            layoutDirection = requiredDirection
        }
    }
}
