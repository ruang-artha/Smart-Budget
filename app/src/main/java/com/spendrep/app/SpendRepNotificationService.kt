package com.spendrep.app

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject

class SpendRepNotificationService : NotificationListenerService() {

    companion object {
        const val ACTION_NEW_NOTIF = "com.spendrep.app.NEW_NOTIF"
        private val FINANCE_HINTS = listOf(
            "gopay", "gojek", "ovo", "dana", "shopeepay", "shopee", "linkaja",
            "bca", "mybca", "mandiri", "livin", "bri", "brimo", "bni", "wondr",
            "seabank", "jago", "blu", "krom", "qris", "rp ", "rp.", "idr"
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: ""
        if (pkg == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""

        val combined = listOf(title, bigText.ifBlank { text }).filter { it.isNotBlank() }.joinToString(" - ")
        if (combined.isBlank()) return

        val check = "$combined $pkg".lowercase()
        val hasKeyword = FINANCE_HINTS.any { check.contains(it) }
        val hasAmount = Regex("""(?:rp\.?|idr)\s*[0-9.,]+|[0-9]{1,3}(?:\.[0-9]{3})+""", RegexOption.IGNORE_CASE).containsMatchIn(combined)
        if (!hasKeyword || !hasAmount) return

        // Simpan ke antrean lokal agar tercatat meski aplikasi sedang tertutup
        val prefs = getSharedPreferences("spendrep_notif_queue", Context.MODE_PRIVATE)
        val raw = prefs.getString("items", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            val obj = JSONObject().apply {
                put("text", combined)
                put("pkg", pkg)
            }
            arr.put(obj)
            prefs.edit().putString("items", arr.toString()).apply()
        } catch (_: Exception) {}

        // Kirim broadcast jika MainActivity sedang terbuka
        val intent = Intent(ACTION_NEW_NOTIF).apply {
            setPackage(packageName)
            putExtra("text", combined)
            putExtra("pkg", pkg)
        }
        sendBroadcast(intent)
    }
}
