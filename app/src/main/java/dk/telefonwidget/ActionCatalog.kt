package dk.telefonwidget

import android.app.Activity

/** Listen over handlinger, man kan lægge på en knap eller en talekommando. */
object ActionCatalog {
    fun choose(act: Activity, includeVoice: Boolean, onDone: (Cfg.Slot) -> Unit) {
        val names = ArrayList<String>()
        val acts = ArrayList<() -> Unit>()
        fun add(n: String, a: () -> Unit) { names.add(n); acts.add(a) }

        if (includeVoice) add("🎤 Mikrofon: sig en hel kommando (fri tale)") { onDone(Cfg.Slot("🎤", "voice", "")) }
        add("SMS: jeg siger modtager og tekst") { onDone(Cfg.Slot("SMS", "sms_ask", "")) }
        add("SMS: fast modtager og fast tekst") {
            Ui.askText(act, "Kontaktens navn", "fx Mette", "") { n0 ->
                val n = n0.replace("|", " ")
                Ui.askText(act, "Teksten i beskeden", "fx Jeg er på vej", "") { t ->
                    onDone(Cfg.Slot("SMS " + n.uppercase(), "sms", "$n|$t"))
                }
            }
        }
        add("Lydbesked: optag, lyt og send") { onDone(Cfg.Slot("LYDBESKED", "audio", "")) }
        add("Ring op: jeg siger hvem") { onDone(Cfg.Slot("RING", "call_ask", "")) }
        add("Ring op: fast kontakt") {
            Ui.askText(act, "Kontaktens navn", "fx Mette", "") { n ->
                onDone(Cfg.Slot("RING " + n.uppercase(), "call", n))
            }
        }
        add("Åbn Gemini") { onDone(Cfg.Slot("GEMINI", "gemini", "")) }
        add("Gemini: stil et spørgsmål med stemmen") { onDone(Cfg.Slot("SPØRG GEMINI", "gemini_ask", "")) }
        add("Gemini-assistent (lytter med det samme)") { onDone(Cfg.Slot("GEMINI TAL", "gemini_assist", "")) }
        add("Åbn app: jeg siger navnet") { onDone(Cfg.Slot("ÅBN APP", "app_ask", "")) }
        add("Åbn app: vælg en bestemt app") {
            val apps = Apps.list(act)
            Ui.pick(act, "Vælg app", apps.map { it.first }) { i -> onDone(Cfg.Slot(apps[i].first.uppercase(), "app", apps[i].second)) }
        }
        add("Lommelygte til og fra") { onDone(Cfg.Slot("LYGTE", "torch", "")) }
        add("Timer") {
            val names2 = listOf("1 minut", "2 minutter", "5 minutter", "10 minutter", "15 minutter", "30 minutter", "1 time")
            val secs = listOf(60, 120, 300, 600, 900, 1800, 3600)
            Ui.pick(act, "Timer", names2) { i -> onDone(Cfg.Slot("TIMER " + names2[i].uppercase(), "timer", secs[i].toString())) }
        }
        add("Navigér: jeg siger adressen") { onDone(Cfg.Slot("NAVIGÉR", "navigate_ask", "")) }
        add("Søg på nettet: jeg siger søgningen") { onDone(Cfg.Slot("SØG", "search_ask", "")) }
        add("Kamera") { onDone(Cfg.Slot("KAMERA", "camera", "")) }

        Ui.pick(act, "Hvad skal ske?", names) { i -> acts[i]() }
    }
}
