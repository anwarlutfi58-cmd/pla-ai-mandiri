package id.pla.aimandiri

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Alat usaha dan alat harian PLA (keputusan Lutfi, 18 Desember 2026:
 * semuanya ditanam kecuali suara sendiri, yang hanya dibuat bila
 * suara ciri khas buatan sendiri, bukan mengambil dari internet).
 * Semua catatan hanya di ponsel pemilik.
 */
object AlatUsaha {

    fun jawab(context: Context, kalimat: String): String? {
        val prefs = context.getSharedPreferences(
            "pla_ai_mandiri", Context.MODE_PRIVATE
        )
        val teks = kalimat.lowercase().trim()
        return when {
            teks.startsWith("catat pelanggan") -> {
                val isi = kalimat.substringAfter("catat pelanggan").trim()
                tambah(prefs, "pelanggan", isi)
                "Pelanggan dicatat: $isi. Ingatan pelanggan tersimpan di ponsel ini."
            }
            teks.contains("daftar pelanggan") || teks.contains("pelanggan saya") ->
                daftar(prefs, "pelanggan", "Pelanggan yang saya ingat")
            teks.startsWith("ingatkan saya") || teks.startsWith("pengingat") -> {
                val isi = kalimat
                    .substringAfter("ingatkan saya").trim()
                    .ifBlank { kalimat.substringAfter("pengingat").trim() }
                tambah(prefs, "pengingat", isi)
                jadwalkanPengingat(context, isi)
                "Pengingat dicatat: $isi. Saya ingatkan lewat notifikasi."
            }
            teks.contains("daftar pengingat") || teks.contains("pengingat saya") ->
                daftar(prefs, "pengingat", "Pengingat Anda")
            teks.startsWith("catat pesanan") -> {
                val isi = kalimat.substringAfter("catat pesanan").trim()
                tambah(prefs, "pesanan", isi)
                "Pesanan dicatat: $isi."
            }
            teks.startsWith("catat pembayaran") || teks.startsWith("sudah bayar") -> {
                val isi = kalimat
                    .substringAfter("catat pembayaran").trim()
                    .ifBlank { kalimat.substringAfter("sudah bayar").trim() }
                tambah(prefs, "pembayaran", isi)
                "Pembayaran dicatat: $isi."
            }
            teks.contains("laporan usaha") || teks.contains("laporan hari ini") ->
                "Laporan usaha Anda. " +
                    daftar(prefs, "pesanan", "Pesanan") + " " +
                    daftar(prefs, "pembayaran", "Pembayaran")
            teks.contains("katalog") -> katalog(prefs)
            teks.contains("krama") || teks.contains("kromo") ->
                terjemahKrama(kalimat)
            teks.startsWith("bacakan") -> {
                val isi = kalimat.substringAfter("bacakan").trim()
                if (isi.isBlank()) {
                    "Sebutkan teks yang mau dibacakan sesudah kata bacakan."
                } else {
                    "Saya bacakan: $isi"
                }
            }
            teks.contains("cadangkan data") || teks.contains("buat cadangan") ->
                cadangkan(context, prefs)
            teks.startsWith("cari berkas") || teks.startsWith("cari lagu") ->
                cariBerkas(context, kalimat)
            teks.contains("wifi") || teks.contains("wi-fi") ->
                konektivitas(context, "wifi", teks)
            teks.contains("bluetooth") ->
                konektivitas(context, "bluetooth", teks)
            teks.contains("data seluler") || teks.contains("data internet") ->
                konektivitas(context, "data", teks)
            teks.contains("senter") -> senter(context, teks)
            teks.contains("volume naik") || teks.contains("besarkan suara") ->
                volume(context, true)
            teks.contains("volume turun") || teks.contains("kecilkan suara") ->
                volume(context, false)
            else -> null
        }
    }

    private fun tambah(
        prefs: android.content.SharedPreferences, kunci: String, isi: String
    ) {
        val daftar = try {
            JSONArray(prefs.getString(kunci, "[]"))
        } catch (e: Exception) { JSONArray() }
        daftar.put(JSONObject().apply {
            put("isi", isi)
            put("waktu", System.currentTimeMillis())
        })
        prefs.edit().putString(kunci, daftar.toString()).apply()
    }

    private fun daftar(
        prefs: android.content.SharedPreferences, kunci: String, judul: String
    ): String {
        val daftar = try {
            JSONArray(prefs.getString(kunci, "[]"))
        } catch (e: Exception) { JSONArray() }
        if (daftar.length() == 0) return "$judul masih kosong."
        val baris = (0 until daftar.length()).joinToString(". ") { i ->
            "${i + 1}. ${daftar.optJSONObject(i)?.optString("isi")}"
        }
        return "$judul: $baris."
    }

    private fun katalog(prefs: android.content.SharedPreferences): String {
        val nama = prefs.getString("usaha_nama", "Pijat Lutfi Anwar")
        val harga = prefs.getString(
            "usaha_harga",
            "1 jam Rp60.000, 1 jam 30 menit Rp90.000, 2 jam Rp120.000, " +
                "pijat perut tambahan Rp15.000 sampai Rp30.000"
        )
        return "Katalog $nama: $harga. Katalog ini yang dipakai " +
            "penjawab WhatsApp dan bisa dikirim ke pelanggan."
    }

    private val KRAMA = mapOf(
        "saya" to "kula", "anda" to "panjenengan", "makan" to "nedha",
        "minum" to "ngunjuk", "pergi" to "tindak", "datang" to "rawuh",
        "tidur" to "sare", "bangun" to "wungu", "duduk" to "pinarak",
        "berdiri" to "jumeneng", "bicara" to "ngendika",
        "bertanya" to "nyuwun pirsa", "memberi" to "paring",
        "meminta" to "nyuwun", "melihat" to "mirsani",
        "mendengar" to "midhanget", "rumah" to "dalem",
        "nama" to "asma", "sudah" to "sampun", "belum" to "dereng",
        "mau" to "kersa", "bisa" to "saged", "terima kasih" to "matur nuwun",
        "maaf" to "nyuwun pangapunten", "silakan" to "sumangga",
        "bagaimana" to "kados pundi", "di mana" to "wonten pundi",
        "kapan" to "kapan", "berapa" to "pinten", "apa" to "punapa",
        "siapa" to "sinten", "ini" to "punika", "itu" to "punika",
        "dan" to "lan", "atau" to "utawi", "tidak" to "mboten",
        "ya" to "inggih", "baik" to "sae", "sakit" to "gerah",
        "sehat" to "saras", "kerja" to "nyambut damel",
        "uang" to "arta", "harga" to "regi", "hari" to "dinten",
        "malam" to "dalu", "pagi" to "enjing", "sore" to "sonten"
    )

    private fun terjemahKrama(kalimat: String): String {
        val isi = kalimat.lowercase()
            .substringAfter("krama").trim()
            .substringAfter("kromo").trim()
            .removePrefix("inggil").trim()
            .removePrefix("halus").trim()
            .removePrefix("kasar").trim()
            .removePrefix(":").trim()
        if (isi.isBlank()) {
            return "Sebutkan kalimatnya, contoh: terjemahkan ke krama " +
                "inggil saya mau makan."
        }
        var hasil = isi
        for ((indonesia, krama) in KRAMA.entries.sortedByDescending {
            it.key.length
        }) {
            hasil = hasil.replace(
                Regex("\\b" + Regex.escape(indonesia) + "\\b"), krama
            )
        }
        return "Krama inggilnya: " +
            hasil.replaceFirstChar { it.uppercase() } + ". " +
            "Kosakata krama PLA masih bertambah bersama data Nusantara."
    }

    private fun cadangkan(
        context: Context,
        prefs: android.content.SharedPreferences
    ): String {
        val isi = JSONObject()
        for (kunci in listOf(
            "pelanggan", "pengingat", "pesanan", "pembayaran",
            "ingatan_pengguna", "usaha_nama", "usaha_harga",
            "usaha_jam", "usaha_alamat"
        )) {
            prefs.getString(kunci, null)?.let { isi.put(kunci, it) }
        }
        val berkas = File(context.filesDir, "cadangan-pla.json")
        berkas.writeText(isi.toString())
        val sidik = MessageDigest.getInstance("SHA-256")
            .digest(isi.toString().toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
        return "Cadangan data PLA dibuat di ponsel ini, sidik " +
            "pemeriksaannya $sidik. Cadangan tidak dikirim ke server mana pun."
    }

    private fun cariBerkas(context: Context, kalimat: String): String {
        val kata = kalimat.lowercase()
            .substringAfter("cari berkas").trim()
            .substringAfter("cari lagu").trim()
        if (kata.isBlank()) return "Sebutkan nama berkas atau lagu yang dicari."
        val hasil = mutableListOf<String>()
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media.TITLE),
                MediaStore.Audio.Media.TITLE + " LIKE ?",
                arrayOf("%$kata%"), null
            )?.use { kursor ->
                while (kursor.moveToNext() && hasil.size < 10) {
                    hasil.add(kursor.getString(0))
                }
            }
        } catch (e: Exception) {
            return "Berkas belum bisa dicari, izin membaca audio belum diberikan."
        }
        return if (hasil.isEmpty()) {
            "Tidak ketemu berkas atau lagu bernama $kata di HP ini."
        } else {
            "Ketemu di HP ini: " + hasil.joinToString(", ") + "."
        }
    }

    /**
     * Menyalakan dan mematikan data seluler, Wi-Fi, dan Bluetooth,
     * menyesuaikan merek HP: Samsung, Xiaomi, Vivo, Oppo, Realme,
     * dan lain-lain (Lutfi, 18 Desember 2026). Android tidak
     * mengizinkan aplikasi biasa mengubahnya diam-diam, jadi PLA
     * membuka pengaturan cepat HP itu sendiri dan mengetuk ubinnya
     * lewat layanan aksesibilitas PLA; bila layanan belum aktif,
     * panel pengaturannya dibuka untuk diketuk pengguna.
     */
    private fun konektivitas(
        context: Context, target: String, teks: String
    ): String {
        val merek = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val nama = when (target) {
            "wifi" -> "Wi-Fi"
            "bluetooth" -> "Bluetooth"
            else -> "data seluler"
        }
        if (LayananAksesibilitasPla.ketukUbinPengaturanCepat(target)) {
            return "$nama diatur lewat pengaturan cepat HP $merek Anda."
        }
        val panel = when (target) {
            "wifi" -> android.provider.Settings.Panel.ACTION_WIFI
            "bluetooth" -> android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
            else -> android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS
        }
        return try {
            context.startActivity(
                Intent(panel).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            "Panel $nama HP $merek dibuka. Aktifkan Penulisan PLA di " +
                "aplikasi lain supaya berikutnya PLA yang mengetukkan " +
                "ubinnya sendiri."
        } catch (e: Exception) {
            "Panel $nama belum bisa dibuka di HP $merek ini."
        }
    }

    private fun senter(context: Context, teks: String): String {
        val nyala = !teks.contains("mati") && !teks.contains("padam")
        return try {
            val kamera = context.getSystemService(CameraManager::class.java)
            val id = kamera.cameraIdList.firstOrNull {
                kamera.getCameraCharacteristics(it).get(
                    android.hardware.camera2.CameraCharacteristics
                        .FLASH_INFO_AVAILABLE
                ) == true
            } ?: return "HP ini tidak punya lampu senter yang bisa diatur PLA."
            kamera.setTorchMode(id, nyala)
            if (nyala) "Senter dinyalakan." else "Senter dimatikan."
        } catch (e: Exception) {
            "Senter belum bisa diatur dari sini."
        }
    }

    private fun volume(context: Context, naik: Boolean): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE)
            as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (naik) AudioManager.ADJUST_RAISE
            else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return if (naik) "Volume dibesarkan." else "Volume dikecilkan."
    }

    private fun jadwalkanPengingat(context: Context, isi: String) {
        val pengelola = context.getSystemService(AlarmManager::class.java)
        val maksud = Intent(context, PengingatPla::class.java)
            .putExtra("isi", isi)
        val menunggu = PendingIntent.getBroadcast(
            context, isi.hashCode(), maksud,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            pengelola.set(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 3600_000, menunggu
            )
        } catch (e: Exception) {
            // Pengingat tetap tercatat dan bisa dibuka dari daftar.
        }
    }
}

/** Notifikasi pengingat PLA. */
class PengingatPla : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isi = intent.getStringExtra("isi") ?: return
        val pengelola = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            pengelola.createNotificationChannel(
                NotificationChannel(
                    "pengingat_pla", "Pengingat PLA",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val notifikasi = android.app.Notification.Builder(
            context, "pengingat_pla"
        )
            .setContentTitle("Pengingat PLA")
            .setContentText(isi)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()
        pengelola.notify(isi.hashCode(), notifikasi)
    }
}
