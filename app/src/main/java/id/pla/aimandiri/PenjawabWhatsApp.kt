package id.pla.aimandiri

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Alat penjawab WhatsApp otomatis untuk pengusaha (Lutfi, 18 Desember
 * 2026), digabung ke PLA AI Mandiri atas keputusannya. Bekerja di
 * latar belakang: pesan masuk dibaca dari notifikasi WhatsApp di HP
 * pemilik sendiri, dijawab memakai pengetahuan usaha yang tersimpan
 * di ponsel, dan dikirim lewat tombol balas notifikasi. Pertanyaan
 * yang tidak bisa dijawab tidak dikarang; diteruskan ke pemilik.
 */
class PenjawabWhatsApp : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val paket = sbn.packageName
        if (paket != "com.whatsapp" && paket != "com.whatsapp.w4b") return
        val prefs = getSharedPreferences("pla_ai_mandiri", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("penjawab_wa_aktif", false)) return
        val tambahan = sbn.notification.extras
        val pengirim = tambahan.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()?.trim().orEmpty()
        val isi = tambahan.getCharSequence(Notification.EXTRA_TEXT)
            ?.toString()?.trim().orEmpty()
        if (pengirim.isBlank() || isi.isBlank()) return
        // Jangan menjawab pesan sendiri dan pemberitahuan kelompok ramai.
        if (isi.contains("pesan baru") && isi.first().isDigit()) return
        val jawaban = jawab(prefs, pengirim, isi) ?: return
        balas(sbn, jawaban)
    }

    private fun jawab(
        prefs: android.content.SharedPreferences,
        pengirim: String,
        isi: String
    ): String? {
        val teks = isi.lowercase()
        val namaUsaha = prefs.getString("usaha_nama", "Pijat Lutfi Anwar")
        val harga = prefs.getString(
            "usaha_harga",
            "1 jam Rp60.000, 1 jam 30 menit Rp90.000, 2 jam Rp120.000, " +
                "pijat perut tambahan Rp15.000 sampai Rp30.000"
        )
        val jam = prefs.getString(
            "usaha_jam", "setiap hari jam 06.00 sampai 21.00, " +
                "Jumat jam 06.00 sampai 10.00 dan 13.00 sampai 21.00"
        )
        val alamat = prefs.getString(
            "usaha_alamat",
            "Desa Kebalan Pelang, Jalan Kenanga RT 02 RW 03, Babat, Lamongan"
        )
        return when {
            listOf("harga", "tarif", "berapa", "biaya").any { teks.contains(it) } ->
                "Terima kasih sudah menghubungi $namaUsaha. " +
                    "Harganya: $harga. Silakan pesan lewat WhatsApp ini " +
                    "untuk mengatur jadwal."
            listOf("jam", "buka", "tutup", "kapan").any { teks.contains(it) } ->
                "$namaUsaha buka $jam. Silakan pesan lewat WhatsApp ini " +
                    "untuk mengatur jadwal."
            listOf("alamat", "di mana", "lokasi", "tempat").any { teks.contains(it) } ->
                "Alamat $namaUsaha: $alamat. Panggilan ke rumah juga bisa, " +
                    "pesan lewat WhatsApp dulu untuk mengatur transportasi."
            listOf("pesan", "booking", "jadwal", "daftar", "mau pijat")
                .any { teks.contains(it) } ->
                "Baik, terima kasih. Untuk pesan di $namaUsaha, mohon " +
                    "sebutkan nama, hari dan jam yang diinginkan, serta " +
                    "lama pijatnya. Pesan Anda kami teruskan ke pemilik " +
                    "untuk ditegaskan jadwalnya."
            listOf("halo", "hai", "assalamualaikum", "selamat", "permisi")
                .any { teks.contains(it) } ->
                "Waalaikumsalam, terima kasih sudah menghubungi " +
                    "$namaUsaha. Silakan tanya harga, jam buka, alamat, " +
                    "atau langsung pesan jadwal."
            else -> {
                // Yang tidak bisa dijawab tidak dikarang dan tidak
                // dibalas berulang-ulang ke orang yang sama.
                val kunci = "wa_teruskan_" + pengirim.hashCode()
                val terakhir = prefs.getLong(kunci, 0)
                if (System.currentTimeMillis() - terakhir < 3600_000) {
                    null
                } else {
                    prefs.edit()
                        .putLong(kunci, System.currentTimeMillis()).apply()
                    "Terima kasih pesannya. Pesan Anda kami teruskan ke " +
                        "pemilik $namaUsaha dan akan dibalas secepatnya."
                }
            }
        }
    }

    private fun balas(sbn: StatusBarNotification, jawaban: String) {
        val tindakan = sbn.notification.actions ?: return
        for (aksi in tindakan) {
            val masukan = aksi.remoteInputs ?: continue
            for (input in masukan) {
                val maksud = Intent()
                val bundel = Bundle()
                bundel.putCharSequence(input.resultKey, jawaban)
                RemoteInput.addResultsToIntent(arrayOf(input), maksud, bundel)
                try {
                    aksi.actionIntent.send(this, 0, maksud)
                } catch (e: Exception) {
                    // Balasan gagal terkirim; pemilik tetap melihat
                    // pesan aslinya di WhatsApp.
                }
                return
            }
        }
    }
}
