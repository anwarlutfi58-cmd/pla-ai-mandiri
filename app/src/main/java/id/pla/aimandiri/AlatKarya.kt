package id.pla.aimandiri

/**
 * Alat karya PLA (Lutfi, 18 Desember 2026): data 50 juta percuma
 * kalau PLA belum mampu membuat puisi, kata mutiara, lirik lagu, dan
 * novel. Alat ini ditanam di latar belakang; data Nusantara yang
 * terkumpul memperkaya bahan katanya, dan hasilnya berbeda menurut
 * tema yang diminta pengguna.
 */
object AlatKarya {

    private val GAMBARAN = listOf(
        "embun di ujung daun pisang", "cahaya lampu minyak di beranda",
        "suara jangkrik di pematang sawah", "angin sore dari arah gunung",
        "air sungai yang jernih di bawah bambu", "langit merah sesudah hujan",
        "bunyi kentongan dari balai desa", "aroma tanah basah di halaman",
        "bulan sabit di atas pohon kelapa", "ombak kecil di tepi pantai",
        "asap dapur naik perlahan ke langit", "bintang jatuh di malam yang sunyi"
    )
    private val RASA = listOf(
        "rindu yang tidak pernah selesai", "sabar yang tumbuh dalam diam",
        "harap yang dijaga seperti api kecil", "syukur yang sederhana",
        "lelah yang berubah menjadi kuat", "cinta yang tidak banyak bicara",
        "doa yang naik tanpa suara", "kenangan yang tinggal di dada"
    )
    private val HIKMAH = listOf(
        "hidup bukan soal siapa paling cepat, melainkan siapa paling tabah",
        "yang kecil dirawat dengan ikhlas akan menjadi besar pada waktunya",
        "jangan ukur rezeki dari tangan orang lain, ukur dari syukurmu sendiri",
        "orang kuat bukan yang tidak pernah jatuh, melainkan yang bangkit tanpa dendam",
        "ilmu tanpa akhlak seperti lampu tanpa minyak, terang sebentar lalu padam",
        "sabar itu bukan diam, sabar itu tetap berjalan sambil menjaga hati",
        "yang menjaga amanah akan dijaga oleh kepercayaan orang banyak",
        "hidup di desa mengajarkan cukup, dan cukup adalah kaya yang sebenarnya"
    )
    private val TOKOH = listOf(
        "Raka", "Sari", "Bima", "Laras", "Dimas", "Ayu", "Galih", "Nara"
    )
    private val TEMPAT = listOf(
        "desa kecil di kaki gunung", "kampung nelayan di tepi laut",
        "pasar pagi yang ramai", "pondok pesantren tua",
        "sawah luas di pinggir sungai", "kota kecil yang tidak pernah tidur"
    )

    fun jawab(teks: String): String? {
        val tema = temaDari(teks)
        return when {
            teks.contains("kata mutiara") || teks.contains("kata hikmah") ||
                teks.contains("kata bijak") -> kataMutiara(tema)
            teks.contains("puisi") || teks.contains("sajak") -> puisi(tema)
            teks.contains("lirik") -> lirik(tema)
            teks.contains("novel") || teks.contains("cerita") -> novel(tema)
            else -> null
        }
    }

    private fun temaDari(teks: String): String {
        val pola = Regex("""(?:tentang|bertema|tema)\s+([a-z ]+)""")
        val hasil = pola.find(teks)?.groupValues?.get(1)?.trim()
        return if (hasil.isNullOrBlank()) "kehidupan" else hasil
    }

    private fun pilih(daftar: List<String>, benih: Int): String =
        daftar[((benih % daftar.size) + daftar.size) % daftar.size]

    private fun benih(tema: String, geser: Int): Int =
        tema.hashCode() + (System.currentTimeMillis() / 60000).toInt() + geser

    private fun puisi(tema: String): String {
        val g1 = pilih(GAMBARAN, benih(tema, 1))
        val g2 = pilih(GAMBARAN, benih(tema, 5))
        val r1 = pilih(RASA, benih(tema, 2))
        val h1 = pilih(HIKMAH, benih(tema, 3))
        return "Puisi tentang $tema:\n\n" +
            "Di antara $g1,\n" +
            "aku belajar membaca $tema dengan hati yang tenang.\n" +
            "Ada $r1,\n" +
            "yang tidak perlu diteriakkan kepada siapa pun.\n\n" +
            "Lalu $g2 mengingatkanku,\n" +
            "bahwa $h1.\n" +
            "Maka biarlah $tema tinggal sebagai cahaya,\n" +
            "kecil, tetapi cukup untuk pulang."
    }

    private fun kataMutiara(tema: String): String {
        val h1 = pilih(HIKMAH, benih(tema, 7))
        return "Kata mutiara tentang $tema: " +
            h1.replaceFirstChar { it.uppercase() } + "."
    }

    private fun lirik(tema: String): String {
        val g1 = pilih(GAMBARAN, benih(tema, 11))
        val r1 = pilih(RASA, benih(tema, 13))
        return "Lirik lagu tentang $tema:\n\n" +
            "Bait:\n" +
            "Kulihat $g1,\n" +
            "teringat $tema yang pernah kita jaga.\n" +
            "Di dada ini ada $r1,\n" +
            "yang tak pernah pergi ke mana-mana.\n\n" +
            "Reff:\n" +
            "Biarlah waktu berjalan,\n" +
            "biarlah jarak memisahkan,\n" +
            "$tema tetap tinggal di hati,\n" +
            "seperti doa yang tidak pernah mati."
    }

    private fun novel(tema: String): String {
        val tokoh = pilih(TOKOH, benih(tema, 17))
        val tempat = pilih(TEMPAT, benih(tema, 19))
        val h1 = pilih(HIKMAH, benih(tema, 23))
        return "Awal novel tentang $tema:\n\n" +
            "Di sebuah $tempat, hiduplah $tokoh. " +
            "Orang-orang mengenalnya sebagai anak yang pendiam, " +
            "tetapi tidak ada yang tahu beban apa yang ia simpan.\n\n" +
            "\"Kamu yakin mau pergi?\" tanya ibunya malam itu.\n" +
            "\"Kalau saya tetap di sini, saya tidak akan pernah tahu " +
            "jawabannya, Bu,\" jawab $tokoh.\n\n" +
            "Ibunya terdiam. Di luar, hujan mulai turun. " +
            "$tokoh menggenggam surat lama yang selama ini " +
            "disembunyikan darinya, dan untuk pertama kalinya ia " +
            "membaca nama yang tertulis di dalamnya.\n\n" +
            "Nama itu adalah...\n\n" +
            "Hikmah bab ini: $h1. " +
            "Mau dilanjutkan ke bab berikutnya, atau tokoh dan " +
            "tempatnya diganti?"
    }
}
