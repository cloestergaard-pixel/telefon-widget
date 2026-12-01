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
        private val BTN = intArrayOf(R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4, R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9)
        private val ROW = intArrayOf(R.id.row0, R.id.row1, R.id.row2, R.id.row3, R.id.row4)
        private val COLOR_RES = intArrayOf(
            R.drawable.btn, R.drawable.btn_cyan, R.drawable.btn_green, R.drawable.btn_orange,
            R.drawable.btn_white, R.drawable.btn_pink, R.drawable.btn_purple,
            R.drawable.btn_red, R.drawable.btn_blue, R.drawable.btn_lime
        )

        fun refresh(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val p = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
            val slots = Cfg.load(p, id) ?: Cfg.defaults().take(4)
            val n = slots.size.coerceIn(1, 10)
            val v = RemoteViews(ctx.packageName, R.layout.widget)
            for (r in 0..4) v.setViewVisibility(ROW[r], if (n > r * 2) View.VISIBLE else View.GONE)
            for (i in 0..9) {
                if (i < n) {
                    val s = slots[i]
                    v.setViewVisibility(BTN[i], View.VISIBLE)
                    v.setTextViewText(BTN[i], s.label)
                    v.setInt(BTN[i], "setBackgroundResource", COLOR_RES[s.color.coerceIn(0, COLOR_RES.size - 1)])
                    v.setContentDescription(BTN[i], if (s.kind == "voice") "Talestyring" else s.label)
                    val intent = Intent(ctx, ActionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .setData(Uri.parse("tw://widget/$id/$i"))
                        .putExtra("kind", s.kind).putExtra("value", s.value).putExtra("label", s.label)
                    val pi = PendingIntent.getActivity(
                        ctx, id * 10 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    v.setOnClickPendingIntent(BTN[i], pi)
                } else {
                    v.setViewVisibility(BTN[i], View.GONE)
                }
            }
            mgr.updateAppWidget(id, v)
        }
    }
}
