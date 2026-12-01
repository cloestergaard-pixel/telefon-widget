package dk.telefonwidget

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object Cfg {
    class Slot(val label: String, val kind: String, val value: String, val color: Int = 0)

    val COLOR_NAMES = listOf("Gul", "Cyan", "Grøn", "Orange", "Hvid", "Lyserød", "Lilla", "Rød", "Blå", "Lime")
    val COLOR_VALUES = intArrayOf(
        0xFFFFD600.toInt(), 0xFF00E5FF.toInt(), 0xFF00E676.toInt(), 0xFFFF9100.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFF80AB.toInt(), 0xFFE040FB.toInt(),
        0xFFFF3D3D.toInt(), 0xFF448AFF.toInt(), 0xFFC6FF00.toInt()
    )

    fun defaults(): List<Slot> = listOf(
        Slot("🎤", "voice", ""), Slot("SMS", "sms_ask", "", 1),
        Slot("LYDBESKED", "audio", "", 2), Slot("RING", "call_ask", "", 3),
        Slot("GEMINI", "gemini", "", 6), Slot("SPØRG GEMINI", "gemini_ask", "", 6),
        Slot("LYGTE", "torch", "", 4), Slot("KAMERA", "camera", "", 8),
        Slot("ÅBN APP", "app_ask", "", 9), Slot("SØG", "search_ask", "", 5)
    )

    fun load(p: SharedPreferences, id: Int): List<Slot>? {
        val t = p.getString("w_$id", null) ?: return null
        return try {
            val a = JSONObject(t).getJSONArray("slots")
            val list = ArrayList<Slot>()
            for (i in 0 until a.length()) {
                val x = a.getJSONObject(i)
                list.add(Slot(x.getString("l"), x.getString("k"), x.getString("v"), x.optInt("c", 0).coerceIn(0, COLOR_NAMES.size - 1)))
            }
            list
        } catch (e: Exception) { null }
    }

    fun save(p: SharedPreferences, id: Int, slots: List<Slot>) {
        val a = JSONArray()
        slots.forEach { a.put(JSONObject().put("l", it.label).put("k", it.kind).put("v", it.value).put("c", it.color)) }
        p.edit().putString("w_$id", JSONObject().put("slots", a).toString()).apply()
    }

    fun remove(p: SharedPreferences, id: Int) { p.edit().remove("w_$id").apply() }
}
