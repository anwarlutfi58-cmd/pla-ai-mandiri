package id.pla.aimandiri

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager

/**
 * Kirim pesan atas perintah pengguna, seperti asisten lama
 * (Lutfi, 18 Desember 2026): "kirim WhatsApp ke <nama> isi <teks>"
 * atau "kirim SMS ke <nama> isi <teks>". Pengiriman selalu sesudah
 * pengguna mengetuk tombol kirim pada layar penegasan.
 */
object PengirimPesan {

    data class PerintahKirim(
        val lewatWhatsApp: Boolean,
        val tujuan: String,
        val isi: String
    )

    fun bacaPerintah(kalimat: String): PerintahKirim? {
        val pola = Regex(
            "(?i)kirim\\s+(whatsapp|wa|sms)\\s+ke\\s+(.+?)\\s+" +
                "(?:isi|pesan|bilang|katakan)\\s+(.+)"
        )
        val cocok = pola.find(kalimat.trim().trimEnd('.', '?')) ?: return null
        val lewat = cocok.groupValues[1].lowercase() != "sms"
        return PerintahKirim(
            lewat,
            cocok.groupValues[2].trim(),
            cocok.groupValues[3].trim()
        )
    }

    /** Nomor dari nama kontak, atau tujuan itu sendiri bila berupa nomor. */
    fun nomorTujuan(context: Context, tujuan: String): String? {
        val angka = tujuan.filter { it.isDigit() || it == '+' }
        if (angka.count { it.isDigit() } >= 9) return angka
        if (context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) return null
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        context.contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
            arrayOf("%$tujuan%"),
            null
        )?.use { kursor ->
            if (kursor.moveToFirst()) return kursor.getString(1)
        }
        return null
    }

    private fun nomorInternasional(nomor: String): String {
        var n = nomor.filter { it.isDigit() }
        if (n.startsWith("0")) n = "62" + n.drop(1)
        return n
    }

    /** Membuka WhatsApp pada percakapan tujuan, teks sudah tertulis. */
    fun bukaWhatsApp(context: Context, nomor: String, isi: String): Boolean {
        val uri = Uri.parse(
            "https://wa.me/" + nomorInternasional(nomor) +
                "?text=" + Uri.encode(isi)
        )
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun kirimSms(context: Context, nomor: String, isi: String): Boolean {
        if (context.checkSelfPermission(android.Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        return try {
            val pengelola = context.getSystemService(SmsManager::class.java)
            val bagian = pengelola.divideMessage(isi)
            if (bagian.size > 1) {
                pengelola.sendMultipartTextMessage(nomor, null, bagian, null, null)
            } else {
                pengelola.sendTextMessage(nomor, null, isi, null, null)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
