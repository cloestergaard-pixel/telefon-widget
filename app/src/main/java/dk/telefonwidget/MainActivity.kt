package dk.telefonwidget

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val perms = arrayOf(
        Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
        Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE
    )

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = getSharedPreferences("cfg", MODE_PRIVATE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(40, 80, 40, 40)
        }
        status = Ui.body(this, permText()).apply { textSize = 24f }

        val help = Ui.button(this, "VEJLEDNING")
        help.setOnClickListener { Fb.tap(this); startActivity(Intent(this, HelpActivity::class.java)) }
        val grant = Ui.button(this, "GIV TILLADELSER")
        grant.setOnClickListener { Fb.tap(this); requestPermissions(perms, 1) }
        val mic = Ui.button(this, "🎤 TEST: SIG EN KOMMANDO", Ui.GREEN)
        mic.setOnClickListener { Fb.tap(this); startActivity(Intent(this, ActionActivity::class.java).putExtra("kind", "voice")) }
        val voice = Ui.button(this, "TALEKOMMANDOER")
        voice.setOnClickListener { Fb.tap(this); startActivity(Intent(this, VoiceSettingsActivity::class.java)) }
        val test = Ui.button(this, "TEST VIBRATION")
        test.setOnClickListener { status.text = Fb.test(this) }
        val fb = Ui.button(this, "")
        fun fbUpdate() {
            val on = p.getBoolean("fb", true)
            fb.text = if (on) "LYD OG VIBRATION: TIL" else "LYD OG VIBRATION: FRA"
            fb.setBackgroundColor(if (on) Ui.GREEN else Ui.RED)
        }
        fbUpdate()
        fb.setOnClickListener {
            p.edit().putBoolean("fb", !p.getBoolean("fb", true)).apply()
            fbUpdate()
            Fb.tap(this)
        }

        root.addView(Ui.title(this, "Telefonstyring"))
        root.addView(help)
        root.addView(grant)
        root.addView(mic)
        root.addView(voice)
        root.addView(test)
        root.addView(fb)
        root.addView(status)
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(root) })
    }

    private fun permText(): String {
        fun ok(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
        return "Tilladelser:\n" +
            (if (ok(perms[0])) "✔" else "✖") + " Mikrofon (lydbesked)\n" +
            (if (ok(perms[1])) "✔" else "✖") + " Kontakter\n" +
            (if (ok(perms[2])) "✔" else "✖") + " SMS\n" +
            (if (ok(perms[3])) "✔" else "✖") + " Opkald\n\n" +
            "Tilføj widget: hold fingeren på hjemmeskærmen, vælg Widgets og derefter Telefonstyring."
    }

    override fun onRequestPermissionsResult(req: Int, p: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, p, res)
        status.text = permText()
    }

    override fun onResume() { super.onResume(); if (::status.isInitialized) status.text = permText() }
}
