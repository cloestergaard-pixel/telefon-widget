package dk.telefonwidget

import android.content.Context
import android.provider.ContactsContract
import java.util.Locale

object Contacts {
    class C(val name: String, val number: String)

    private fun norm(s: String): String =
        s.lowercase(Locale("da")).replace(Regex("[^\\p{L}\\p{Nd}]+"), " ").trim()

    private fun dist(a: String, b: String): Int {
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]
            d[0] = i
            for (j in 1..b.length) {
                val tmp = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return d[b.length]
    }

    private fun tokenMatch(q: String, n: String): Boolean =
        q == n || (q.length >= 3 && n.startsWith(q)) || (q.length >= 4 && n.length >= 4 && dist(q, n) <= 1)

    private fun score(nq: String, nn: String): Int {
        if (nq.isEmpty() || nn.isEmpty()) return 0
        if (nq == nn) return 100
        val qt = nq.split(" ")
        val nt = nn.split(" ")
        return if (qt.all { q -> nt.any { tokenMatch(q, it) } }) 80 else 0
    }

    fun find(ctx: Context, query: String): List<C> {
        val q = query.trim()
        if (Regex("^[+0-9 ]{3,}$").matches(q)) return listOf(C(q, q.replace(" ", "")))
        val nq = norm(q)
        val res = ArrayList<Pair<Int, C>>()
        ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        )?.use { cur ->
            while (cur.moveToNext()) {
                val name = cur.getString(0) ?: continue
                val num = cur.getString(1) ?: continue
                val sc = score(nq, norm(name))
                if (sc > 0) res.add(Pair(sc, C(name, num)))
            }
        }
        if (res.isEmpty()) return emptyList()
        val best = res.maxOf { it.first }
        val seen = HashSet<String>()
        val out = ArrayList<C>()
        for ((sc, c) in res) {
            if (sc != best) continue
            val digits = c.number.filter { it.isDigit() }.takeLast(8)
            if (seen.add(digits)) out.add(c)
        }
        return out.take(6)
    }
}
