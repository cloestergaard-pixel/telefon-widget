package dk.telefonwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews

class TelefonWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { refresh(context, mgr, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val p = context.getSharedPreferences("cfg", Context.MODE_PRIVATE)
        ids.forEach { Cfg.remove(p, it) }
    }

    companion object {
        private val COLOR_RES = intArrayOf(
            R.drawable.btn, R.drawable.btn_cyan, R.drawable.btn_green, R.drawable.btn_orange,
            R.drawable.btn_white, R.drawable.btn_pink, R.drawable.btn_purple,
            R.drawable.btn_red, R.drawable.btn_blue, R.drawable.btn_lime
        )
        private fun layoutFor(label: String): Int {
            val words = label.trim().split(Regex("\\s+")).size
            return when {
                words <= 1 -> R.layout.btn1
                words == 2 -> R.layout.btn2
                else -> R.layout.btn3
            }
        }

        fun refresh(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val p = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
            val slots = Cfg.load(p, id) ?: Cfg.defaults().take(4)
            val n = slots.size.coerceIn(1, 10)
            val cols = 2
            val v = RemoteViews(ctx.packageName, R.layout.widget)
            v.removeAllViews(R.id.grid)
            var i = 0
            while (i < n) {
                val row = RemoteViews(ctx.packageName, R.layout.row)
                var k = 0
                while (k < cols && i < n) {
                    val s = slots[i]
                    val b = RemoteViews(ctx.packageName, layoutFor(s.label))
                    b.setTextViewText(R.id.b, s.label)
                    b.setInt(R.id.b, "setBackgroundResource", COLOR_RES[s.color.coerceIn(0, COLOR_RES.size - 1)])
                    b.setContentDescription(R.id.b, if (s.kind == "voice") "Talestyring" else s.label)
                    val intent = Intent(ctx, ActionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .setData(Uri.parse("tw://widget/$id/$i"))
                        .putExtra("kind", s.kind).putExtra("value", s.value).putExtra("label", s.label)
                    b.setOnClickPendingIntent(
                        R.id.b,
                        PendingIntent.getActivity(ctx, id * 100 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    )
                    row.addView(R.id.row, b)
                    i++; k++
                }
                v.addView(R.id.grid, row)
            }
            mgr.updateAppWidget(id, v)
        }
    }
}
