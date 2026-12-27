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
    private val petaBaru: Map<String, Map<String, String>>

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
        // Kelompok pengetahuan baru 23 Desember 2026; kunci boleh tidak ada
        // pada berkas pengetahuan lama supaya tidak gagal dimuat.
        petaBaru = listOf(
            "inggris", "inggris_ke_indonesia", "jawa_krama", "peribahasa",
            "kata_baku", "unsur_lambang", "unsur_nama", "surat_quran",
            "pahlawan_asal", "budaya", "singkatan", "asmaul_husna",
            "malaikat", "hari_besar", "geografi_indonesia",
            "kabupaten_jawa", "nabi", "kecamatan_lamongan"
        ).associateWith { nama ->
            if (root.has(nama)) peta(nama) else emptyMap()
        }
        val arr = root.getJSONArray("fakta")
        fakta = List(arr.length()) {
            val o = arr.getJSONObject(it)
            normalisasi(o.getString("tanya")) to o.getString("jawab")
        }
    }

    /**
     * Jika ada yang tanya soal, AI harus bisa menjawab soal yang
     * penting (Bos, 24 Desember 2026): soal pelajaran dijawab dengan
     * langkah pengerjaannya, bukan hanya hasil akhir.
     */
    private fun jawabSoalPelajaran(teks: String): String? {
        val angka = Regex("\\d+(?:[.,]\\d+)?").findAll(teks)
            .map { it.value.replace(".", "").replace(",", ".").toDouble() }
            .toList()
        if (angka.size < 2) return null
        fun rapi(n: Double): String =
            if (n == n.toLong().toDouble()) n.toLong().toString()
            else n.toString().replace(".", ",")
        val a = angka[0]; val b = angka[1]
        return when {
            teks.contains("sisa") || teks.contains("tersisa") ->
                "Langkahnya: ${rapi(a)} dikurangi ${rapi(b)} sama " +
                    "dengan ${rapi(a - b)}. Jadi sisanya ${rapi(a - b)}."
            teks.contains("masing-masing") || teks.contains("setiap") &&
                (teks.contains("dibagi") || teks.contains("diberikan")) ->
                if (b == 0.0) null else
                    "Langkahnya: ${rapi(a)} dibagi ${rapi(b)} sama " +
                        "dengan ${rapi(a / b)}. Jadi masing-masing " +
                        "mendapat ${rapi(a / b)}."
            teks.contains("harga") && teks.contains("kembalian") &&
                angka.size >= 3 -> {
                val total = a * b
                "Langkahnya: harga satuan ${rapi(a)} dikali ${rapi(b)} " +
                    "sama dengan ${rapi(total)}. Uang dibayar " +
                    "${rapi(angka[2])} dikurangi ${rapi(total)} sama " +
                    "dengan ${rapi(angka[2] - total)}. Jadi kembaliannya " +
                    "${rapi(angka[2] - total)}."
            }
            // Pola soal cerita tambahan (28 Desember 2026): bunga
            // tunggal, luas segitiga, jarak tempuh dari kecepatan dan
            // waktu, dan total upah kerja — semua dengan langkah.
            // Diletakkan sebelum pola umum supaya kata "total" pada
            // upah dan "jarak" pada jarak tempuh tidak salah tangkap.
            teks.contains("bunga tunggal") && angka.size >= 3 -> {
                val bunga = a * b / 100 * angka[2]
                "Langkahnya: bunga satu tahun sama dengan ${rapi(b)} " +
                    "persen dari modal ${rapi(a)} sama dengan " +
                    "${rapi(a * b / 100)}. Selama ${rapi(angka[2])} " +
                    "tahun bunganya ${rapi(a * b / 100)} dikali " +
                    "${rapi(angka[2])} sama dengan ${rapi(bunga)}. " +
                    "Jadi bunganya ${rapi(bunga)}."
            }
            teks.contains("luas segitiga") &&
                teks.contains("alas") && teks.contains("tinggi") ->
                "Langkahnya: luas segitiga sama dengan alas " +
                    "${rapi(a)} dikali tinggi ${rapi(b)} dibagi 2 " +
                    "sama dengan ${rapi(a * b / 2)}. Jadi luasnya " +
                    "${rapi(a * b / 2)} satuan luas."
            teks.contains("jarak tempuh") &&
                teks.contains("kecepatan") &&
                teks.contains("selama") ->
                "Langkahnya: jarak tempuh sama dengan kecepatan " +
                    "${rapi(a)} dikali waktu ${rapi(b)} sama dengan " +
                    "${rapi(a * b)}. Jadi jarak tempuhnya " +
                    "${rapi(a * b)} km."
            teks.contains("upah") && teks.contains("per hari") &&
                teks.contains("hari") ->
                "Langkahnya: upah per hari ${rapi(a)} dikali " +
                    "${rapi(b)} hari sama dengan ${rapi(a * b)}. " +
                    "Jadi total upahnya ${rapi(a * b)}."
            // Pola soal cerita tambahan (27 Desember 2026): persen
            // dari suatu jumlah, skala peta, waktu tempuh, luas dan
            // keliling persegi panjang — semua dengan langkah.
            // Diletakkan sebelum pola umum di bawah supaya kata
            // "selisih/bertambah/total" di soal ini tidak salah tangkap.
            teks.contains("persen dari") &&
                !teks.contains("diskon") &&
                !teks.contains("bayar") ->
                "Langkahnya: ${rapi(a)} persen dari ${rapi(b)} sama " +
                    "dengan ${rapi(a)} dibagi 100 dikali ${rapi(b)} " +
                    "sama dengan ${rapi(a * b / 100)}. Jadi hasilnya " +
                    "${rapi(a * b / 100)}."
            teks.contains("skala") &&
                teks.contains("jarak sebenarnya") &&
                angka.size >= 3 -> {
                val cmSebenarnya = angka[2] * b
                "Langkahnya: jarak pada peta ${rapi(angka[2])} cm " +
                    "dikali penyebut skala ${rapi(b)} sama dengan " +
                    "${rapi(cmSebenarnya)} cm. ${rapi(cmSebenarnya)} " +
                    "cm dibagi 100.000 sama dengan " +
                    "${rapi(cmSebenarnya / 100000)} km. Jadi jarak " +
                    "sebenarnya ${rapi(cmSebenarnya / 100000)} km."
            }
            teks.contains("waktu tempuh") &&
                teks.contains("kecepatan") &&
                teks.contains("jarak") ->
                if (b == 0.0) null else
                    "Langkahnya: waktu tempuh sama dengan jarak " +
                        "${rapi(a)} dibagi kecepatan ${rapi(b)} sama " +
                        "dengan ${rapi(a / b)}. Jadi waktu tempuhnya " +
                        "${rapi(a / b)} jam."
            teks.contains("luas persegi panjang") &&
                teks.contains("panjang") &&
                teks.contains("lebar") ->
                "Langkahnya: luas persegi panjang sama dengan " +
                    "panjang ${rapi(a)} dikali lebar ${rapi(b)} sama " +
                    "dengan ${rapi(a * b)}. Jadi luasnya " +
                    "${rapi(a * b)} satuan luas."
            teks.contains("keliling persegi panjang") &&
                teks.contains("panjang") &&
                teks.contains("lebar") ->
                "Langkahnya: keliling persegi panjang sama dengan " +
                    "2 dikali (${rapi(a)} ditambah ${rapi(b)}) sama " +
                    "dengan ${rapi(2 * (a + b))}. Jadi kelilingnya " +
                    "${rapi(2 * (a + b))} satuan panjang."
            // Pola soal cerita tambahan (25 Desember 2026): selisih,
            // bagi rata, harga total, diskon dibayar, kecepatan,
            // umur, bertambah dan berkurang — semua dengan langkah.
            teks.contains("selisih") ->
                "Langkahnya: ${rapi(maxOf(a, b))} dikurangi " +
                    "${rapi(minOf(a, b))} sama dengan " +
                    "${rapi(maxOf(a, b) - minOf(a, b))}. Jadi " +
                    "selisihnya ${rapi(maxOf(a, b) - minOf(a, b))}."
            teks.contains("dibagikan kepada") ||
                teks.contains("dibagi sama rata") ||
                teks.contains("dibagikan sama rata") ->
                if (b == 0.0) null else
                    "Langkahnya: ${rapi(a)} dibagi ${rapi(b)} sama " +
                        "dengan ${rapi(a / b)}. Jadi masing-masing " +
                        "mendapat ${rapi(a / b)}."
            teks.contains("diskon") && teks.contains("persen") &&
                (teks.contains("bayar") || teks.contains("dibayar")) -> {
                val potongan = a * b / 100
                "Langkahnya: potongan ${rapi(b)} persen dari " +
                    "${rapi(a)} sama dengan ${rapi(potongan)}. " +
                    "${rapi(a)} dikurangi ${rapi(potongan)} sama " +
                    "dengan ${rapi(a - potongan)}. Jadi yang " +
                    "dibayar ${rapi(a - potongan)}."
            }
            (teks.contains("harga satuan") ||
                teks.contains("harga per") ||
                teks.contains("seharga")) &&
                (teks.contains("membeli") || teks.contains("dibeli") ||
                    teks.contains("total") ||
                    teks.contains("harus dibayar") ||
                    teks.contains("berapa")) ->
                "Langkahnya: harga satuan ${rapi(a)} dikali " +
                    "${rapi(b)} sama dengan ${rapi(a * b)}. Jadi " +
                    "total harganya ${rapi(a * b)}."
            teks.contains("kecepatan") && teks.contains("jarak") &&
                (teks.contains("ditempuh") || teks.contains("waktu")) ->
                if (b == 0.0) null else
                    "Langkahnya: jarak ${rapi(a)} dibagi waktu " +
                        "${rapi(b)} sama dengan ${rapi(a / b)}. " +
                        "Jadi kecepatannya = ${rapi(a / b)}" +
                        if (teks.contains("km per jam")) " km per jam."
                        else "."
            teks.contains("umur") && teks.contains("tahun lagi") ->
                "Langkahnya: umur sekarang ${rapi(a)} ditambah " +
                    "${rapi(b)} sama dengan ${rapi(a + b)}. Jadi " +
                    "umurnya nanti ${rapi(a + b)} tahun."
            teks.contains("umur") &&
                (teks.contains("tahun lalu") ||
                    teks.contains("tahun yang lalu")) ->
                "Langkahnya: umur sekarang ${rapi(a)} dikurangi " +
                    "${rapi(b)} sama dengan ${rapi(a - b)}. Jadi " +
                    "umurnya waktu itu ${rapi(a - b)} tahun."
            teks.contains("bertambah") ->
                "Langkahnya: ${rapi(a)} ditambah ${rapi(b)} sama " +
                    "dengan ${rapi(a + b)}. Jadi sekarang " +
                    "${rapi(a + b)}."
            teks.contains("berkurang") ->
                "Langkahnya: ${rapi(a)} dikurangi ${rapi(b)} sama " +
                    "dengan ${rapi(a - b)}. Jadi sekarang " +
                    "${rapi(a - b)}."
            // "harga satu ... beli ... berapa totalnya" adalah
            // perkalian harga satuan, bukan penjumlahan; kata
            // "totalnya" tidak boleh tertangkap pola jumlah di bawah
            // (perbaikan 25 Desember 2026).
            teks.contains("harga satu") && teks.contains("beli") -> {
                val total = (a * b).toLong()
                val berkelompok = total.toString().reversed()
                    .chunked(3).joinToString(".").reversed()
                "Langkahnya: harga satuan ${rapi(a)} dikali " +
                    "${rapi(b)} sama dengan ${rapi(a * b)}. Jadi " +
                    "totalnya = Rp$berkelompok."
            }
            // Pola soal cerita tambahan (26 Desember 2026): rata-rata
            // deretan nilai, untung-rugi jual beli, pecahan dari
            // suatu jumlah, debit air, dan perbandingan jumlah —
            // semua dijawab dengan langkah pengerjaannya.
            (teks.contains("rata rata") || teks.contains("rata-rata")) &&
                angka.size >= 3 -> {
                val jumlahNilai = angka.sum()
                "Langkahnya: jumlah semua nilai ${rapi(jumlahNilai)} " +
                    "dibagi banyaknya nilai ${angka.size} sama dengan " +
                    "${rapi(jumlahNilai / angka.size)}. Jadi rata-ratanya " +
                    "${rapi(jumlahNilai / angka.size)}."
            }
            teks.contains("harga beli") && teks.contains("harga jual") -> {
                val selisihJual = b - a
                if (selisihJual >= 0)
                    "Langkahnya: harga jual ${rapi(b)} dikurangi harga " +
                        "beli ${rapi(a)} sama dengan ${rapi(selisihJual)}. " +
                        "Jadi untungnya ${rapi(selisihJual)}."
                else
                    "Langkahnya: harga beli ${rapi(a)} dikurangi harga " +
                        "jual ${rapi(b)} sama dengan " +
                        "${rapi(a - b)}. Jadi ruginya ${rapi(a - b)}."
            }
            teks.contains("/") && teks.contains(" dari ") &&
                angka.size >= 3 ->
                if (b == 0.0) null else
                    "Langkahnya: ${rapi(a)} dibagi ${rapi(b)} dikali " +
                        "${rapi(angka[2])} sama dengan " +
                        "${rapi(a / b * angka[2])}. Jadi hasilnya " +
                        "${rapi(a / b * angka[2])}."
            teks.contains("debit") && teks.contains("volume") &&
                teks.contains("waktu") ->
                if (b == 0.0) null else
                    "Langkahnya: debit sama dengan volume ${rapi(a)} " +
                        "dibagi waktu ${rapi(b)} sama dengan " +
                        "${rapi(a / b)}. Jadi debitnya ${rapi(a / b)} " +
                        "per satuan waktu."
            teks.contains("perbandingan") && teks.contains("jumlah") &&
                angka.size >= 3 -> {
                val totalBagian = a + b
                if (totalBagian == 0.0) null else
                    "Langkahnya: jumlah perbandingan ${rapi(a)} " +
                        "ditambah ${rapi(b)} sama dengan " +
                        "${rapi(totalBagian)} bagian. Satu bagian sama " +
                        "dengan ${rapi(angka[2])} dibagi " +
                        "${rapi(totalBagian)} sama dengan " +
                        "${rapi(angka[2] / totalBagian)}. Jadi bagian " +
                        "pertama ${rapi(a * angka[2] / totalBagian)} dan " +
                        "bagian kedua ${rapi(b * angka[2] / totalBagian)}."
            }
            Regex("\\b(jumlah|seluruhnya|total)\\b")
                .containsMatchIn(teks) ->
                "Langkahnya: ${rapi(a)} ditambah ${rapi(b)} sama " +
                    "dengan ${rapi(a + b)}. Jadi jumlahnya ${rapi(a + b)}."
            else -> null
        }
    }

    /**
     * Pengguna cerdas menyebutkan lengkap: jenjang, mata pelajaran,
     * bab atau halaman (Bos, 24 Desember 2026). PLA mengenali
     * sebutan itu dan menjawab tepat sasaran; sebutan belum lengkap
     * ditanyakan dulu, tidak asal menjawab.
     */
    private fun jawabPelajaranTepatSasaran(teks: String): String? {
        val jenjang = listOf("sd", "smp", "sma", "smk", "mi", "mts", "ma")
            .firstOrNull { Regex("\\b$it\\b").containsMatchIn(teks) }
        val mataPelajaran = listOf(
            "ppkn", "pkn", "ipa", "ips", "bahasa indonesia",
            "bahasa jawa", "bahasa inggris", "matematika", "sejarah",
            "geografi", "biologi", "fisika", "kimia", "ekonomi",
            "sosiologi", "informatika", "agama", "seni budaya", "pjok"
        ).firstOrNull {
            // Batas kata wajib: "dipakai" mengandung "ipa" dan
            // "sejarah" di dalam pertanyaan biasa bukan sebutan
            // mata pelajaran (perbaikan 25 Desember 2026).
            Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(teks)
        }
        val bab = Regex("bab (\\d+)").find(teks)?.groupValues?.get(1)
        val halaman = Regex("halaman (\\d+)").find(teks)?.groupValues?.get(1)
        // Hanya sebutan pelajaran yang sungguh disebut pengguna yang
        // masuk jalur ini: kata "pelajaran", atau jenjang bersama
        // mata pelajaran, atau bab/halaman bersama mata pelajaran.
        // Pertanyaan biasa langsung dijawab fakta, tidak ditanya balik.
        val menyebutPelajaran = Regex("\\bpelajaran\\b")
            .containsMatchIn(teks) ||
            (jenjang != null && mataPelajaran != null) ||
            ((bab != null || halaman != null) && mataPelajaran != null)
        if (!menyebutPelajaran) return null
        // Pertanyaan yang persis dikenal bank fakta langsung dijawab;
        // tanya balik hanya untuk sebutan pelajaran yang pertanyaannya
        // belum dikenal dan sebutannya belum lengkap.
        jawabFaktaPersis(teks)?.let { return it }
        if (jenjang == null || mataPelajaran == null) {
            return "Supaya jawabannya tepat sasaran, sebutkan lengkap ya: " +
                "jenjangnya apa, SD, SMP, atau SMA, dan mata " +
                "pelajarannya apa. Kalau ada bab atau halamannya, " +
                "sebutkan sekalian."
        }
        val sasaran = buildString {
            append("Pelajaran ${jenjang.uppercase()}, ")
            append(mataPelajaran.replaceFirstChar { it.uppercase() })
            if (bab != null) append(", bab $bab")
            if (halaman != null) append(", halaman $halaman")
        }
        // Pencocokan longgar: sebutan lengkap pengguna (jenjang, mata
        // pelajaran, bab/halaman) membungkus pertanyaan intinya, jadi
        // pertanyaan fakta di dalam kalimat itu harus tetap ditemukan.
        val isi = jawabFakta(teks)
        return if (isi != null) "$sasaran: $isi"
        else "$sasaran. Sebutkan pertanyaannya, saya jawab sesuai " +
            "jenjang dan mata pelajaran itu."
    }

    /** Mengembalikan jawaban, atau null bila pertanyaan belum bisa dijawab. */
    fun jawab(pertanyaan: String): String? {
        val teks = normalisasi(pertanyaan)
        if (teks.isBlank()) return null
        // Fakta/percakapan yang persis sama dijawab lebih dulu supaya
        // tidak tertangkap alat karya atau kalender (mis. pertanyaan
        // sejarah yang mengandung kata tahun/jawa, atau apa itu puisi).
        // Fakta persis lebih dulu (26 Desember 2026): pertanyaan
        // pengetahuan berangka yang sudah dikenal bank tidak boleh
        // tertangkap pola soal cerita di bawahnya.
        return jawabFaktaPersis(teks)
            ?: jawabSoalPelajaran(teks)
            ?: jawabPelajaranTepatSasaran(teks)
            ?: jawabAlatBaru(teks)
            ?: jawabPengetahuanBaru(teks)
            ?: jawabSinonimAntonim(teks)
            ?: jawabIbukota(teks)
            ?: AlatKarya.jawab(teks)
            ?: jawabKalenderNusantara(teks)
            ?: jawabLingkaranSudut(teks)
            ?: jawabPersamaanJarak(teks)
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
            ?: KalenderNusantara.jawab(teks)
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
        // Nama terpanjang dulu supaya "papua barat daya" tidak tertangkap
        // "papua", dan negara dicek dulu bila pertanyaannya soal negara
        // (Papua Nugini bukan provinsi Papua).
        fun cariProvinsi(): String? {
            for ((nama, ibukota) in provinsi.entries.sortedByDescending { it.key.length }) {
                if (teks.contains(nama)) {
                    return "Ibukota provinsi ${nama.replaceFirstChar { it.uppercase() }} adalah $ibukota."
                }
            }
            return null
        }
        fun cariNegara(): String? {
            for ((nama, ibukota) in negara.entries.sortedByDescending { it.key.length }) {
                if (teks.contains(nama)) {
                    return "Ibukota negara ${nama.replaceFirstChar { it.uppercase() }} adalah $ibukota."
                }
            }
            return null
        }
        return if (teks.contains("negara")) cariNegara() ?: cariProvinsi()
        else cariProvinsi() ?: cariNegara()
    }

    private fun jawabSinonimAntonim(teks: String): String? {
        val kataSinonim = Regex("""(?:sinonim|persamaan) kata ([a-z \-']+?)(?: apa)?$""")
            .find(teks)?.groupValues?.get(1)?.trim()
        if (kataSinonim != null) {
            sinonim[kataSinonim]?.let { return "Sinonim kata $kataSinonim adalah $it." }
        }
        val kataAntonim = Regex("""(?:antonim|lawan) kata ([a-z \-']+?)(?: apa)?$""")
            .find(teks)?.groupValues?.get(1)?.trim()
        if (kataAntonim != null) {
            antonim[kataAntonim]?.let { return "Antonim kata $kataAntonim adalah $it." }
        }
        return null
    }

    private fun jawabFaktaPersis(teks: String): String? {
        for ((tanya, jawab) in fakta) if (teks == tanya) return jawab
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

    // Kelompok pengetahuan baru (23 Desember 2026): bahasa Inggris dan
    // Jawa krama, peribahasa, kata baku, unsur kimia, surat Al-Quran,
    // pahlawan, budaya provinsi, singkatan, Asmaul Husna, malaikat,
    // hari besar, geografi Indonesia, kabupaten Jawa, nabi, dan
    // kecamatan Lamongan. Datanya di pengetahuan.json per kelompok.
    private fun jawabPengetahuanBaru(teks: String): String? {
        fun cari(peta: String, awalan: List<String>, format: (String, String) -> String): String? {
            for (a in awalan) {
                if (teks.startsWith(a)) {
                    val kunci = teks.removePrefix(a).removeSuffix(" apa")
                        .removeSuffix(" berapa")
                        .removeSuffix(" berasal dari mana")
                        .removeSuffix(" berasal dari").trim()
                    val nilai = petaBaru[peta]?.get(kunci)
                        ?: if (a.startsWith("ibukota kota")) {
                            petaBaru[peta]?.get("kota $kunci")
                                ?: petaBaru[peta]?.get("kabupaten $kunci")
                        } else {
                            petaBaru[peta]?.get("kabupaten $kunci")
                                ?: petaBaru[peta]?.get("kota $kunci")
                        }
                    nilai?.let { return format(kunci, it) }
                }
            }
            return null
        }
        cari("inggris", listOf("bahasa inggrisnya ", "apa bahasa inggris ")) { k, v ->
            "Bahasa Inggrisnya $k adalah $v."
        }?.let { return it }
        cari("inggris_ke_indonesia", listOf("arti kata inggris ", "bahasa indonesianya ")) { k, v ->
            "Arti kata Inggris $k adalah $v."
        }?.let { return it }
        cari("jawa_krama", listOf("bahasa kramanya ", "krama dari kata ", "bahasa jawa krama ")) { k, v ->
            "Bahasa kramanya $k adalah $v."
        }?.let { return it }
        cari("peribahasa", listOf("arti peribahasa ", "makna peribahasa ")) { k, v ->
            "Arti peribahasa \"$k\" adalah $v."
        }?.let { return it }
        cari("kata_baku", listOf("kata baku dari ", "bentuk baku kata ")) { k, v ->
            "Kata baku dari $k adalah $v."
        }?.let { return it }
        cari("unsur_lambang", listOf("lambang unsur ", "simbol unsur ")) { k, v ->
            "Lambang unsur $k adalah $v."
        }?.let { return it }
        cari("unsur_nama", listOf("unsur berlambang ", "nama unsur ")) { k, v ->
            "Unsur berlambang ${k.uppercase()} adalah $v."
        }?.let { return it }
        cari("pahlawan_asal", listOf("pahlawan ", "asal pahlawan ")) { k, v ->
            if (teks.contains("berasal") || teks.contains("asal")) {
                "Pahlawan ${k.replaceFirstChar { it.uppercase() }} berasal dari $v."
            } else {
                "Pahlawan ${k.replaceFirstChar { it.uppercase() }} berasal dari $v."
            }
        }?.let { return it }
        cari("singkatan", listOf("kepanjangan ", "singkatan ")) { k, v ->
            "Kepanjangan ${k.uppercase()} adalah $v."
        }?.let { return it }
        cari("asmaul_husna", listOf("arti asmaul husna ", "makna asmaul husna ")) { k, v ->
            "Arti Asmaul Husna ${k.replaceFirstChar { it.uppercase() }} adalah $v."
        }?.let { return it }
        cari("malaikat", listOf("tugas malaikat ")) { k, v ->
            "Tugas Malaikat ${k.replaceFirstChar { it.uppercase() }} adalah $v."
        }?.let { return it }
        cari("hari_besar", listOf("kapan ", "tanggal ")) { k, v ->
            "${k.replaceFirstChar { it.uppercase() }} diperingati setiap $v."
        }?.let { return it }
        cari("geografi_indonesia", listOf("di mana ", "letak ")) { k, v ->
            "${k.replaceFirstChar { it.uppercase() }} berada di $v."
        }?.let { return it }
        cari("kabupaten_jawa", listOf("ibukota kabupaten ", "ibukota kota ", "ibukota ")) { k, v ->
            "Ibukota ${k.replaceFirstChar { it.uppercase() }} adalah $v."
        }?.let { return it }
        // Budaya provinsi: kunci "provinsi|jenis".
        Regex("""(lagu daerah|rumah adat|tarian daerah|makanan khas) (.+) apa""")
            .find(teks)?.let { m ->
                val jenis = if (m.groupValues[1] == "tarian daerah") "tarian"
                    else m.groupValues[1].replace(" ", "_")
                val provinsi = m.groupValues[2].trim()
                petaBaru["budaya"]?.get("$provinsi|$jenis")?.let { nilai ->
                    return "${m.groupValues[1].replaceFirstChar { it.uppercase() }} " +
                        "${provinsi.replaceFirstChar { it.uppercase() }} adalah $nilai."
                }
            }
        // Surat Al-Quran: kunci nomor -> nama, dan nama -> nomor.
        Regex("""surat ke (\d+) dalam al quran""").find(teks)?.let { m ->
            petaBaru["surat_quran"]?.get(m.groupValues[1])?.let { nama ->
                return "Surat ke-${m.groupValues[1]} dalam Al-Quran adalah $nama."
            }
        }
        Regex("""surat (.+) surat ke berapa""").find(teks)?.let { m ->
            val nama = m.groupValues[1].trim()
            petaBaru["surat_quran"]?.entries?.firstOrNull {
                it.value.lowercase().replace("-", " ") == nama ||
                    it.value.lowercase() == nama
            }?.let { return "Surat ${it.value} adalah surat ke-${it.key} dalam Al-Quran." }
        }
        Regex("""nabi ke (\d+) siapa""").find(teks)?.let { m ->
            petaBaru["nabi"]?.get(m.groupValues[1])?.let { nama ->
                return "Nabi ke-${m.groupValues[1]} yang wajib diketahui adalah Nabi $nama."
            }
        }
        if (!teks.startsWith("apakah") && (teks.contains("kecamatan di lamongan") || teks.contains("kecamatan kabupaten lamongan"))) {
            petaBaru["kecamatan_lamongan"]?.get("daftar")?.let {
                return "Kecamatan di Kabupaten Lamongan: $it."
            }
        }
        Regex("""apakah (.+) kecamatan di lamongan""").find(teks)?.let { m ->
            val nama = m.groupValues[1].trim()
            val daftar = petaBaru["kecamatan_lamongan"]?.get("daftar") ?: return null
            val ada = daftar.lowercase().split(", ").contains(nama)
            return if (ada) {
                "Ya, ${nama.replaceFirstChar { it.uppercase() }} adalah kecamatan di Kabupaten Lamongan."
            } else {
                "Tidak, ${nama.replaceFirstChar { it.uppercase() }} bukan kecamatan di Kabupaten Lamongan."
            }
        }
        return null
    }

    // Alat hitung pola baru (23 Desember 2026): bangun ruang lanjutan,
    // matematika lanjutan, bilangan basis, fisika dasar, uang dan usaha,
    // indeks massa tubuh, dan suhu lanjutan. Satu pola berlaku untuk
    // angka berapa pun; bank soal hanya menyimpan contoh secukupnya.
    private fun jawabAlatBaru(teks: String): String? {
        fun angkaGrup(m: MatchResult, i: Int) = m.groupValues[i].toDouble()
        // Bangun ruang dan bangun datar lanjutan (pi = 3,14).
        Regex("""volume tabung jari jari (\d+) cm tinggi (\d+) cm""").find(teks)?.let { m ->
            val r = angkaGrup(m, 1); val t = angkaGrup(m, 2)
            return "Volume tabung = ${formatId(3.14 * r * r * t)} cm kubik."
        }
        Regex("""volume kerucut jari jari (\d+) cm tinggi (\d+) cm""").find(teks)?.let { m ->
            val r = angkaGrup(m, 1); val t = angkaGrup(m, 2)
            return "Volume kerucut = ${formatId(3.14 * r * r * t / 3)} cm kubik."
        }
        Regex("""volume bola jari jari (\d+) cm""").find(teks)?.let { m ->
            val r = angkaGrup(m, 1)
            return "Volume bola = ${formatId(4.0 / 3.0 * 3.14 * r * r * r)} cm kubik."
        }
        Regex("""volume prisma segitiga alas segitiga (\d+) cm tinggi segitiga (\d+) cm panjang prisma (\d+) cm""")
            .find(teks)?.let { m ->
                val hasil = angkaGrup(m, 1) * angkaGrup(m, 2) / 2 * angkaGrup(m, 3)
                return "Volume prisma segitiga = ${formatId(hasil)} cm kubik."
            }
        Regex("""volume limas segiempat sisi alas (\d+) cm tinggi (\d+) cm""").find(teks)?.let { m ->
            val s = angkaGrup(m, 1); val t = angkaGrup(m, 2)
            return "Volume limas segiempat = ${formatId(s * s * t / 3)} cm kubik."
        }
        Regex("""luas belah ketupat diagonal (\d+) cm dan (\d+) cm""").find(teks)?.let { m ->
            return "Luas belah ketupat = ${formatId(angkaGrup(m, 1) * angkaGrup(m, 2) / 2)} cm persegi."
        }
        Regex("""luas layang layang diagonal (\d+) cm dan (\d+) cm""").find(teks)?.let { m ->
            return "Luas layang-layang = ${formatId(angkaGrup(m, 1) * angkaGrup(m, 2) / 2)} cm persegi."
        }
        Regex("""luas permukaan kubus rusuk (\d+) cm""").find(teks)?.let { m ->
            val r = angkaGrup(m, 1)
            return "Luas permukaan kubus = ${formatId(6 * r * r)} cm persegi."
        }
        Regex("""luas permukaan balok panjang (\d+) cm lebar (\d+) cm tinggi (\d+) cm""")
            .find(teks)?.let { m ->
                val p = angkaGrup(m, 1); val l = angkaGrup(m, 2); val t = angkaGrup(m, 3)
                return "Luas permukaan balok = ${formatId(2 * (p * l + p * t + l * t))} cm persegi."
            }
        Regex("""luas lingkaran diameter (\d+) cm""").find(teks)?.let { m ->
            val r = angkaGrup(m, 1) / 2
            return "Luas lingkaran = ${formatId(3.14 * r * r)} cm persegi."
        }
        Regex("""keliling lingkaran diameter (\d+) cm""").find(teks)?.let { m ->
            return "Keliling lingkaran = ${formatId(3.14 * angkaGrup(m, 1))} cm."
        }
        // Matematika lanjutan.
        Regex("""sisi miring segitiga siku siku sisi (\d+) cm dan (\d+) cm""").find(teks)?.let { m ->
            val a = angkaGrup(m, 1); val b = angkaGrup(m, 2)
            return "Sisi miring segitiga siku-siku = ${formatId(sqrt(a * a + b * b))} cm."
        }
        Regex("""sudut penyiku dari (\d+) derajat""").find(teks)?.let { m ->
            return "Sudut penyiku dari ${m.groupValues[1]} derajat = ${90 - m.groupValues[1].toLong()} derajat."
        }
        Regex("""sudut pelurus dari (\d+) derajat""").find(teks)?.let { m ->
            return "Sudut pelurus dari ${m.groupValues[1]} derajat = ${180 - m.groupValues[1].toLong()} derajat."
        }
        Regex("""(?:faktorial (\d+)|(\d+) faktorial)""").find(teks)?.let { m ->
            val n = (m.groupValues[1].ifEmpty { m.groupValues[2] }).toLong()
            if (n > 20) return "Faktorial sebesar itu terlalu besar untuk dihitung di sini."
            var hasil = 1L
            for (i in 2..n) hasil *= i
            return "Faktorial $n = ${formatId(hasil.toDouble())}."
        }
        Regex("""permutasi (\d+) diambil (\d+)""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong(); val r = m.groupValues[2].toLong()
            if (r > n) return "Yang diambil tidak boleh lebih banyak dari jumlahnya."
            var hasil = 1L
            for (i in 0 until r) hasil *= (n - i)
            return "Permutasi $n diambil $r = ${formatId(hasil.toDouble())}."
        }
        Regex("""kombinasi (\d+) diambil (\d+)""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong(); val r = m.groupValues[2].toLong()
            if (r > n) return "Yang diambil tidak boleh lebih banyak dari jumlahnya."
            var hasil = 1.0
            for (i in 1..r) hasil = hasil * (n - r + i) / i
            return "Kombinasi $n diambil $r = ${formatId(hasil)}."
        }
        Regex("""dalam kantong ada (\d+) bola merah dan (\d+) bola putih peluang mengambil bola merah""")
            .find(teks)?.let { m ->
                val merah = m.groupValues[1].toLong(); val putih = m.groupValues[2].toLong()
                val bagi = fpb(merah, merah + putih)
                return "Peluang mengambil bola merah = ${merah / bagi}/${(merah + putih) / bagi}."
            }
        Regex("""suku ke (\d+) deret geometri awal (\d+) rasio (\d+)""").find(teks)?.let { m ->
            val ke = m.groupValues[1].toInt(); val awal = angkaGrup(m, 2); val rasio = angkaGrup(m, 3)
            var hasil = awal
            repeat(ke - 1) { hasil *= rasio }
            return "Suku ke-$ke deret geometri itu = ${formatId(hasil)}."
        }
        Regex("""akar pangkat tiga dari (\d+)""").find(teks)?.let { m ->
            val n = angkaGrup(m, 1)
            return "Akar pangkat tiga dari ${formatId(n)} = ${formatId(Math.cbrt(n))}."
        }
        Regex("""fpb dari (\d+) (\d+) dan (\d+)""").find(teks)?.let { m ->
            val hasil = fpb(fpb(m.groupValues[1].toLong(), m.groupValues[2].toLong()),
                m.groupValues[3].toLong())
            return "FPB dari ${m.groupValues[1]}, ${m.groupValues[2]}, dan ${m.groupValues[3]} = $hasil."
        }
        Regex("""kpk dari (\d+) (\d+) dan (\d+)""").find(teks)?.let { m ->
            fun kpk(a: Long, b: Long) = a / fpb(a, b) * b
            val hasil = kpk(kpk(m.groupValues[1].toLong(), m.groupValues[2].toLong()),
                m.groupValues[3].toLong())
            return "KPK dari ${m.groupValues[1]}, ${m.groupValues[2]}, dan ${m.groupValues[3]} = ${formatId(hasil.toDouble())}."
        }
        Regex("""modus bilangan ([\d ]+) berapa""").find(teks)?.let { m ->
            val data = m.groupValues[1].trim().split(" ").mapNotNull { it.toLongOrNull() }
            if (data.isEmpty()) return null
            val terbanyak = data.groupingBy { it }.eachCount().maxByOrNull { it.value }!!
            return "Modus bilangan itu = ${terbanyak.key}."
        }
        Regex("""fungsi f x sama dengan (\d+) dikali x ditambah (\d+) nilai f (\d+)""")
            .find(teks)?.let { m ->
                val hasil = m.groupValues[1].toLong() * m.groupValues[3].toLong() +
                    m.groupValues[2].toLong()
                return "Nilai f(${m.groupValues[3]}) = ${formatId(hasil.toDouble())}."
            }
        Regex("""gradien garis melalui titik (-?\d+) (-?\d+) dan titik (-?\d+) (-?\d+)""")
            .find(teks)?.let { m ->
                val dx = angkaGrup(m, 3) - angkaGrup(m, 1)
                if (dx == 0.0) return "Garis itu tegak lurus, gradiennya tidak terdefinisi."
                val hasil = (angkaGrup(m, 4) - angkaGrup(m, 2)) / dx
                return "Gradien garis itu = ${formatId(hasil)}."
            }
        Regex("""jarak titik (-?\d+) (-?\d+) dan titik (-?\d+) (-?\d+)""").find(teks)?.let { m ->
            val dx = angkaGrup(m, 3) - angkaGrup(m, 1)
            val dy = angkaGrup(m, 4) - angkaGrup(m, 2)
            return "Jarak kedua titik itu = ${formatId(sqrt(dx * dx + dy * dy))}."
        }
        // Bilangan basis.
        Regex("""angka desimal (\d+) dalam biner""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            return "Angka desimal ${formatId(n.toDouble())} dalam biner adalah ${n.toString(2)}."
        }
        Regex("""bilangan biner ([01]+) berapa desimalnya""").find(teks)?.let { m ->
            val hasil = m.groupValues[1].toLong(2)
            return "Bilangan biner ${m.groupValues[1]} = ${formatId(hasil.toDouble())} dalam desimal."
        }
        Regex("""angka desimal (\d+) dalam heksadesimal""").find(teks)?.let { m ->
            val n = m.groupValues[1].toLong()
            return "Angka desimal ${formatId(n.toDouble())} dalam heksadesimal adalah ${n.toString(16).uppercase()}."
        }
        Regex("""bilangan heksadesimal ([0-9a-f]+) berapa desimalnya""").find(teks)?.let { m ->
            val hasil = m.groupValues[1].toLong(16)
            return "Bilangan heksadesimal ${m.groupValues[1].uppercase()} = ${formatId(hasil.toDouble())} dalam desimal."
        }
        // Fisika dasar.
        Regex("""kecepatan (\d+(?:[.,]\d+)?) km per jam berapa meter per detik""").find(teks)?.let { m ->
            val v = angka(m.groupValues[1])
            return "Kecepatan ${formatId(v)} km per jam = ${formatId(v * 1000 / 3600)} meter per detik."
        }
        Regex("""massa jenis benda massa (\d+) kg volume (\d+) meter kubik""").find(teks)?.let { m ->
            if (angkaGrup(m, 2) == 0.0) return "Volume tidak boleh nol."
            return "Massa jenis benda itu = ${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))} kg per meter kubik."
        }
        Regex("""tekanan gaya (\d+) newton luas (\d+) meter persegi""").find(teks)?.let { m ->
            if (angkaGrup(m, 2) == 0.0) return "Luas tidak boleh nol."
            return "Tekanannya = ${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))} pascal."
        }
        Regex("""gaya massa (\d+) kg percepatan (\d+) meter per detik kuadrat""").find(teks)?.let { m ->
            return "Gayanya = ${formatId(angkaGrup(m, 1) * angkaGrup(m, 2))} newton."
        }
        Regex("""usaha gaya (\d+) newton jarak (\d+) meter""").find(teks)?.let { m ->
            return "Usahanya = ${formatId(angkaGrup(m, 1) * angkaGrup(m, 2))} joule."
        }
        Regex("""daya usaha (\d+) joule waktu (\d+) detik""").find(teks)?.let { m ->
            if (angkaGrup(m, 2) == 0.0) return "Waktu tidak boleh nol."
            return "Dayanya = ${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))} watt."
        }
        Regex("""energi kinetik massa (\d+) kg kecepatan (\d+) meter per detik""").find(teks)?.let { m ->
            val v = angkaGrup(m, 2)
            return "Energi kinetiknya = ${formatId(0.5 * angkaGrup(m, 1) * v * v)} joule."
        }
        Regex("""arus listrik tegangan (\d+) volt hambatan (\d+) ohm""").find(teks)?.let { m ->
            if (angkaGrup(m, 2) == 0.0) return "Hambatan tidak boleh nol."
            return "Arus listriknya = ${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))} ampere."
        }
        Regex("""tegangan listrik arus (\d+) ampere hambatan (\d+) ohm""").find(teks)?.let { m ->
            return "Tegangan listriknya = ${formatId(angkaGrup(m, 1) * angkaGrup(m, 2))} volt."
        }
        Regex("""hambatan listrik tegangan (\d+) volt arus (\d+) ampere""").find(teks)?.let { m ->
            if (angkaGrup(m, 2) == 0.0) return "Arus tidak boleh nol."
            return "Hambatan listriknya = ${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))} ohm."
        }
        Regex("""kalor massa (\d+) kg kalor jenis (\d+) joule per kg derajat celsius kenaikan suhu (\d+) derajat celsius""")
            .find(teks)?.let { m ->
                val hasil = angkaGrup(m, 1) * angkaGrup(m, 2) * angkaGrup(m, 3)
                return "Kalor yang diperlukan = ${formatId(hasil)} joule."
            }
        Regex("""debit air volume (\d+) liter waktu (\d+) detik""").find(teks)?.let { m ->
            if (angkaGrup(m, 2) == 0.0) return "Waktu tidak boleh nol."
            return "Debit airnya = ${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))} liter per detik."
        }
        // Uang, usaha, dan indeks massa tubuh.
        Regex("""bunga sederhana modal rp(\d+) bunga (\d+) persen per tahun selama (\d+) tahun""")
            .find(teks)?.let { m ->
                val hasil = angkaGrup(m, 1) * angkaGrup(m, 2) / 100 * angkaGrup(m, 3)
                return "Bunga sederhananya = Rp${formatId(hasil)}."
            }
        Regex("""zakat mal harta rp(\d+) berapa""").find(teks)?.let { m ->
            return "Zakat malnya = Rp${formatId(angkaGrup(m, 1) * 2.5 / 100)}."
        }
        Regex("""beli rp(\d+) jual rp(\d+) berapa persen untungnya""").find(teks)?.let { m ->
            val beli = angkaGrup(m, 1); val jual = angkaGrup(m, 2)
            return "Persen untungnya = ${formatId((jual - beli) / beli * 100)} persen."
        }
        Regex("""beli rp(\d+) jual rp(\d+) berapa persen ruginya""").find(teks)?.let { m ->
            val beli = angkaGrup(m, 1); val jual = angkaGrup(m, 2)
            return "Persen ruginya = ${formatId((beli - jual) / beli * 100)} persen."
        }
        Regex("""bruto (\d+) kg tara (\d+) persen berapa netonya""").find(teks)?.let { m ->
            val hasil = angkaGrup(m, 1) * (100 - angkaGrup(m, 2)) / 100
            return "Netonya = ${formatId(hasil)} kg."
        }
        Regex("""cicilan harga rp(\d+) dibayar (\d+) bulan tanpa bunga berapa per bulan""")
            .find(teks)?.let { m ->
                return "Cicilan per bulannya = Rp${formatId(angkaGrup(m, 1) / angkaGrup(m, 2))}."
            }
        Regex("""diskon bertingkat harga rp(\d+) diskon (\d+) persen lalu (\d+) persen jadi berapa""")
            .find(teks)?.let { m ->
                val hasil = angkaGrup(m, 1) * (100 - angkaGrup(m, 2)) / 100 *
                    (100 - angkaGrup(m, 3)) / 100
                return "Harga setelah diskon bertingkat = Rp${formatId(hasil)}."
            }
        Regex("""indeks massa tubuh berat (\d+) kg tinggi (\d+) cm""").find(teks)?.let { m ->
            val tinggiMeter = angkaGrup(m, 2) / 100
            val hasil = angkaGrup(m, 1) / (tinggiMeter * tinggiMeter)
            return "Indeks massa tubuhnya = ${formatId(hasil)}."
        }
        // Suhu lanjutan.
        Regex("""(-?\d+) derajat celsius berapa kelvin""").find(teks)?.let { m ->
            return "${m.groupValues[1]} derajat Celsius = ${formatId(angkaGrup(m, 1) + 273.15)} kelvin."
        }
        Regex("""(-?\d+) kelvin berapa derajat celsius""").find(teks)?.let { m ->
            return "${m.groupValues[1]} kelvin = ${formatId(angkaGrup(m, 1) - 273.15)} derajat Celsius."
        }
        Regex("""(-?\d+) derajat celsius berapa reamur""").find(teks)?.let { m ->
            return "${m.groupValues[1]} derajat Celsius = ${formatId(angkaGrup(m, 1) * 4 / 5)} derajat Reamur."
        }
        Regex("""(-?\d+) derajat reamur berapa derajat celsius""").find(teks)?.let { m ->
            return "${m.groupValues[1]} derajat Reamur = ${formatId(angkaGrup(m, 1) * 5 / 4)} derajat Celsius."
        }
        return null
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
