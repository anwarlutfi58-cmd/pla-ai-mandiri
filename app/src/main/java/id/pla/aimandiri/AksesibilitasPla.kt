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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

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
