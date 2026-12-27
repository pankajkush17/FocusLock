package com.focuslock

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged

/** The cover shown over a blocked app or site. Plain views, because it lives outside any activity. */
@SuppressLint("ViewConstructor")
class BlockScreen(
    context: Context,
    private val label: String,
    leaveText: Int,
    private val onLeave: () -> Unit,
    private val onWantsKeyboard: () -> Unit,
    private val onUnlock: (reason: String) -> Unit,
) : ScrollView(context) {
    private val timeLeft = text(18f, MIST)
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(28), dp(72), dp(28), dp(28))
    }

    init {
        setBackgroundColor(SPRUCE)
        isFillViewport = true
        addView(content)
        content.addView(text(34f, WHITE, bold = true).apply { text = context.getString(R.string.blocked_title, label) })
        content.addView(timeLeft, spaced(8))
        val leave = button(leaveText, MARIGOLD, INK) { onLeave() }
        val open = button(R.string.need_to_open, PINE, WHITE) {}
        open.setOnClickListener {
            content.removeView(open)
            content.removeView(leave)
            showReasonForm(leave)
        }
        content.addView(leave, spaced(40))
        content.addView(open, spaced(12))
    }

    /** [minutes] is null for a site, because site blocking has no end time. */
    fun setMinutesLeft(minutes: Int?) {
        timeLeft.visibility = if (minutes == null) View.GONE else View.VISIBLE
        minutes?.let { timeLeft.text = context.getString(R.string.time_left, Durations.format(it)) }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) onLeave()
        return true
    }

    private fun showReasonForm(leave: Button) {
        val count = text(16f, MIST)
        val input = EditText(context)
        val unlock = button(R.string.open_for_five, MARIGOLD, INK) {
            if (ReasonRules.isEnough(input.text.toString())) onUnlock(input.text.toString().trim())
        }
        fun refresh() {
            val words = ReasonRules.wordCount(input.text.toString())
            count.text = context.getString(R.string.word_count, words, ReasonRules.MIN_WORDS)
            unlock.isEnabled = words >= ReasonRules.MIN_WORDS
            unlock.alpha = if (unlock.isEnabled) 1f else 0.45f
        }
        input.apply {
            hint = context.getString(R.string.reason_hint)
            contentDescription = context.getString(R.string.why_open, label)
            textSize = 18f
            setTextColor(INK)
            setHintTextColor(HINT)
            background = rounded(WHITE)
            gravity = Gravity.TOP
            minLines = 3
            setPadding(dp(16), dp(14), dp(16), dp(14))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            filters = arrayOf(InputFilter { source, start, end, dest, from, to ->
                val before = dest.toString()
                val after = before.replaceRange(from, to, source.subSequence(start, end))
                if (ReasonRules.looksPasted(before, after)) dest.subSequence(from, to) else null
            })
            doAfterTextChanged { refresh() }
        }
        content.addView(text(20f, WHITE).apply { text = context.getString(R.string.why_open, label) }, spaced(28))
        content.addView(input, spaced(12))
        content.addView(count, spaced(8))
        content.addView(unlock, spaced(20))
        leave.backgroundTintList = ColorStateList.valueOf(PINE)
        leave.setTextColor(WHITE)
        content.addView(leave, spaced(12))
        refresh()
        onWantsKeyboard()
        input.requestFocus()
        input.postDelayed({
            context.getSystemService(InputMethodManager::class.java).showSoftInput(input, 0)
        }, KEYBOARD_DELAY_MS)
    }

    private fun text(size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun button(label: Int, fill: Int, ink: Int, onClick: () -> Unit) = Button(context).apply {
        setText(label)
        textSize = 17f
        isAllCaps = false
        setTextColor(ink)
        background = rounded(WHITE)
        backgroundTintList = ColorStateList.valueOf(fill)
        stateListAnimator = null
        minHeight = dp(56)
        setOnClickListener { onClick() }
    }

    private fun rounded(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(14).toFloat()
    }

    private fun spaced(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = dp(top) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val KEYBOARD_DELAY_MS = 200L
        const val SPRUCE = 0xFF1E5147.toInt()
        const val PINE = 0xFF2F6A5E.toInt()
        const val MARIGOLD = 0xFFF0AE2E.toInt()
        const val INK = 0xFF14302B.toInt()
        const val MIST = 0xFFD3E0DC.toInt()
        const val HINT = 0xFF5B716C.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
