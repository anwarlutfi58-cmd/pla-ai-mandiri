package id.pla.aimandiri

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Menulis hasil dikte asisten PLA ke kolom yang sedang aktif di
 * aplikasi lain, misalnya kolom pesan WhatsApp. Hanya menulis teks
 * ucapan pengguna sendiri, tidak membaca isi percakapan.
 */
class LayananAksesibilitasPla : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        contoh = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Menyesuaikan merek HP (Samsung, Xiaomi, Vivo, Oppo, Realme,
        // dan lain-lain): nama ubin pengaturan cepat berbeda-beda,
        // dicari dari semua nama yang dikenal, Indonesia dan Inggris.
        val prefs = getSharedPreferences("pla_ai_mandiri", MODE_PRIVATE)
        val target = prefs.getString("ubin_diketuk", null) ?: return
        val akar = rootInActiveWindow ?: return
        val namaUbin = when (target) {
            "wifi" -> listOf("Wi-Fi", "Wifi", "WLAN")
            "bluetooth" -> listOf("Bluetooth")
            "data" -> listOf(
                "Data seluler", "Mobile data", "Data", "Internet",
                "Jaringan seluler"
            )
            else -> return
        }
        for (nama in namaUbin) {
            val simpul = akar.findAccessibilityNodeInfosByText(nama)
            for (node in simpul) {
                var sekarang: AccessibilityNodeInfo? = node
                while (sekarang != null && !sekarang.isClickable) {
                    sekarang = sekarang.parent
                }
                if (sekarang != null &&
                    sekarang.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                ) {
                    prefs.edit().remove("ubin_diketuk").apply()
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    return
                }
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (contoh === this) contoh = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var contoh: LayananAksesibilitasPla? = null

        private fun kolomFokus(): AccessibilityNodeInfo? {
            val layanan = contoh ?: return null
            val fokus = layanan.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            return if (fokus != null && fokus.isEditable) fokus else null
        }

        /** Buka pengaturan cepat lalu ketuk ubin yang diminta. */
        fun ketukUbinPengaturanCepat(target: String): Boolean {
            val layanan = contoh ?: return false
            layanan.getSharedPreferences("pla_ai_mandiri", MODE_PRIVATE)
                .edit().putString("ubin_diketuk", target).apply()
            return layanan.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
        }

        fun teksKolomFokus(): String =
            kolomFokus()?.text?.toString().orEmpty()

        fun tulisKeKolomFokus(teks: String): Boolean {
            val kolom = kolomFokus() ?: return false
            val argumen = Bundle().apply {
                putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    teks
                )
            }
            return kolom.performAction(
                AccessibilityNodeInfo.ACTION_SET_TEXT, argumen
            )
        }
    }
}
