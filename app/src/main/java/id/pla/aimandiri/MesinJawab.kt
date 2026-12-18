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
        return AlatKarya.jawab(teks)
            ?: jawabKalenderNusantara(teks)
            ?: jawabLingkaranSudut(teks)
            ?: jawabPersamaanJarak(teks)
            ?: KalenderNusantara.jawab(teks)
            ?: jawabGeometriLanjutan(teks)
            ?: jawabPecahanLanjutan(teks)
            ?: jawabBerpangkatKelipatan(teks)
            ?: jawabStatistika(teks)
            ?: jawabSatuanJumlah(teks)
            ?: jawabWaktuTanggalHitungan(teks)
            ?: jawabBelanjaUang(teks)
            ?: jawabPerbandinganSkala(teks)
            ?: jawabPolaBilangan(teks)
            ?: jawabKonversiLuasVolumeData(teks)
            ?: jawabPecahan(teks)
            ?: jawabGeometri(teks)
            ?: jawabRomawi(teks)
            ?: jawabSuhu(teks)
            ?: jawabBilanganIstimewa(teks)
            ?: jawabPersen(teks)
            ?: jawabAkarKuadrat(teks)
            ?: jawabAngkaKeKata(teks)
            ?: jawabKonversi(teks)
            ?: jawabHitungan(teks)
            ?: jawabKalender(teks)
            ?: jawabIbukota(teks)
            ?: jawabSinonimAntonim(teks)
            ?: jawabFakta(teks)
    }


    // Kelompok kalender-nusantara (19 Desember 2026): urutan bulan
    // Hijriah dan Jawa, pasaran, neptu weton, dan tahun windu. Tanggal
    // hari ini tetap dijawab KalenderNusantara sesudah fungsi ini.
    private fun jawabKalenderNusantara(teks: String): String? {
        val bulanHijriah = listOf(
            "Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal",
            "Jumadilakhir", "Rajab", "Syaban", "Ramadan", "Syawal",
            "Zulkaidah", "Zulhijah"
        )
        val bulanJawa = listOf(
            "Suro", "Sapar", "Mulud", "Bakda Mulud", "Jumadilawal",
            "Jumadilakir", "Rejeb", "Ruwah", "Poso", "Sawal", "Sela", "Besar"
        )
        val pasaran = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")
        val windu = listOf(
            "Alip", "Ehe", "Jimawal", "Je", "Dal", "Be", "Wawu", "Jimakir"
        )
        val neptuHari = mapOf(
            "senin" to 4, "selasa" to 3, "rabu" to 7, "kamis" to 8,
            "jumat" to 6, "sabtu" to 9, "minggu" to 5
        )
        val neptuPasaran = mapOf(
            "legi" to 5, "pahing" to 9, "pon" to 7, "wage" to 4, "kliwon" to 8
        )
        Regex("""neptu weton (senin|selasa|rabu|kamis|jumat|sabtu|minggu) """ +
            """(legi|pahing|pon|wage|kliwon)""").find(teks)?.let { m ->
            val jumlah = neptuHari.getValue(m.groupValues[1]) +
                neptuPasaran.getValue(m.groupValues[2])
            return "Neptu weton ${m.groupValues[1]} ${m.groupValues[2]} = $jumlah."
        }
        Regex("""bulan hijriah ke (\d+)""").find(teks)?.let { m ->
            val i = m.groupValues[1].toIntOrNull()
            if (i != null && i in 1..12) {
                return "Bulan Hijriah ke-$i adalah ${bulanHijriah[i - 1]}."
            }
        }
        Regex("""bulan jawa ke (\d+)""").find(teks)?.let { m ->
            val i = m.groupValues[1].toIntOrNull()
            if (i != null && i in 1..12) {
                return "Bulan Jawa ke-$i adalah ${bulanJawa[i - 1]}."
            }
        }
        Regex("""tahun windu ke (\d+)""").find(teks)?.let { m ->
            val i = m.groupValues[1].toIntOrNull()
            if (i != null && i in 1..8) {
                return "Tahun windu ke-$i adalah ${windu[i - 1]}."
            }
        }
        for ((i, nama) in bulanHijriah.withIndex()) {
            val b = nama.lowercase()
            when {
                teks.contains("bulan hijriah $b bulan ke berapa") ->
                    return "Bulan Hijriah $nama adalah bulan ke-${i + 1}."
                teks.contains("setelah bulan hijriah $b") ->
                    return "Setelah bulan Hijriah $nama adalah bulan " +
                        "${bulanHijriah[(i + 1) % 12]}."
                teks.contains("sebelum bulan hijriah $b") ->
                    return "Sebelum bulan Hijriah $nama adalah bulan " +
                        "${bulanHijriah[(i + 11) % 12]}."
            }
        }
        for ((i, nama) in bulanJawa.withIndex()) {
            val b = nama.lowercase()
            when {
                teks.contains("bulan jawa $b bulan ke berapa") ->
                    return "Bulan Jawa $nama adalah bulan ke-${i + 1}."
                teks.contains("setelah bulan jawa $b") ->
                    return "Setelah bulan Jawa $nama adalah bulan " +
                        "${bulanJawa[(i + 1) % 12]}."
                teks.contains("sebelum bulan jawa $b") ->
                    return "Sebelum bulan Jawa $nama adalah bulan " +
                        "${bulanJawa[(i + 11) % 12]}."
            }
        }
        for ((i, nama) in pasaran.withIndex()) {
            val b = nama.lowercase()
            when {
                teks.contains("pasaran setelah $b") ->
                    return "Pasaran setelah $nama adalah ${pasaran[(i + 1) % 5]}."
                teks.contains("pasaran sebelum $b") ->
                    return "Pasaran sebelum $nama adalah ${pasaran[(i + 4) % 5]}."
                teks.contains("neptu pasaran $b") ->
                    return "Neptu pasaran $nama = ${neptuPasaran.getValue(b)}."
            }
        }
        for ((nama, nilai) in neptuHari) {
            if (teks.contains("neptu hari $nama")) {
                return "Neptu hari $nama = $nilai."
            }
        }
        for ((i, nama) in windu.withIndex()) {
            val b = nama.lowercase()
            when {
                teks.contains("tahun windu setelah $b") ->
                    return "Tahun windu setelah $nama adalah ${windu[(i + 1) % 8]}."
                teks.contains("tahun windu sebelum $b") ->
                    return "Tahun windu sebelum $nama adalah ${windu[(i + 7) % 8]}."
            }
        }
        return null
    }

    // Kelompok lingkaran-dan-sudut (19 Desember 2026): pi memakai 3,14
    // seperti pelajaran sekolah, pola berlaku untuk jari-jari berapa pun.
    private fun jawabLingkaranSudut(teks: String): String? {
        Regex("""luas lingkaran jari jari (\d+) cm""").find(teks)?.let { m ->
            val r = m.groupValues[1].toDouble()
            return "Luas lingkaran = ${formatId(3.14 * r * r)} cm persegi."
        }
        Regex("""keliling lingkaran jari jari (\d+) cm""").find(teks)?.let { m ->
            val r = m.groupValues[1].toDouble()
            return "Keliling lingkaran = ${formatId(2 * 3.14 * r)} cm."
        }
        Regex("""segitiga sudutnya (\d+) derajat dan (\d+) derajat """ +
            """sudut ketiga""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong()
            val b = m.groupValues[2].toLong()
            val ketiga = 180 - a - b
            if (ketiga <= 0) {
                return "Dua sudut itu jumlahnya sudah 180 derajat atau " +
                    "lebih, jadi bukan segitiga."
            }
            return "Sudut ketiga segitiga = $ketiga derajat."
        }
        return null
    }

    // Kelompok persamaan-dan-jarak (19 Desember 2026): persamaan linear
    // sederhana, jarak dan waktu tempuh, serta tahun kabisat.
    private fun jawabPersamaanJarak(teks: String): String? {
        Regex("""x ditambah (\d+) sama dengan (\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong()
            val b = m.groupValues[2].toLong()
            return "x = ${formatId((b - a).toDouble())}."
        }
        Regex("""x dikurang (\d+) sama dengan (\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong()
            val b = m.groupValues[2].toLong()
            return "x = ${formatId((b + a).toDouble())}."
        }
        Regex("""(\d+) dikali x sama dengan (\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toDouble()
            val b = m.groupValues[2].toDouble()
            if (a == 0.0) return "Persamaan itu tidak bisa dibagi nol."
            return "x = ${formatId(b / a)}."
        }
        Regex("""kecepatan (\d+) km per jam selama (\d+) jam""")
            .find(teks)?.let { m ->
                val v = m.groupValues[1].toLong()
                val t = m.groupValues[2].toLong()
                return "Jarak tempuh = ${formatId((v * t).toDouble())} km."
            }
        Regex("""jarak (\d+) km kecepatan (\d+) km per jam""")
            .find(teks)?.let { m ->
                val jarak = m.groupValues[1].toDouble()
                val v = m.groupValues[2].toDouble()
                if (v == 0.0) return "Kecepatan tidak boleh nol."
                return "Waktu tempuh = ${formatId(jarak / v)} jam."
            }
        Regex("""apakah tahun (\d+) tahun kabisat""").find(teks)?.let { m ->
            val tahun = m.groupValues[1].toLong()
            val kabisat = tahun % 4L == 0L &&
                (tahun % 100L != 0L || tahun % 400L == 0L)
            return if (kabisat) "Tahun $tahun adalah tahun kabisat."
            else "Tahun $tahun bukan tahun kabisat."
        }
        return null
    }

    // Kelompok geometri-lanjutan-dan-bangun-ruang.
    private fun jawabGeometriLanjutan(teks: String): String? {
        Regex("""luas jajar genjang alas (\d+) cm tinggi (\d+) cm""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong(); val t = m.groupValues[2].toLong()
            return "Luas jajar genjang = ${formatId((a * t).toDouble())} cm persegi."
        }
        Regex("""luas trapesium sisi sejajar (\d+) cm dan (\d+) cm tinggi (\d+) cm""")
            .find(teks)?.let { m ->
                val a = m.groupValues[1].toDouble(); val b = m.groupValues[2].toDouble()
                val t = m.groupValues[3].toDouble()
                return "Luas trapesium = ${formatId((a + b) * t / 2)} cm persegi."
            }
        Regex("""keliling segitiga sisi (\d+) cm (\d+) cm dan (\d+) cm""").find(teks)?.let { m ->
            val jumlah = (1..3).sumOf { m.groupValues[it].toLong() }
            return "Keliling segitiga = ${formatId(jumlah.toDouble())} cm."
        }
        Regex("""volume kubus rusuk (\d+) cm""").find(teks)?.let { m ->
            val r = m.groupValues[1].toLong()
            return "Volume kubus = ${formatId((r * r * r).toDouble())} cm kubik."
        }
        Regex("""volume balok panjang (\d+) cm lebar (\d+) cm tinggi (\d+) cm""")
            .find(teks)?.let { m ->
                val hasil = (1..3).fold(1L) { acc, i -> acc * m.groupValues[i].toLong() }
                return "Volume balok = ${formatId(hasil.toDouble())} cm kubik."
            }
        return null
    }

    // Kelompok pecahan-lanjutan: kali, bagi, dan pecahan ke persen.
    private fun jawabPecahanLanjutan(teks: String): String? {
        Regex("""(\d+)/(\d+) (dikali|dibagi) (\d+)/(\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong(); val b = m.groupValues[2].toLong()
            val c = m.groupValues[4].toLong(); val d = m.groupValues[5].toLong()
            if (b == 0L || d == 0L || (m.groupValues[3] == "dibagi" && c == 0L))
                return "Pecahan tidak boleh berpenyebut nol dan tidak bisa dibagi nol."
            val kali = m.groupValues[3] == "dikali"
            val pembilang = if (kali) a * c else a * d
            val penyebut = if (kali) b * d else b * c
            val bagi = fpb(pembilang, penyebut)
            val p = pembilang / bagi; val q = penyebut / bagi
            val hasil = if (q == 1L) "$p" else "$p/$q"
            return "$a/$b ${if (kali) "x" else ":"} $c/$d = $hasil."
        }
        Regex("""pecahan (\d+)/(\d+) dalam persen""").find(teks)?.let { m ->
            val a = m.groupValues[1].toDouble(); val b = m.groupValues[2].toDouble()
            if (b == 0.0) return "Penyebut pecahan tidak boleh nol."
            return "Pecahan ${m.groupValues[1]}/${m.groupValues[2]} dalam persen = " +
                "${formatId(a * 100 / b)} persen."
        }
        return null
    }

    // Kelompok bilangan-berpangkat-dan-kelipatan.
    private fun jawabBerpangkatKelipatan(teks: String): String? {
        Regex("""(\d+) pangkat tiga""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            return "${formatId(n.toDouble())} pangkat tiga = " +
                "${formatId((n * n * n).toDouble())}."
        }
        Regex("""fpb dari (\d+) dan (\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong(); val b = m.groupValues[2].toLong()
            return "FPB dari ${formatId(a.toDouble())} dan ${formatId(b.toDouble())} " +
                "= ${formatId(fpb(a, b).toDouble())}."
        }
        Regex("""kpk dari (\d+) dan (\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong(); val b = m.groupValues[2].toLong()
            return "KPK dari ${formatId(a.toDouble())} dan ${formatId(b.toDouble())} " +
                "= ${formatId((a / fpb(a, b) * b).toDouble())}."
        }
        Regex("""kelipatan ke (\d+) dari (\d+)""").find(teks)?.let { m ->
            val ke = m.groupValues[1].toLong(); val n = m.groupValues[2].toLong()
            return "Kelipatan ke-$ke dari ${formatId(n.toDouble())} = " +
                "${formatId((ke * n).toDouble())}."
        }
        return null
    }

    // Kelompok statistika-dasar: rata-rata, median, jangkauan.
    private fun jawabStatistika(teks: String): String? {
        val pola = Regex("""(rata rata|median|jangkauan) bilangan ([\d ]+) berapa""")
        val m = pola.find(teks) ?: return null
        val data = m.groupValues[2].trim().split(" ").mapNotNull { it.toLongOrNull() }
        if (data.isEmpty()) return null
        return when (m.groupValues[1]) {
            "rata rata" -> "Rata-rata bilangan itu = " +
                "${formatId(data.sum().toDouble() / data.size)}."
            "median" -> {
                val urut = data.sorted()
                val tengah = if (urut.size % 2 == 1) urut[urut.size / 2].toDouble()
                    else (urut[urut.size / 2 - 1] + urut[urut.size / 2]) / 2.0
                "Median bilangan itu = ${formatId(tengah)}."
            }
            else -> "Jangkauan bilangan itu = " +
                "${formatId((data.maxOrNull()!! - data.minOrNull()!!).toDouble())}."
        }
    }

    // Kelompok satuan-jumlah: lusin, kodi, gros, rim.
    private fun jawabSatuanJumlah(teks: String): String? {
        val faktor = mapOf(
            ("lusin" to "buah") to 12L, ("kodi" to "buah") to 20L,
            ("gros" to "buah") to 144L, ("rim" to "lembar") to 500L
        )
        val m = Regex("""(\d+) (lusin|kodi|gros|rim) berapa (buah|lembar)""")
            .find(teks) ?: return null
        val pengali = faktor[m.groupValues[2] to m.groupValues[3]] ?: return null
        val n = m.groupValues[1].toLong()
        return "${formatId(n.toDouble())} ${m.groupValues[2]} = " +
            "${formatId((n * pengali).toDouble())} ${m.groupValues[3]}."
    }


    // Kelompok waktu-dan-tanggal-hitungan.
    private fun jawabWaktuTanggalHitungan(teks: String): String? {
        val pola = listOf(
            Triple(Regex("""berapa menit dalam (\d+) jam"""), 60L, "menit"),
            Triple(Regex("""berapa detik dalam (\d+) menit"""), 60L, "detik"),
            Triple(Regex("""berapa jam dalam (\d+) hari"""), 24L, "jam"),
            Triple(Regex("""berapa hari dalam (\d+) minggu"""), 7L, "hari"),
            Triple(Regex("""berapa bulan dalam (\d+) tahun"""), 12L, "bulan")
        )
        for ((regex, faktor, satuan) in pola) {
            regex.find(teks)?.let { m ->
                val n = m.groupValues[1].toLong()
                return "${formatId(n.toDouble())} dikali $faktor = " +
                    "${formatId((n * faktor).toDouble())} $satuan."
            }
        }
        Regex("""hari (senin|selasa|rabu|kamis|jumat|sabtu|minggu) ditambah (\d+) hari""")
            .find(teks)?.let { m ->
                val i = HARI.indexOfFirst { it.lowercase() == m.groupValues[1] }
                val n = m.groupValues[2].toLong()
                val hasil = HARI[((i + n) % 7).toInt()]
                return "Hari ${HARI[i]} ditambah ${formatId(n.toDouble())} hari " +
                    "adalah hari $hasil."
            }
        return null
    }

    // Kelompok belanja-dan-uang.
    private fun jawabBelanjaUang(teks: String): String? {
        Regex("""harga satu .+ rp(\d+) beli (\d+) berapa totalnya""").find(teks)?.let { m ->
            val harga = m.groupValues[1].toLong(); val banyak = m.groupValues[2].toLong()
            return "Total belanja = Rp${formatId((harga * banyak).toDouble())}."
        }
        Regex("""uang rp(\d+) harga barang rp(\d+) kembali berapa""").find(teks)?.let { m ->
            val uang = m.groupValues[1].toLong(); val harga = m.groupValues[2].toLong()
            return "Uang kembali = Rp${formatId((uang - harga).toDouble())}."
        }
        Regex("""harga rp(\d+) diskon (\d+) persen jadi berapa""").find(teks)?.let { m ->
            val harga = m.groupValues[1].toDouble(); val diskon = m.groupValues[2].toDouble()
            return "Harga setelah diskon = Rp${formatId(harga * (100 - diskon) / 100)}."
        }
        return null
    }

    // Kelompok perbandingan-dan-skala.
    private fun jawabPerbandinganSkala(teks: String): String? {
        Regex("""sederhanakan perbandingan (\d+) : (\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong(); val b = m.groupValues[2].toLong()
            val bagi = fpb(a, b)
            return "Perbandingan ${formatId(a.toDouble())} : ${formatId(b.toDouble())} " +
                "disederhanakan = ${a / bagi}:${b / bagi}."
        }
        Regex("""skala peta 1:(\d+) jarak di peta (\d+) cm jarak sebenarnya berapa km""")
            .find(teks)?.let { m ->
                val skala = m.groupValues[1].toDouble()
                val jarakPeta = m.groupValues[2].toDouble()
                return "Jarak sebenarnya = ${formatId(jarakPeta * skala / 100000)} km."
            }
        Regex("""jarak (\d+) km ditempuh (\d+) jam kecepatan rata rata berapa km per jam""")
            .find(teks)?.let { m ->
                val jarak = m.groupValues[1].toDouble(); val waktu = m.groupValues[2].toDouble()
                if (waktu == 0.0) return "Waktu tempuh tidak boleh nol."
                return "Kecepatan rata-rata = ${formatId(jarak / waktu)} km per jam."
            }
        return null
    }

    // Kelompok pola-bilangan (pola aritmetika: beda tetap).
    private fun jawabPolaBilangan(teks: String): String? {
        Regex("""pola bilangan (-?\d+) (-?\d+) (-?\d+) (-?\d+) suku berikutnya""")
            .find(teks)?.let { m ->
                val suku = (1..4).map { m.groupValues[it].toLong() }
                val beda = suku[1] - suku[0]
                return "Suku berikutnya = ${formatId((suku[3] + beda).toDouble())}."
            }
        Regex("""pola bilangan (-?\d+) (-?\d+) (-?\d+) suku ke (\d+) berapa""")
            .find(teks)?.let { m ->
                val awal = m.groupValues[1].toLong()
                val beda = m.groupValues[2].toLong() - awal
                val ke = m.groupValues[4].toLong()
                return "Suku ke-$ke = ${formatId((awal + beda * (ke - 1)).toDouble())}."
            }
        return null
    }

    // Kelompok konversi-luas-volume-data.
    // Data digital memakai hitungan biner: 1 kilobyte = 1024 byte.
    private fun jawabKonversiLuasVolumeData(teks: String): String? {
        val faktor = mapOf(
            ("meter persegi" to "sentimeter persegi") to 10000.0,
            ("kilometer persegi" to "hektare") to 100.0,
            ("hektare" to "meter persegi") to 10000.0,
            ("meter persegi" to "hektare") to 0.0001,
            ("sentimeter persegi" to "meter persegi") to 0.0001,
            ("kilometer persegi" to "meter persegi") to 1000000.0,
            ("meter kubik" to "liter") to 1000.0,
            ("sentimeter kubik" to "mililiter") to 1.0,
            ("liter" to "sentimeter kubik") to 1000.0,
            ("meter kubik" to "sentimeter kubik") to 1000000.0,
            ("liter" to "meter kubik") to 0.001,
            ("kilobyte" to "byte") to 1024.0,
            ("megabyte" to "kilobyte") to 1024.0,
            ("gigabyte" to "megabyte") to 1024.0,
            ("terabyte" to "gigabyte") to 1024.0,
            ("megabyte" to "byte") to 1048576.0
        )
        val m = Regex("""(\d+(?:[.,]\d+)?) ([a-z ]+?) berapa ([a-z ]+)$""").find(teks)
            ?: return null
        val dari = m.groupValues[2].trim(); val ke = m.groupValues[3].trim()
        val pengali = faktor[dari to ke] ?: return null
        val nilai = angka(m.groupValues[1])
        return "${formatId(nilai)} $dari = ${formatId(nilai * pengali)} $ke."
    }

    // Kelompok pecahan-dan-desimal.
    private fun jawabPecahan(teks: String): String? {
        Regex("""(\d+)/(\d+) (ditambah|dikurang) (\d+)/(\d+)""").find(teks)?.let { m ->
            val a = m.groupValues[1].toLong(); val b = m.groupValues[2].toLong()
            val c = m.groupValues[4].toLong(); val d = m.groupValues[5].toLong()
            if (b == 0L || d == 0L) return "Penyebut pecahan tidak boleh nol."
            val tambah = m.groupValues[3] == "ditambah"
            val pembilang = if (tambah) a * d + c * b else a * d - c * b
            val penyebut = b * d
            val bagi = fpb(kotlin.math.abs(pembilang), penyebut)
            val p = pembilang / bagi; val q = penyebut / bagi
            val hasil = if (q == 1L) "$p" else "$p/$q"
            return "$a/$b ${if (tambah) "+" else "-"} $c/$d = $hasil."
        }
        Regex("""pecahan (\d+)/(\d+) dalam desimal""").find(teks)?.let { m ->
            val a = m.groupValues[1].toDouble(); val b = m.groupValues[2].toDouble()
            if (b == 0.0) return "Penyebut pecahan tidak boleh nol."
            return "Pecahan ${m.groupValues[1]}/${m.groupValues[2]} dalam desimal = ${formatId(a / b)}."
        }
        Regex("""(\d+(?:[.,]\d+)?) berapa persen""").find(teks)?.let { m ->
            val nilai = angka(m.groupValues[1])
            return "${formatId(nilai)} = ${formatId(nilai * 100)} persen."
        }
        return null
    }

    private fun fpb(a: Long, b: Long): Long = if (b == 0L) a else fpb(b, a % b)

    // Kelompok geometri.
    private fun jawabGeometri(teks: String): String? {
        Regex("""luas persegi panjang panjang (\d+) cm lebar (\d+) cm""").find(teks)?.let { m ->
            val p = m.groupValues[1].toLong(); val l = m.groupValues[2].toLong()
            return "Luas persegi panjang = ${formatId((p * l).toDouble())} cm persegi."
        }
        Regex("""keliling persegi panjang panjang (\d+) cm lebar (\d+) cm""").find(teks)?.let { m ->
            val p = m.groupValues[1].toLong(); val l = m.groupValues[2].toLong()
            return "Keliling persegi panjang = ${formatId((2 * (p + l)).toDouble())} cm."
        }
        Regex("""luas segitiga alas (\d+) cm tinggi (\d+) cm""").find(teks)?.let { m ->
            val alas = m.groupValues[1].toDouble(); val tinggi = m.groupValues[2].toDouble()
            return "Luas segitiga = ${formatId(alas * tinggi / 2)} cm persegi."
        }
        Regex("""luas persegi dengan sisi (\d+) cm""").find(teks)?.let { m ->
            val s = m.groupValues[1].toLong()
            return "Luas persegi = ${formatId((s * s).toDouble())} cm persegi."
        }
        Regex("""keliling persegi dengan sisi (\d+) cm""").find(teks)?.let { m ->
            val s = m.groupValues[1].toLong()
            return "Keliling persegi = ${formatId((4 * s).toDouble())} cm."
        }
        return null
    }

    // Kelompok bilangan-romawi.
    private fun jawabRomawi(teks: String): String? {
        Regex("""angka (\d+) dalam bilangan romawi""").find(teks)?.let { m ->
            val n = m.groupValues[1].toInt()
            if (n !in 1..3999) return "Bilangan romawi hanya untuk angka 1 sampai 3.999."
            return "Angka ${formatId(n.toDouble())} dalam bilangan romawi adalah ${keRomawi(n)}."
        }
        Regex("""bilangan romawi ([ivxlcdm]+) berapa angkanya""").find(teks)?.let { m ->
            val huruf = m.groupValues[1].uppercase()
            val nilai = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50,
                'C' to 100, 'D' to 500, 'M' to 1000)
            var hasil = 0
            for (i in huruf.indices) {
                val kini = nilai[huruf[i]] ?: return null
                val berikut = if (i + 1 < huruf.length) nilai[huruf[i + 1]] ?: 0 else 0
                hasil += if (kini < berikut) -kini else kini
            }
            return "Bilangan romawi $huruf = ${formatId(hasil.toDouble())}."
        }
        return null
    }

    private fun keRomawi(angka: Int): String {
        val tabel = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD",
            100 to "C", 90 to "XC", 50 to "L", 40 to "XL",
            10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
        var n = angka
        val hasil = StringBuilder()
        for ((nilai, huruf) in tabel) {
            while (n >= nilai) {
                hasil.append(huruf)
                n -= nilai
            }
        }
        return hasil.toString()
    }

    // Kelompok suhu.
    private fun jawabSuhu(teks: String): String? {
        Regex("""(-?\d+) derajat celsius (?:berapa fahrenheit|dalam fahrenheit|ke fahrenheit)""")
            .find(teks)?.let { m ->
                val c = m.groupValues[1].toDouble()
                return "${formatId(c)} derajat Celsius = ${formatId(c * 9 / 5 + 32)} derajat Fahrenheit."
            }
        Regex("""(-?\d+) derajat fahrenheit (?:berapa celsius|dalam celsius|ke celsius|sama dengan berapa celsius)""")
            .find(teks)?.let { m ->
                val f = m.groupValues[1].toDouble()
                return "${formatId(f)} derajat Fahrenheit = ${formatId((f - 32) * 5 / 9)} derajat Celsius."
            }
        return null
    }

    // Kelompok bilangan-istimewa.
    private fun jawabBilanganIstimewa(teks: String): String? {
        Regex("""apakah (\d+) bilangan genap atau ganjil""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            val jenis = if (n % 2L == 0L) "genap" else "ganjil"
            return "${formatId(n.toDouble())} adalah bilangan $jenis."
        }
        Regex("""apakah (\d+) bilangan prima""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            var prima = n >= 2
            var pembagi = 2L
            while (prima && pembagi * pembagi <= n) {
                if (n % pembagi == 0L) prima = false
                pembagi++
            }
            return if (prima) "${formatId(n.toDouble())} adalah bilangan prima."
            else "${formatId(n.toDouble())} bukan bilangan prima."
        }
        Regex("""berapa banyak faktor dari (\d+)""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            var banyak = 0L
            for (pembagi in 1..n) if (n % pembagi == 0L) banyak++
            return "${formatId(n.toDouble())} mempunyai $banyak faktor."
        }
        return null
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
