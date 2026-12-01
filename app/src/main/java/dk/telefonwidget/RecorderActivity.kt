package dk.telefonwidget

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.*
import java.io.File

/** Optag en lydbesked, lyt den igennem, og godkend før den sendes. */
class RecorderActivity : Activity() {
    private enum class St { READY, RECORDING, REVIEW }

    private val handler = Handler(Looper.getMainLooper())
    private var state = St.READY
    private var rec: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var file: File? = null
    private var startMs = 0L
    private var seconds = 0
    private var number: String? = null
    private var toName = ""
    private lateinit var root: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        toName = intent.getStringExtra("to") ?: ""
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(40, 80, 40, 40)
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); isFillViewport = true; addView(root) })
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 5)
        }
        if (toName.isNotEmpty() && checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            val c = Contacts.find(this, toName)
            if (c.size == 1) { number = c[0].number; toName = c[0].name }
        }
        build()
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 5 && (res.isEmpty() || res[0] != PackageManager.PERMISSION_GRANTED)) {
            Toast.makeText(this, "Mikrofon-tilladelse mangler", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        try { rec?.release() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
    }

    private fun big(t: String, color: Int, onClick: () -> Unit) = Ui.button(this, t, color, 230).apply {
        setOnClickListener { Fb.tap(this@RecorderActivity); onClick() }
    }

    private fun text(t: String, size: Float, color: Int) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); gravity = Gravity.CENTER; setPadding(0, 30, 0, 10)
    }

    private fun build() {
        root.removeAllViews()
        root.addView(Ui.title(this, "Lydbesked"))
        if (toName.isNotEmpty()) root.addView(text("Til: $toName", 26f, Color.WHITE))
        when (state) {
            St.READY -> {
                root.addView(text("Tryk på OPTAG, og tal. Bagefter kan du lytte den igennem, før den sendes.", 24f, Color.WHITE))
                root.addView(big("● OPTAG", Ui.RED) { startRec() })
                root.addView(big("✖ ANNULLER", Color.WHITE) { finish() })
            }
            St.RECORDING -> {
                root.addView(text("● Optager...  " + fmt(seconds), 34f, Ui.RED).apply { id = TIMER_ID })
                root.addView(big("■ STOP", Ui.YELLOW) { stopRec() })
            }
            St.REVIEW -> {
                root.addView(text("Lydbesked på " + fmt(seconds), 30f, Color.WHITE))
                val play = big(if (player?.isPlaying == true) "■ STOP AFSPILNING" else "▶ LYT IGENNEM", Ui.YELLOW) { togglePlay() }
                root.addView(play)
                root.addView(big("✔ GODKEND OG SEND", Ui.GREEN) { approve() })
                root.addView(big("↻ OPTAG IGEN", Ui.ORANGE) { discard(); state = St.READY; build() })
                root.addView(big("✖ ANNULLER", Color.WHITE) { discard(); finish() })
            }
        }
    }

    private fun fmt(s: Int) = String.format("%d:%02d", s / 60, s % 60)

    private fun startRec() {
        try {
            val dir = File(cacheDir, "audio").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val f = File(dir, "lydbesked-" + System.currentTimeMillis() + ".m4a")
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(96000)
            r.setAudioSamplingRate(44100)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r
            file = f
            startMs = System.currentTimeMillis()
            seconds = 0
            state = St.RECORDING
            build()
            handler.postDelayed(tick, 500)
        } catch (e: Exception) {
            Toast.makeText(this, "Kunne ikke starte optagelsen: " + (e.message ?: ""), Toast.LENGTH_LONG).show()
        }
    }

    private val tick: Runnable = object : Runnable {
        override fun run() {
            if (state != St.RECORDING) return
            seconds = ((System.currentTimeMillis() - startMs) / 1000).toInt()
            (root.findViewById<TextView>(TIMER_ID))?.text = "● Optager...  " + fmt(seconds)
            handler.postDelayed(this, 500)
        }
    }

    private fun stopRec() {
        handler.removeCallbacks(tick)
        try { rec?.stop() } catch (_: Exception) {}
        try { rec?.release() } catch (_: Exception) {}
        rec = null
        seconds = ((System.currentTimeMillis() - startMs) / 1000).toInt()
        state = St.REVIEW
        build()
    }

    private fun togglePlay() {
        val f = file ?: return
        if (player?.isPlaying == true) {
            player?.stop(); player?.release(); player = null
            build()
            return
        }
        try {
            val mp = MediaPlayer()
            mp.setDataSource(f.absolutePath)
            mp.prepare()
            mp.setOnCompletionListener { try { it.release() } catch (_: Exception) {}; player = null; build() }
            mp.start()
            player = mp
            build()
        } catch (e: Exception) {
            Toast.makeText(this, "Kunne ikke afspille: " + (e.message ?: ""), Toast.LENGTH_LONG).show()
        }
    }

    private fun discard() {
        try { player?.release() } catch (_: Exception) {}
        player = null
        file?.delete()
        file = null
    }

    private fun approve() {
        val f = file ?: return
        try { player?.release() } catch (_: Exception) {}
        player = null
        val uri = AudioProvider.uriFor(f)
        val send = Intent(Intent.ACTION_SEND).setType("audio/mp4")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("Lydbesked", uri)
        number?.let { send.putExtra("address", it) }
        try {
            startActivity(Intent.createChooser(send, "Send lydbesked med").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Kunne ikke dele lydfilen", Toast.LENGTH_LONG).show()
        }
    }

    companion object { private const val TIMER_ID = 0x7f0a1234 }
}
