package id.pla.aimandiri

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

/**
 * Mesin jawab PLA v1: menjawab pertanyaan Bahasa Indonesia di ponsel,
 * tanpa internet. Kategori: hitungan, persen, kuadrat/akar, konversi
 * satuan, angka ke kata, kalender, ibukota provinsi/negara, fakta umum,
 * sinonim, dan antonim. Pengetahuan dimuat dari assets/pengetahuan.json
 * yang dibuat model/buat_bank_soal.py, sumber yang sama dengan bank soal
 * uji, supaya angka kemampuan terverifikasi oleh uji unit.
 */
class MesinJawab(pengetahuanJson: String) {
    private val provinsi: Map<String, String>
    private val negara: Map<String, String>
    private val fakta: List<Pair<String, String>>
    private val sinonim: Map<String, String>
    private val antonim: Map<String, String>

    init {
        val root = JSONObject(pengetahuanJson)
        fun peta(nama: String): Map<String, String> {
            val o = root.getJSONObject(nama)
            return o.keys().asSequence().associateWith { o.getString(it) }
        }
        provinsi = peta("provinsi")
        negara = peta("negara")
        sinonim = peta("sinonim")
        antonim = peta("antonim")
        val arr = root.getJSONArray("fakta")
        fakta = List(arr.length()) {
            val o = arr.getJSONObject(it)
            normalisasi(o.getString("tanya")) to o.getString("jawab")
        }
    }

    /** Mengembalikan jawaban, atau null bila pertanyaan belum bisa dijawab. */
    fun jawab(pertanyaan: String): String? {
        val teks = normalisasi(pertanyaan)
        if (teks.isBlank()) return null
        return jawabPersen(teks)
            ?: jawabAkarKuadrat(teks)
            ?: jawabAngkaKeKata(teks)
            ?: jawabKonversi(teks)
            ?: jawabHitungan(teks)
            ?: jawabKalender(teks)
            ?: jawabIbukota(teks)
            ?: jawabSinonimAntonim(teks)
            ?: jawabFakta(teks)
    }

    private fun jawabPersen(teks: String): String? {
        val m = Regex("""(\d+(?:[.,]\d+)?) persen dari (\d+(?:[.,]\d+)?)""").find(teks)
            ?: return null
        val p = angka(m.groupValues[1]); val dasar = angka(m.groupValues[2])
        return "${formatId(p)} persen dari ${formatId(dasar)} = ${formatId(p * dasar / 100)}."
    }

    private fun jawabAkarKuadrat(teks: String): String? {
        Regex("""akar (?:kuadrat )?dari (\d+)""").find(teks)?.let { m ->
            val n = m.groupValues[1].toDouble()
            return "Akar kuadrat dari ${formatId(n)} = ${formatId(sqrt(n))}."
        }
        Regex("""(?:kuadrat dari )?(\d+) kuadrat""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            return "${formatId(n.toDouble())} kuadrat = ${formatId((n * n).toDouble())}."
        }
        Regex("""kuadrat dari (\d+)""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            return "${formatId(n.toDouble())} kuadrat = ${formatId((n * n).toDouble())}."
        }
        return null
    }

    private fun jawabAngkaKeKata(teks: String): String? {
        if (!teks.contains("dengan huruf") && !teks.contains("tulis angka")) return null
        val n = Regex("""\d+""").find(teks)?.value?.toLongOrNull() ?: return null
        if (n > 999_999_999) return null
        return "Angka ${formatId(n.toDouble())} ditulis: ${angkaKeKata(n)}."
    }

    private fun jawabKonversi(teks: String): String? {
        val m = Regex("""(\d+(?:[.,]\d+)?) ([a-z]+) berapa ([a-z]+)""").find(teks)
            ?: return null
        val nilai = angka(m.groupValues[1])
        val dari = SATUAN[m.groupValues[2]] ?: return null
        val ke = SATUAN[m.groupValues[3]] ?: return null
        if (dari.first != ke.first) return null
        val hasil = nilai * dari.second / ke.second
        return "${formatId(nilai)} ${m.groupValues[2]} = ${formatId(hasil)} ${m.groupValues[3]}."
    }

    private fun jawabHitungan(teks: String): String? {
        val m = Regex(
            """(\d+(?:[.,]\d+)?) (ditambah|tambah|plus|\+|dikurang|kurang|minus|-|dikali|kali|x|\*|dibagi|bagi|:|/|÷) (\d+(?:[.,]\d+)?)"""
        ).find(teks) ?: return null
        val a = angka(m.groupValues[1]); val b = angka(m.groupValues[3])
        val (simbol, hasil) = when (m.groupValues[2]) {
            "ditambah", "tambah", "plus", "+" -> "+" to a + b
            "dikurang", "kurang", "minus", "-" -> "-" to a - b
            "dikali", "kali", "x", "*" -> "x" to a * b
            else -> {
                if (b == 0.0) return "Tidak bisa dibagi nol."
                ":" to a / b
            }
        }
        return "${formatId(a)} $simbol ${formatId(b)} = ${formatId(hasil)}."
    }

    private fun jawabKalender(teks: String): String? {
        Regex("""bulan ke (\d+)""").find(teks)?.let { m ->
            val i = m.groupValues[1].toIntOrNull()
            if (i != null && i in 1..12) return "Bulan ke-$i adalah ${BULAN[i - 1]}."
        }
        for ((i, bulan) in BULAN.withIndex()) {
            val b = bulan.lowercase()
            when {
                teks.contains("bulan $b bulan ke berapa") ->
                    return "Bulan $bulan adalah bulan ke-${i + 1}."
                teks.contains("hari dalam bulan $b") -> {
                    val ekstra = if (b == "februari") ", dan 29 hari pada tahun kabisat" else ""
                    return "Bulan $bulan mempunyai ${HARI_BULAN[i]} hari$ekstra."
                }
                teks.contains("setelah bulan $b") ->
                    return "Setelah bulan $bulan adalah bulan ${BULAN[(i + 1) % 12]}."
                teks.contains("sebelum bulan $b") ->
                    return "Sebelum bulan $bulan adalah bulan ${BULAN[(i + 11) % 12]}."
            }
        }
        Regex("""hari ke (\d+) dalam seminggu""").find(teks)?.let { m ->
            val i = m.groupValues[1].toIntOrNull()
            if (i != null && i in 1..7) return "Hari ke-$i dalam seminggu adalah ${HARI[i - 1]}."
        }
        for ((i, hari) in HARI.withIndex()) {
            val h = hari.lowercase()
            when {
                teks.contains("dua hari setelah hari $h") ->
                    return "Dua hari setelah hari $hari adalah hari ${HARI[(i + 2) % 7]}."
                teks.contains("tiga hari sebelum hari $h") ->
                    return "Tiga hari sebelum hari $hari adalah hari ${HARI[(i + 4) % 7]}."
                teks.contains("setelah hari $h") ->
                    return "Setelah hari $hari adalah hari ${HARI[(i + 1) % 7]}."
                teks.contains("sebelum hari $h") ->
                    return "Sebelum hari $hari adalah hari ${HARI[(i + 6) % 7]}."
            }
        }
        return null
    }

    private fun jawabIbukota(teks: String): String? {
        if (!teks.contains("ibukota")) return null
        // Nama terpanjang dulu supaya "papua barat daya" tidak tertangkap "papua".
        for ((nama, ibukota) in provinsi.entries.sortedByDescending { it.key.length }) {
            if (teks.contains(nama)) {
                return "Ibukota provinsi ${nama.replaceFirstChar { it.uppercase() }} adalah $ibukota."
            }
        }
        for ((nama, ibukota) in negara.entries.sortedByDescending { it.key.length }) {
            if (teks.contains(nama)) {
                return "Ibukota negara ${nama.replaceFirstChar { it.uppercase() }} adalah $ibukota."
            }
        }
        return null
    }

    private fun jawabSinonimAntonim(teks: String): String? {
        val kataSinonim = Regex("""(?:sinonim|persamaan) kata ([a-z ]+?)(?: apa)?$""")
            .find(teks)?.groupValues?.get(1)?.trim()
        if (kataSinonim != null) {
            sinonim[kataSinonim]?.let { return "Sinonim kata $kataSinonim adalah $it." }
        }
        val kataAntonim = Regex("""(?:antonim|lawan) kata ([a-z ]+?)(?: apa)?$""")
            .find(teks)?.groupValues?.get(1)?.trim()
        if (kataAntonim != null) {
            antonim[kataAntonim]?.let { return "Antonim kata $kataAntonim adalah $it." }
        }
        return null
    }

    private fun jawabFakta(teks: String): String? {
        for ((tanya, jawab) in fakta) if (teks == tanya) return jawab
        // Pencocokan longgar: pertanyaan pengguna memuat pertanyaan fakta,
        // atau sebaliknya, dengan kata kunci yang cukup panjang.
        var terbaik: String? = null
        var skorTerbaik = 0
        val kataTeks = teks.split(" ").toSet()
        for ((tanya, jawab) in fakta) {
            val kataFakta = tanya.split(" ").filter { it.length > 2 }
            if (kataFakta.isEmpty()) continue
            val cocok = kataFakta.count { it in kataTeks }
            if (cocok == kataFakta.size && cocok > skorTerbaik) {
                skorTerbaik = cocok; terbaik = jawab
            }
        }
        return terbaik
    }

    companion object {
        private val BULAN = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
            "Agustus", "September", "Oktober", "November", "Desember"
        )
        private val HARI_BULAN = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        private val HARI = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
        private val SATUAN = mapOf(
            "kilometer" to ("panjang" to 1000.0), "meter" to ("panjang" to 1.0),
            "sentimeter" to ("panjang" to 0.01), "milimeter" to ("panjang" to 0.001),
            "km" to ("panjang" to 1000.0), "cm" to ("panjang" to 0.01),
            "mm" to ("panjang" to 0.001),
            "kilogram" to ("berat" to 1000.0), "gram" to ("berat" to 1.0),
            "miligram" to ("berat" to 0.001), "ton" to ("berat" to 1_000_000.0),
            "kuintal" to ("berat" to 100_000.0), "kg" to ("berat" to 1000.0),
            "mg" to ("berat" to 0.001),
            "hari" to ("waktu" to 86400.0), "jam" to ("waktu" to 3600.0),
            "menit" to ("waktu" to 60.0), "detik" to ("waktu" to 1.0),
            "liter" to ("volume" to 1000.0), "mililiter" to ("volume" to 1.0),
            "ml" to ("volume" to 1.0)
        )
        private val SATUAN_KATA = listOf(
            "nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh",
            "delapan", "sembilan", "sepuluh", "sebelas"
        )

        fun normalisasi(teks: String): String =
            teks.lowercase()
                .replace(Regex("""[?!;]"""), " ")
                .replace(Regex("""\.(?!\d)|(?<!\d)\."""), " ")
                .replace(Regex(""",(?!\d)|(?<!\d),"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()

        private fun angka(teks: String): Double = teks.replace(",", ".").toDouble()

        /** Format angka Indonesia: ribuan titik, desimal koma. */
        fun formatId(nilai: Double): String {
            if (abs(nilai - round(nilai)) < 1e-9) {
                val bulat = round(nilai).toLong()
                val negatif = bulat < 0
                val digit = abs(bulat).toString()
                val berkelompok = digit.reversed().chunked(3).joinToString(".").reversed()
                return if (negatif) "-$berkelompok" else berkelompok
            }
            var teks = String.format(java.util.Locale.US, "%,.4f", nilai)
                .trimEnd('0').trimEnd('.')
            val bagian = teks.split(".")
            val depan = bagian[0].replace(",", ".")
            return if (bagian.size > 1) "$depan,${bagian[1]}" else depan
        }

        fun angkaKeKata(n: Long): String = when {
            n < 12 -> SATUAN_KATA[n.toInt()]
            n < 20 -> angkaKeKata(n - 10) + " belas"
            n < 100 -> angkaKeKata(n / 10) + " puluh" +
                if (n % 10 == 0L) "" else " " + angkaKeKata(n % 10)
            n < 200 -> "seratus" + if (n == 100L) "" else " " + angkaKeKata(n - 100)
            n < 1000 -> angkaKeKata(n / 100) + " ratus" +
                if (n % 100 == 0L) "" else " " + angkaKeKata(n % 100)
            n < 2000 -> "seribu" + if (n == 1000L) "" else " " + angkaKeKata(n - 1000)
            n < 1_000_000 -> angkaKeKata(n / 1000) + " ribu" +
                if (n % 1000 == 0L) "" else " " + angkaKeKata(n % 1000)
            else -> angkaKeKata(n / 1_000_000) + " juta" +
                if (n % 1_000_000 == 0L) "" else " " + angkaKeKata(n % 1_000_000)
        }
    }
}
