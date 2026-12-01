package dk.telefonwidget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.widget.*

class WidgetConfigActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var p: SharedPreferences
    private var count = 4
    private var slots: MutableList<Cfg.Slot> = Cfg.defaults().toMutableList()
    private lateinit var root: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        p = getSharedPreferences("cfg", MODE_PRIVATE)
        val old = Cfg.load(p, widgetId)
        if (old != null) {
            count = old.size.coerceIn(1, 10)
            val l = Cfg.defaults().toMutableList()
            old.forEachIndexed { i, s -> if (i < 10) l[i] = s }
            slots = l
        }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(40, 80, 40, 40)
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(root) })
        build()
    }

    private fun choice(t: String, bg: Int = Ui.YELLOW, onClick: () -> Unit) = Ui.button(this, t, bg, 180).apply {
        setOnClickListener { Fb.tap(this@WidgetConfigActivity); onClick() }
    }

    private fun build() {
        root.removeAllViews()
        root.addView(Ui.title(this, "Indstil widget"))
        root.addView(Ui.label(this, "Antal knapper"))
        root.addView(choice("$count") {
            Ui.pick(this, "Antal knapper", (1..10).map { it.toString() }) { i -> count = i + 1; build() }
        })
        for (i in 0 until count) {
            root.addView(Ui.label(this, "Knap ${i + 1}"))
            root.addView(choice(slots[i].label) {
                ActionCatalog.choose(this, true) { picked ->
                    slots[i] = Cfg.Slot(picked.label, picked.kind, picked.value, slots[i].color)
                    build()
                }
            })
            root.addView(choice("Tekst: " + slots[i].label, Color.WHITE) { editLabel(i) })
            root.addView(choice("Farve: " + Cfg.COLOR_NAMES[slots[i].color]) {
                Ui.pick(this, "Farve til knap ${i + 1}", Cfg.COLOR_NAMES, Cfg.COLOR_VALUES) { c ->
                    slots[i] = Cfg.Slot(slots[i].label, slots[i].kind, slots[i].value, c)
                    build()
                }
            }.apply { setBackgroundColor(Cfg.COLOR_VALUES[slots[i].color]) })
        }
        root.addView(choice("GEM", Ui.GREEN) { save() }.apply {
            (layoutParams as LinearLayout.LayoutParams).topMargin = 60
        })
    }

    private fun editLabel(i: Int) {
        val input = Ui.input(this, "Tekst på knappen", InputType.TYPE_CLASS_TEXT)
        input.setText(slots[i].label)
        input.setSelection(input.text.length)
        val box = LinearLayout(this).apply { setBackgroundColor(Color.BLACK); setPadding(30, 30, 30, 10); addView(input) }
        AlertDialog.Builder(this)
            .setTitle("Tekst på knap ${i + 1}")
            .setView(box)
            .setPositiveButton("GEM") { _, _ ->
                val t = input.text.toString().trim()
                if (t.isNotEmpty()) {
                    slots[i] = Cfg.Slot(t, slots[i].kind, slots[i].value, slots[i].color)
                    build()
                }
            }
            .setNegativeButton("ANNULLER", null)
            .show()
    }

    private fun save() {
        Cfg.save(p, widgetId, slots.take(count))
        TelefonWidget.refresh(this, AppWidgetManager.getInstance(this), widgetId)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }
}
