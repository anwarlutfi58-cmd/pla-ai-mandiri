package id.pla.aimandiri

import android.app.ActivityManager
import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Model PLA terpisah dari aplikasi (arah Bos, 23 Desember 2026):
 * aplikasi diinstal sekali, model diunduh di dalam aplikasi seperti
 * Gemini dan Meta. Unduhan bisa lanjut kalau putus, sidik jari
 * SHA-256 diperiksa sebelum dipakai, dan model lama tetap jalan
 * kalau unduhan gagal.
 */
object PengunduhModel {

    data class PaketModel(
        val nama: String,
        val versi: String,
        val tingkatan: String,
        val ukuranByte: Long,
        val alamat: String,
        val sidikJariSha256: String
    )

    /** Tingkatan yang cocok dengan RAM HP ini. */
    fun tingkatanCocok(context: Context): String {
        val manajer = context.getSystemService(Context.ACTIVITY_SERVICE)
            as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manajer.getMemoryInfo(info)
        val ramGb = info.totalMem / (1024L * 1024L * 1024L)
        return when {
            ramGb <= 4 -> "mini"
            ramGb <= 8 -> "menengah"
            else -> "besar"
        }
    }

    private fun folderModel(context: Context): File =
        File(context.filesDir, "model-pla").apply { mkdirs() }

    fun berkasModelAktif(context: Context): File? =
        File(folderModel(context), "model-aktif.pla")
            .takeIf { it.exists() && it.length() > 0 }

    private fun sidikJari(berkas: File): String {
        val pencerna = MessageDigest.getInstance("SHA-256")
        berkas.inputStream().use { masukan ->
            val penyangga = ByteArray(64 * 1024)
            while (true) {
                val terbaca = masukan.read(penyangga)
                if (terbaca < 0) break
                pencerna.update(penyangga, 0, terbaca)
            }
        }
        return pencerna.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Unduh paket model, lanjut dari posisi terakhir kalau putus.
     * persenDipanggil menerima 0 sampai 100 untuk diumumkan TalkBack.
     * Mengembalikan null bila berhasil, atau sebab gagalnya; model
     * lama tidak disentuh sebelum sidik jari cocok.
     */
    fun unduh(
        context: Context,
        paket: PaketModel,
        persenDipanggil: (Int) -> Unit
    ): String? {
        val sementara = File(folderModel(context), "model-unduhan.tmp")
        return try {
            val sudahAda = if (sementara.exists()) sementara.length() else 0L
            val sambungan = URL(paket.alamat).openConnection()
                as HttpURLConnection
            sambungan.connectTimeout = 30_000
            sambungan.readTimeout = 30_000
            if (sudahAda > 0) {
                sambungan.setRequestProperty("Range", "bytes=$sudahAda-")
            }
            sambungan.connect()
            val lanjut = sambungan.responseCode ==
                HttpURLConnection.HTTP_PARTIAL
            val total = if (paket.ukuranByte > 0) paket.ukuranByte
                else sudahAda + sambungan.contentLengthLong
            sambungan.inputStream.use { masukan ->
                java.io.FileOutputStream(sementara, lanjut).use { keluaran ->
                    val penyangga = ByteArray(64 * 1024)
                    var diterima = if (lanjut) sudahAda else 0L
                    while (true) {
                        val terbaca = masukan.read(penyangga)
                        if (terbaca < 0) break
                        keluaran.write(penyangga, 0, terbaca)
                        diterima += terbaca
                        if (total > 0) {
                            persenDipanggil(
                                ((diterima * 100) / total).toInt()
                                    .coerceIn(0, 100)
                            )
                        }
                    }
                }
            }
            if (!sidikJari(sementara).equals(
                    paket.sidikJariSha256, ignoreCase = true
                )
            ) {
                sementara.delete()
                return "Sidik jari model tidak cocok, model lama tetap dipakai."
            }
            val aktif = File(folderModel(context), "model-aktif.pla")
            val cadangan = File(folderModel(context), "model-lama.pla")
            if (aktif.exists()) {
                cadangan.delete()
                aktif.renameTo(cadangan)
            }
            if (!sementara.renameTo(aktif)) {
                if (cadangan.exists()) cadangan.renameTo(aktif)
                return "Model baru belum bisa dipasang, model lama tetap dipakai."
            }
            persenDipanggil(100)
            null
        } catch (e: Exception) {
            "Unduhan model putus dan bisa dilanjutkan nanti. " +
                "Model lama tetap dipakai."
        }
    }
}
