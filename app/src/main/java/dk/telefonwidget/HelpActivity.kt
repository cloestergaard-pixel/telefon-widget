package dk.telefonwidget

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.*

class HelpActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(40, 80, 40, 60)
        }
        root.addView(Ui.title(this, "Vejledning"))
        for ((t, body) in Help.sections) {
            root.addView(TextView(this).apply {
                text = t; textSize = 28f; setTextColor(Ui.YELLOW); setPadding(0, 50, 0, 10)
            })
            root.addView(TextView(this).apply {
                text = body; textSize = 22f; setTextColor(Color.WHITE); setLineSpacing(8f, 1f)
            })
        }
        root.addView(Ui.button(this, "LUK").apply {
            setOnClickListener { Fb.tap(this@HelpActivity); finish() }
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(root) })
    }
}
