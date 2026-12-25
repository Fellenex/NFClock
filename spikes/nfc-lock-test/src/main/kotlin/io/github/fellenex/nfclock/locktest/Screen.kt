package io.github.fellenex.nfclock.locktest

import android.app.Activity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** A scrolling column of text and buttons, which is all this test app needs. */
fun Activity.screen(content: Column.() -> Unit): View {
    val padding = (20 * resources.displayMetrics.density).toInt()
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(padding, padding, padding, padding)
    }
    Column(this, layout).content()
    return ScrollView(this).apply {
        fitsSystemWindows = true
        addView(layout)
    }
}

class Column(private val activity: Activity, private val container: LinearLayout) {
    fun text(value: String, size: Float, selectable: Boolean = false): TextView = TextView(activity).apply {
        text = value
        textSize = size
        setTextIsSelectable(selectable)
        setPadding(0, 0, 0, container.paddingTop)
        container.addView(this)
    }

    fun button(label: String, onClick: () -> Unit): Button = Button(activity).apply {
        text = label
        setOnClickListener { onClick() }
        container.addView(this)
    }
}
