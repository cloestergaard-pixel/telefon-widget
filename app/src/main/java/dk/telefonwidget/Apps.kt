package dk.telefonwidget

import android.content.Context
import android.content.Intent

object Apps {
    fun list(ctx: Context): List<Pair<String, String>> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { Pair(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
    }

    fun find(ctx: Context, name: String): Pair<String, String>? {
        val n = Voice.norm(name)
        if (n.isEmpty()) return null
        val all = list(ctx)
        return all.firstOrNull { Voice.norm(it.first) == n }
            ?: all.firstOrNull { Voice.norm(it.first).startsWith(n) }
            ?: all.firstOrNull { Voice.norm(it.first).contains(n) }
            ?: all.firstOrNull { n.contains(Voice.norm(it.first)) && Voice.norm(it.first).length >= 4 }
    }
}
