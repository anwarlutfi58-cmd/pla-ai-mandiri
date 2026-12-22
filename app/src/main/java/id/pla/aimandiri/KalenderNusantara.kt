package id.pla.aimandiri

import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Kalender Nusantara (Lutfi, 18 Desember 2026): PLA wajib tahu jam,
 * tanggal, tahun Masehi, tahun Hijriah, tahun Jawa, bulan Jawa, dan
 * tanggal Jawa, semuanya tentang Nusantara. Dihitung alat khusus di
 * latar belakang dari tanggal HP, bukan disiapkan soal satu-satu.
 */
object KalenderNusantara {

    private val HARI = listOf(
        "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
    )
    private val BULAN_MASEHI = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
        "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val BULAN_HIJRIAH = listOf(
        "Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal",
        "Jumadilakhir", "Rajab", "Syaban", "Ramadan", "Syawal",
        "Zulkaidah", "Zulhijah"
    )
    private val BULAN_JAWA = listOf(
        "Suro" to 30, "Sapar" to 29, "Mulud" to 30, "Bakda Mulud" to 29,
        "Jumadilawal" to 30, "Jumadilakir" to 29, "Rejeb" to 30,
        "Ruwah" to 29, "Poso" to 30, "Sawal" to 29, "Sela" to 30,
        "Besar" to 29
    )
    private val TAHUN_WINDU = listOf(
        "Alip", "Ehe", "Jimawal", "Je", "Dal", "Be", "Wawu", "Jimakir"
    )
    private val PASARAN = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

    // Jangkar terverifikasi: 8 Juli 2024 = 1 Suro 1958 tahun Je.
    private val JANGKAR_JAWA: LocalDate = LocalDate.of(2024, 7, 8)
    private const val TAHUN_JANGKAR = 1958
    // Jangkar pasaran: 17 Agustus 1945 hari Jumat Legi.
    private val JANGKAR_PASARAN: LocalDate = LocalDate.of(1945, 8, 17)

    data class TanggalJawa(
        val tanggal: Int,
        val bulan: String,
        val tahun: Int,
        val namaTahun: String
    )

    fun tanggalJawa(hariIni: LocalDate): TanggalJawa {
        var sisa = hariIni.toEpochDay() - JANGKAR_JAWA.toEpochDay()
        var tahun = TAHUN_JANGKAR
        while (true) {
            val panjang = if (kabisaJawa(tahun)) 355 else 354
            if (sisa < panjang) break
            sisa -= panjang
            tahun++
        }
        while (sisa < 0) {
            tahun--
            sisa += if (kabisaJawa(tahun)) 355 else 354
        }
        for ((nama, panjangBulan) in BULAN_JAWA) {
            var panjang = panjangBulan
            if (nama == "Besar" && kabisaJawa(tahun)) panjang++
            if (sisa < panjang) {
                return TanggalJawa(
                    (sisa + 1).toInt(), nama, tahun,
                    TAHUN_WINDU[((tahun - 1555) % 8 + 8) % 8]
                )
            }
            sisa -= panjang
        }
        return TanggalJawa(1, "Suro", tahun + 1, TAHUN_WINDU[0])
    }

    private fun kabisaJawa(tahun: Int): Boolean =
        TAHUN_WINDU[((tahun - 1555) % 8 + 8) % 8] in
            listOf("Ehe", "Dal", "Jimakir")

    fun pasaran(hariIni: LocalDate): String {
        val selisih = hariIni.toEpochDay() - JANGKAR_PASARAN.toEpochDay()
        return PASARAN[((selisih % 5) + 5).toInt() % 5]
    }

    fun hari(hariIni: LocalDate): String = HARI[hariIni.dayOfWeek.value - 1]

    fun masehi(hariIni: LocalDate): String =
        "${hariIni.dayOfMonth} ${BULAN_MASEHI[hariIni.monthValue - 1]} " +
            "${hariIni.year}"

    fun hijriah(hariIni: LocalDate): String {
        val h = HijrahDate.from(hariIni)
        val bulan = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
        val tanggal = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val tahun = h.get(java.time.temporal.ChronoField.YEAR)
        return "$tanggal ${BULAN_HIJRIAH[bulan - 1]} $tahun Hijriah"
    }

    fun jawa(hariIni: LocalDate): String {
        val j = tanggalJawa(hariIni)
        return "${j.tanggal} ${j.bulan} ${j.tahun} tahun ${j.namaTahun}"
    }

    fun weton(hariIni: LocalDate): String = "${hari(hariIni)} ${pasaran(hariIni)}"

    fun jam(sekarang: LocalTime): String =
        sekarang.format(DateTimeFormatter.ofPattern("HH.mm", Locale("id", "ID")))

    /** Jawaban kalender lengkap untuk pertanyaan waktu dan tanggal. */
    fun jawab(teks: String): String? {
        val hariIni = LocalDate.now()
        val sekarang = LocalTime.now()
        val tanyaWaktu = listOf(
            "jam berapa", "tanggal berapa", "hari apa", "tahun berapa",
            "hijriah", "jawa", "weton", "pasaran", "masehi", "kalender"
        ).any { teks.contains(it) }
        if (!tanyaWaktu) return null
        return when {
            teks.contains("weton") || teks.contains("pasaran") ->
                "Hari ini wetonnya ${weton(hariIni)}. Tanggal Jawanya " +
                    "${jawa(hariIni)}, Masehinya ${masehi(hariIni)}, " +
                    "Hijriahnya ${hijriah(hariIni)}."
            teks.contains("hijriah") ->
                "Hari ini ${hijriah(hariIni)}. Masehinya " +
                    "${masehi(hariIni)}, Jawanya ${jawa(hariIni)}, " +
                    "wetonnya ${weton(hariIni)}."
            teks.contains("jawa") ->
                "Hari ini tanggal Jawa ${jawa(hariIni)}, wetonnya " +
                    "${weton(hariIni)}. Masehinya ${masehi(hariIni)}, " +
                    "Hijriahnya ${hijriah(hariIni)}."
            teks.contains("jam") && !teks.contains("tanggal") ->
                "Sekarang jam ${jam(sekarang)}."
            else ->
                "Hari ini ${hari(hariIni)}, jam ${jam(sekarang)}. " +
                    "Tanggal Masehi ${masehi(hariIni)}, Hijriah " +
                    "${hijriah(hariIni)}, Jawa ${jawa(hariIni)}, " +
                    "weton ${weton(hariIni)}."
        }
    }
}
