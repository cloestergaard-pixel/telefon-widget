package dk.telefonwidget

/** Forstår danske sætninger som "send en sms til Mette med teksten jeg er på vej". */
object Parser {
    class A(val kind: String, val value: String)

    private val I = RegexOption.IGNORE_CASE
    private fun clean(s: String) = s.trim().trim('.', ',', '!', '?', ' ')

    private val SMS = Regex("""^(?:send|skriv)?\s*(?:en|et)?\s*(?:sms|besked|tekstbesked)\s*(?:til)?\s+(.+)$""", I)
    private val SMS_ONLY = Regex("""^(?:send|skriv)\s+(?:en|et)?\s*(?:sms|besked|tekstbesked)$""", I)
    private val SEP = Regex("""\s+(?:med teksten|med beskeden|med følgende tekst|med følgende besked|med følgende|der siger|som siger|og skriv|og skrive|hvor der står|med indholdet|og sig)\s+""", I)
    private val AUDIO = Regex("""lydbesked|optag""", I)
    private val TO = Regex("""\btil\s+(.+)$""", I)
    private val CALL = Regex("""^(?:ring|opkald)(?:\s+op)?(?:\s+til)?\s+(.+)$""", I)
    private val GEM_OPEN = Regex("""^åbn gemini$""", I)
    private val GEM_Q = Regex("""^(?:spørg|spørg til)\s+gemini\s+(?:om\s+)?(.+)$""", I)
    private val GEM_ASK = Regex("""^(?:spørg|tal med|brug)\s+gemini$""", I)
    private val GEM = Regex("""^gemini$""", I)
    private val TORCH = Regex("""lommelygte|lygte""", I)
    private val TIMER = Regex("""timer\D*?(\d+)\s*(sekund\w*|minut\w*|time\w*)""", I)
    private val NAV = Regex("""^(?:navigér|navigèr|naviger|kør)\s+(?:til\s+)?(.+)$""", I)
    private val SEARCH = Regex("""^(?:søg|google|find)\s+(?:efter\s+)?(.+)$""", I)
    private val CAMERA = Regex("""kamera""", I)
    private val APP = Regex("""^(?:åbn|start)\s+(.+)$""", I)

    fun parse(raw: String): A? {
        val t = raw.trim()
        if (t.isEmpty()) return null

        if (SMS_ONLY.containsMatchIn(t)) return A("sms_ask", "")
        SMS.find(t)?.let { m ->
            val rest = m.groupValues[1]
            val sep = SEP.find(rest)
            return if (sep != null) {
                val name = clean(rest.substring(0, sep.range.first))
                val text = rest.substring(sep.range.last + 1).trim()
                A("sms", name.replace("|", " ") + "|" + text.replaceFirstChar { it.uppercase() })
            } else A("sms_text", clean(rest).replace("|", " "))
        }
        if (AUDIO.containsMatchIn(t)) return A("audio", TO.find(t)?.groupValues?.get(1)?.let { clean(it) } ?: "")
        CALL.find(t)?.let { return A("call", clean(it.groupValues[1])) }
        if (GEM_OPEN.containsMatchIn(t)) return A("gemini", "")
        GEM_Q.find(t)?.let { return A("gemini_text", clean(it.groupValues[1])) }
        if (GEM_ASK.containsMatchIn(t)) return A("gemini_ask", "")
        if (GEM.containsMatchIn(t)) return A("gemini_assist", "")
        if (TORCH.containsMatchIn(t)) {
            val low = t.lowercase()
            return A("torch", if (low.contains("tænd")) "on" else if (low.contains("sluk")) "off" else "")
        }
        TIMER.find(t)?.let { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return@let
            val u = m.groupValues[2].lowercase()
            val secs = if (u.startsWith("sek")) n else if (u.startsWith("min")) n * 60 else n * 3600
            return A("timer", secs.toString())
        }
        NAV.find(t)?.let { return A("navigate", clean(it.groupValues[1])) }
        SEARCH.find(t)?.let { return A("search", clean(it.groupValues[1])) }
        if (CAMERA.containsMatchIn(t)) return A("camera", "")
        APP.find(t)?.let { return A("app_name", clean(it.groupValues[1])) }
        return null
    }
}
