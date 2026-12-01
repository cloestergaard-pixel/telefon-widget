package dk.telefonwidget

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.text.InputType
import android.widget.*

class VoiceSettingsActivity : Activity() {
    private lateinit var root: LinearLayout
    private var pendingPhrase: ((String) -> Unit)? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(40, 80, 40, 60)
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(root) })
        build()
    }

    private fun build() {
        val p = getSharedPreferences("cfg", MODE_PRIVATE)
        root.removeAllViews()
        root.addView(Ui.title(this, "Talekommandoer"))
        root.addView(Ui.body(this,
            "Her bestemmer du selv, hvad du siger, og hvad der skal ske. De virker, når du trykker på en mikrofonknap (🎤) på din widget. " +
            "Almindelige sætninger som \"send en sms til Mette med teksten ...\" virker altid uden at blive tilføjet her."
        ).apply { setPadding(0, 30, 0, 10) })

        val add = Ui.button(this, "TILFØJ TALEKOMMANDO")
        add.setOnClickListener { Fb.tap(this); askPhrase("") }
        root.addView(add)
        val test = Ui.button(this, "🎤 TEST: SIG EN KOMMANDO", Ui.GREEN)
        test.setOnClickListener {
            Fb.tap(this)
            startActivity(Intent(this, ActionActivity::class.java).putExtra("kind", "voice"))
        }
        root.addView(test)

        val list = Voice.load(p)
        root.addView(Ui.label(this, if (list.isEmpty()) "Ingen egne talekommandoer endnu" else "Dine talekommandoer (tryk for at slette)"))
        list.forEachIndexed { i, c ->
            val btn = Ui.button(this, "\u201C${c.say}\u201D  →  ${c.label}", Ui.YELLOW, 200)
            btn.setOnClickListener {
                Fb.tap(this)
                Ui.pick(this, "Slet \u201C${c.say}\u201D?", listOf("SLET", "BEHOLD")) { w ->
                    if (w == 0) { list.removeAt(i); Voice.save(p, list); build() }
                }
            }
            root.addView(btn)
        }
        val close = Ui.button(this, "LUK", Color.WHITE)
        close.setOnClickListener { Fb.tap(this); finish() }
        root.addView(close)
    }

    private fun askPhrase(prefill: String) {
        val input = Ui.input(this, "fx: start dagen", InputType.TYPE_CLASS_TEXT)
        input.setText(prefill)
        input.setSelection(input.text.length)
        val box = LinearLayout(this).apply { setBackgroundColor(Color.BLACK); setPadding(30, 30, 30, 10); addView(input) }
        AlertDialog.Builder(this)
            .setTitle("Hvad skal du sige?")
            .setView(box)
            .setPositiveButton("NÆSTE") { _, _ ->
                val say = input.text.toString().trim()
                if (say.isNotEmpty()) chooseAction(say)
            }
            .setNeutralButton("SIG DET") { _, _ ->
                pendingPhrase = { heard -> askPhrase(heard) }
                try {
                    startActivityForResult(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "da-DK")
                            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Sig sætningen"), 2
                    )
                } catch (e: Exception) { askPhrase(prefill) }
            }
            .setNegativeButton("ANNULLER", null)
            .show()
    }

    private fun chooseAction(say: String) {
        val p = getSharedPreferences("cfg", MODE_PRIVATE)
        ActionCatalog.choose(this, false) { slot ->
            val list = Voice.load(p)
            list.add(Voice.Cmd(say, slot.label, slot.kind, slot.value))
            Voice.save(p, list)
            build()
        }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 2) {
            val cb = pendingPhrase
            pendingPhrase = null
            val heard = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (res == RESULT_OK && heard != null) cb?.invoke(heard)
        }
    }
}
