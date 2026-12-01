package dk.telefonwidget

import android.Manifest
import android.app.Activity
import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.telephony.SmsManager
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import android.widget.*
import java.util.Locale

/** Kører en handling fra en knap eller en talekommando og viser forløbet i et stort felt. */
class ActionActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var closer: Runnable? = null
    private lateinit var p: SharedPreferences
    private lateinit var panel: LinearLayout
    private lateinit var title: TextView
    private lateinit var msg: TextView
    private lateinit var buttons: LinearLayout
    private lateinit var frame: GradientDrawable
    private var speech: ((List<String>) -> Unit)? = null
    private var permCb: ((Boolean) -> Unit)? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsPending: String? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = getSharedPreferences("cfg", MODE_PRIVATE)
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.attributes = window.attributes.apply { dimAmount = 0.6f }
        title = TextView(this).apply {
            textSize = 30f; setTextColor(Ui.YELLOW); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }
        msg = TextView(this).apply {
            textSize = 34f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(0, 30, 0, 10)
        }
        buttons = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        frame = GradientDrawable().apply { setColor(Color.BLACK); setStroke(10, Ui.YELLOW); cornerRadius = 36f }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = frame
            setPadding(50, 60, 50, 50)
            addView(title); addView(msg); addView(buttons)
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(50, 40, 50, 40)
            addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            setOnClickListener { if (buttons.childCount == 0) finish() }
        }
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(inner) })
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        closer?.let { handler.removeCallbacks(it) }
        tts?.shutdown()
    }

    // ---------- visning ----------
    private fun speak(text: String) {
        try {
            val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
            if (am.isTouchExplorationEnabled) return
            if (!p.getBoolean("fb", true)) return
            if (tts == null) {
                ttsPending = text
                tts = TextToSpeech(this) { st ->
                    if (st == TextToSpeech.SUCCESS) {
                        tts?.language = Locale("da", "DK")
                        ttsReady = true
                        ttsPending?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "a") }
                    }
                }
            } else if (ttsReady) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "a")
            }
        } catch (_: Exception) {}
    }

    private fun show(t: String, m: String, color: Int = Ui.YELLOW) {
        closer?.let { handler.removeCallbacks(it) }
        title.text = t
        msg.text = m
        frame.setStroke(10, color)
        buttons.removeAllViews()
        panel.announceForAccessibility("$t. $m")
        speak("$t. $m")
    }

    private fun addButton(text: String, color: Int, onClick: () -> Unit) {
        buttons.addView(Ui.button(this, text, color, 170).apply {
            setOnClickListener { Fb.tap(this@ActionActivity); onClick() }
        })
    }

    private fun done(t: String, m: String, ok: Boolean) {
        show(t, m, if (ok) Ui.GREEN else Ui.RED)
        val r = Runnable { finish() }
        closer = r
        handler.postDelayed(r, if (ok) 6000 else 9000)
    }

    // ---------- tilladelser og tale ----------
    private fun ensurePerm(perm: String, cb: (Boolean) -> Unit) {
        if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) { cb(true); return }
        permCb = cb
        requestPermissions(arrayOf(perm), 55)
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 55) {
            val cb = permCb
            permCb = null
            cb?.invoke(res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED)
        }
    }

    private fun listen(prompt: String, cb: (List<String>) -> Unit) {
        speech = cb
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "da-DK")
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "da-DK")
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        try {
            startActivityForResult(i, 77)
        } catch (e: Exception) {
            done("Talegenkendelse mangler", "Installér eller opdatér Google-appen.", false)
        }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 77) {
            val cb = speech
            speech = null
            val list = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (res == RESULT_OK && !list.isNullOrEmpty()) cb?.invoke(list)
            else if (res == RESULT_OK) done("Talestyring", "Jeg hørte ikke noget.", false)
            else finish()
        }
    }

    // ---------- start ----------
    private fun handle(intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: run { finish(); return }
        val value = intent.getStringExtra("value") ?: ""
        Fb.tap(this, 300, true)
        dispatch(kind, value)
    }

    private fun dispatch(kind: String, value: String) {
        when (kind) {
            "voice" -> listen("Sig din kommando") { heard ->
                val cmd = Voice.find(p, heard)
                if (cmd != null) dispatch(cmd.kind, cmd.value)
                else {
                    val a = heard.firstNotNullOfOrNull { Parser.parse(it) }
                    if (a != null) dispatch(a.kind, a.value)
                    else done("Forstod ikke", "Jeg hørte: " + heard[0], false)
                }
            }
            "sms_ask" -> listen("Hvem skal have beskeden?") { r ->
                withContact(r[0]) { c ->
                    listen("Hvad skal der stå?") { t -> confirmSms(c, cap(t[0])) }
                }
            }
            "sms_text" -> withContact(value) { c ->
                listen("Hvad skal der stå?") { t -> confirmSms(c, cap(t[0])) }
            }
            "sms" -> {
                val name = value.substringBefore('|')
                val text = value.substringAfter('|', "")
                withContact(name) { c -> confirmSms(c, text) }
            }
            "audio" -> {
                startActivity(Intent(this, RecorderActivity::class.java).putExtra("to", value))
                finish()
            }
            "call_ask" -> listen("Hvem vil du ringe til?") { r -> withContact(r[0]) { c -> confirmCall(c) } }
            "call" -> withContact(value) { c -> confirmCall(c) }
            "gemini" -> openGemini()
            "gemini_assist" -> geminiAssist()
            "gemini_ask" -> listen("Hvad vil du spørge Gemini om?") { r -> geminiText(r[0]) }
            "gemini_text" -> geminiText(value)
            "app_ask" -> listen("Hvilken app vil du åbne?") { r -> openAppByName(r[0]) }
            "app_name" -> openAppByName(value)
            "app" -> launch(value)
            "torch" -> torch(value)
            "timer" -> timer(value.toIntOrNull() ?: 60)
            "navigate_ask" -> listen("Hvortil vil du navigere?") { r -> navigate(r[0]) }
            "navigate" -> navigate(value)
            "search_ask" -> listen("Hvad vil du søge efter?") { r -> search(r[0]) }
            "search" -> search(value)
            "camera" -> {
                try { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); finish() }
                catch (e: Exception) { done("Kamera", "Kunne ikke åbne kameraet.", false) }
            }
            else -> done("Ukendt handling", kind, false)
        }
    }

    private fun cap(s: String) = s.trim().replaceFirstChar { it.uppercase() }

    // ---------- kontakter ----------
    private fun withContact(name: String, then: (Contacts.C) -> Unit) {
        ensurePerm(Manifest.permission.READ_CONTACTS) { ok ->
            if (!ok) {
                done("Kontakter", "Appen må ikke læse dine kontakter. Tryk GIV TILLADELSER i appen.", false)
                return@ensurePerm
            }
            val list = Contacts.find(this, name)
            when {
                list.isEmpty() -> done("Fandt ikke kontakten", "Ingen kontakt passer til \u201C$name\u201D.", false)
                list.size == 1 -> then(list[0])
                else -> {
                    show("Hvilken?", "Flere kontakter passer til \u201C$name\u201D")
                    list.forEach { c -> addButton(c.name + "  " + c.number, Ui.YELLOW) { then(c) } }
                    addButton("✖ ANNULLER", Ui.RED) { finish() }
                }
            }
        }
    }

    // ---------- SMS ----------
    private fun confirmSms(c: Contacts.C, text: String) {
        show("Send SMS til ${c.name}?", "\u201C$text\u201D")
        addButton("✔ SEND", Ui.GREEN) { sendSms(c, text) }
        addButton("↻ SIG TEKSTEN IGEN", Ui.YELLOW) {
            listen("Hvad skal der stå?") { r -> confirmSms(c, cap(r[0])) }
        }
        addButton("✖ ANNULLER", Ui.RED) { finish() }
    }

    @Suppress("DEPRECATION")
    private fun sendSms(c: Contacts.C, text: String) {
        ensurePerm(Manifest.permission.SEND_SMS) { ok ->
            if (!ok) {
                try {
                    startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + c.number)).putExtra("sms_body", text))
                    finish()
                } catch (e: Exception) { done("SMS", "Kunne ikke åbne beskeder-appen.", false) }
                return@ensurePerm
            }
            try {
                val sm: SmsManager = if (Build.VERSION.SDK_INT >= 31) getSystemService(SmsManager::class.java) else SmsManager.getDefault()
                val parts = sm.divideMessage(text)
                if (parts.size > 1) sm.sendMultipartTextMessage(c.number, null, parts, null, null)
                else sm.sendTextMessage(c.number, null, text, null, null)
                done("SMS sendt", "Til ${c.name}", true)
            } catch (e: Exception) {
                done("SMS kunne ikke sendes", e.message ?: "ukendt fejl", false)
            }
        }
    }

    // ---------- opkald ----------
    private fun confirmCall(c: Contacts.C) {
        show("Ring til ${c.name}?", c.number)
        addButton("✔ RING", Ui.GREEN) {
            ensurePerm(Manifest.permission.CALL_PHONE) { ok ->
                try {
                    val uri = Uri.parse("tel:" + Uri.encode(c.number))
                    startActivity(Intent(if (ok) Intent.ACTION_CALL else Intent.ACTION_DIAL, uri))
                    finish()
                } catch (e: Exception) { done("Opkald", "Kunne ikke ringe.", false) }
            }
        }
        addButton("✖ ANNULLER", Ui.RED) { finish() }
    }

    // ---------- Gemini ----------
    private val gemini = "com.google.android.apps.bard"

    private fun openGemini() {
        val i = packageManager.getLaunchIntentForPackage(gemini)
        if (i == null) { done("Gemini", "Gemini-appen er ikke installeret.", false); return }
        startActivity(i)
        finish()
    }

    private fun geminiAssist() {
        for (a in listOf("android.intent.action.VOICE_ASSIST", Intent.ACTION_VOICE_COMMAND, Intent.ACTION_ASSIST)) {
            try { startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish(); return } catch (_: Exception) {}
        }
        done("Gemini", "Kunne ikke starte assistenten. Sæt Gemini som assistent i telefonens indstillinger.", false)
    }

    private fun geminiText(text: String) {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Gemini", text))
        } catch (_: Exception) {}
        try {
            startActivity(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).setPackage(gemini))
            finish()
        } catch (e: Exception) {
            val i = packageManager.getLaunchIntentForPackage(gemini)
            if (i == null) done("Gemini", "Gemini-appen er ikke installeret.", false)
            else { startActivity(i); finish() }
        }
    }

    // ---------- apps og andet ----------
    private fun launch(pkg: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) done("Åbn app", "Appen kunne ikke åbnes.", false) else { startActivity(i); finish() }
    }

    private fun openAppByName(name: String) {
        val a = Apps.find(this, name)
        if (a == null) done("Fandt ikke appen", "Ingen app passer til \u201C$name\u201D.", false) else launch(a.second)
    }

    private fun torch(v: String) {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            if (id == null) { done("Lommelygte", "Telefonen har ingen lommelygte.", false); return }
            val on = when (v) { "on" -> true; "off" -> false; else -> !p.getBoolean("torch", false) }
            cm.setTorchMode(id, on)
            p.edit().putBoolean("torch", on).apply()
            done("Lommelygte", if (on) "Tændt" else "Slukket", true)
        } catch (e: Exception) {
            done("Lommelygte", e.message ?: "Kunne ikke styre lygten.", false)
        }
    }

    private fun timer(secs: Int) {
        try {
            startActivity(
                Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, secs)
                    .putExtra(AlarmClock.EXTRA_MESSAGE, "Timer")
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            )
            val txt = if (secs % 3600 == 0) "${secs / 3600} time(r)" else if (secs % 60 == 0) "${secs / 60} minut(ter)" else "$secs sekunder"
            done("Timer sat", txt, true)
        } catch (e: Exception) { done("Timer", "Kunne ikke sætte timeren.", false) }
    }

    private fun navigate(addr: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(addr))))
            finish()
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(addr))))
                finish()
            } catch (e2: Exception) { done("Navigér", "Ingen kort-app fundet.", false) }
        }
    }

    private fun search(q: String) {
        try {
            startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q))
            finish()
        } catch (e: Exception) { done("Søg", "Kunne ikke søge.", false) }
    }
}
