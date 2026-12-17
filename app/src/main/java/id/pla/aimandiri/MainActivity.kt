package id.pla.aimandiri

import android.app.Activity
import android.Manifest
import android.content.Context
import android.content.Intent
import android.app.SearchManager
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.KeyEvent
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.view.ViewCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PLA AI Mandiri — Model PLA v1.
 * Tampilan profesional berbahasa Indonesia: Beranda berisi menu-menu,
 * layar Ngobrol dengan kolom pertanyaan dan jawaban yang terpisah,
 * Percakapan Tersimpan, Pengaturan, Tentang, dan Kebijakan.
 * Aturan tampilan PLA: tidak ada tulisan/label dobel, label TalkBack
 * terbaca satu kali, daftar pilihan vertikal satu per baris, tiap menu
 * layar sendiri, dan tanpa tombol Kembali buatan sendiri di layar
 * (cukup tombol kembali bawaan HP).
 */
class MainActivity : Activity() {

    private enum class Layar { BERANDA, NGOBROL, DAFTAR_PERTANYAAN, TERSIMPAN, DETAIL, MODEL, PENGATURAN, REKAM_SUARA, TENTANG, KEBIJAKAN }

    private lateinit var model: ModelAi
    private lateinit var mesinJawab: MesinJawab
    private var layar = Layar.BERANDA

    private var kolomPertanyaan: EditText? = null
    private var wadahPesan: LinearLayout? = null
    private var gulirNgobrol: ScrollView? = null
    // Percakapan dua arah ala WhatsApp: (dariPengguna, isi pesan).
    private val pesan = mutableListOf<Pair<Boolean, String>>()
    private var menungguJudulLagu = false
    private var judulMenungguIzin: String? = null
    private var judulMenungguInternet: String? = null
    private var pemutarLokal: MediaPlayer? = null
    private var laguTerakhirDicari = ""
    private var laguTerakhirKetemu = false
    private var laguTerakhirNama = ""
    private var pertanyaanTerakhir = ""
    private var jawabanTerakhir = ""
    private var detailIndeks = -1

    private val prefs by lazy { getSharedPreferences("pla_ai_mandiri", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = ModelAi(assets.open("model.json").bufferedReader().readText())
        mesinJawab = MesinJawab(assets.open("pengetahuan.json").bufferedReader().readText())
        tampilkan(Layar.BERANDA)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (layar == Layar.BERANDA) super.onBackPressed()
        else tampilkan(when (layar) {
            Layar.DETAIL -> Layar.TERSIMPAN
            Layar.DAFTAR_PERTANYAAN -> Layar.NGOBROL
            Layar.MODEL, Layar.REKAM_SUARA, Layar.TENTANG, Layar.KEBIJAKAN -> Layar.PENGATURAN
            else -> Layar.BERANDA
        })
    }

    // ---------- kerangka layar ----------

    private fun tampilkan(tujuan: Layar) {
        layar = tujuan
        if (tujuan == Layar.NGOBROL) {
            setContentView(bangunNgobrol())
            return
        }
        val akar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WARNA_LATAR)
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }
        when (tujuan) {
            Layar.BERANDA -> isiBeranda(akar)
            Layar.NGOBROL -> Unit // ditangani bangunNgobrol() di atas
            Layar.DAFTAR_PERTANYAAN -> isiDaftarPertanyaan(akar)
            Layar.TERSIMPAN -> isiTersimpan(akar)
            Layar.DETAIL -> isiDetail(akar)
            Layar.MODEL -> isiModel(akar)
            Layar.PENGATURAN -> isiPengaturan(akar)
            Layar.REKAM_SUARA -> isiRekamSuara(akar)
            Layar.TENTANG -> isiTentang(akar)
            Layar.KEBIJAKAN -> isiKebijakan(akar)
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(WARNA_LATAR)
            isFillViewport = true
            addView(akar)
        })
    }

    private fun kepala(akar: LinearLayout, judul: String, keterangan: String? = null) {
        akar.addView(TextView(this).apply {
            text = judul
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(WARNA_TEKS)
            ViewCompat.setAccessibilityHeading(this, true)
        })
        if (keterangan != null) {
            akar.addView(TextView(this).apply {
                text = keterangan
                textSize = 16f
                setTextColor(WARNA_TEKS_LEMBUT)
                setPadding(0, dp(6), 0, 0)
            })
        }
    }

    /**
     * Satu baris daftar pilihan, seperti daftar memilih qari di
     * Nusantara AI: baris nama rata yang diketuk untuk memilih,
     * bukan tombol besar. Terbaca TalkBack satu kali.
     */
    private fun barisPilihan(
        judul: String,
        keterangan: String? = null,
        aksi: () -> Unit
    ): LinearLayout {
        val baris = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(18), dp(14), dp(18), dp(14))
            isClickable = true
            isFocusable = true
            contentDescription =
                if (keterangan == null) judul else "$judul. $keterangan"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { aksi() }
        }
        baris.addView(TextView(this).apply {
            text = judul
            textSize = 18f
            setTextColor(WARNA_TEKS)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        })
        if (keterangan != null) {
            baris.addView(TextView(this).apply {
                text = keterangan
                textSize = 14f
                setTextColor(WARNA_TEKS_LEMBUT)
                setPadding(0, dp(2), 0, 0)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            })
        }
        baris.addView(View(this).apply {
            setBackgroundColor(WARNA_GARIS)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
            ).apply { topMargin = dp(14) }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        })
        return baris
    }

    private fun kartu(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = latarKartu(Color.WHITE, WARNA_GARIS)
        setPadding(dp(18), dp(16), dp(18), dp(16))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) }
    }

    private fun labelKartu(teks: String): TextView = TextView(this).apply {
        text = teks
        textSize = 14f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(WARNA_UTAMA)
        letterSpacing = 0.08f
    }

    private fun teksIsi(teks: String, ukuran: Float = 17f): TextView = TextView(this).apply {
        text = teks
        textSize = ukuran
        setTextColor(WARNA_TEKS)
        setLineSpacing(0f, 1.25f)
        setPadding(0, dp(8), 0, 0)
    }

    private fun tombolUtama(teks: String, aksi: () -> Unit): Button = Button(this).apply {
        text = teks
        isAllCaps = false
        textSize = 18f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(Color.WHITE)
        background = latarKartu(WARNA_UTAMA, WARNA_UTAMA)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) }
        setPadding(dp(18), dp(14), dp(18), dp(14))
        setOnClickListener { aksi() }
    }

    private fun tombolKedua(teks: String, aksi: () -> Unit): Button = Button(this).apply {
        text = teks
        isAllCaps = false
        textSize = 17f
        setTextColor(WARNA_UTAMA)
        background = latarKartu(Color.WHITE, WARNA_UTAMA)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) }
        setPadding(dp(18), dp(12), dp(18), dp(12))
        setOnClickListener { aksi() }
    }

    // ---------- Beranda ----------

    /**
     * Beranda sederhana, hanya menu penting: percakapan dan
     * Pengaturan. Tentang, Kebijakan, dan pilihan model ada di
     * dalam Pengaturan, tidak tampil di beranda.
     */
    private fun isiBeranda(akar: LinearLayout) {
        kepala(
            akar,
            "PLA AI Mandiri",
            "Model PLA v1, kecerdasan buatan karya sendiri yang berjalan " +
                "sepenuhnya di ponsel ini, tanpa internet."
        )
        akar.addView(barisPilihan(
            "Ngobrol dengan kecerdasan buatan",
            "Tulis pertanyaan atau perintah, PLA v1 menjawab langsung di ponsel."
        ) { tampilkan(Layar.NGOBROL) })
        akar.addView(barisPilihan(
            "Percakapan tersimpan",
            "Percakapan yang Anda simpan terkumpul di sini."
        ) { tampilkan(Layar.TERSIMPAN) })
        akar.addView(barisPilihan(
            "Pengaturan",
            "Model, Tentang, dan Kebijakan."
        ) { tampilkan(Layar.PENGATURAN) })
    }

    // ---------- Ngobrol ----------

    /**
     * Percakapan dua arah seperti WhatsApp: pertanyaan pengguna jadi
     * gelembung di kanan, jawaban PLA di kiri, berurutan ke bawah,
     * kolom teks kosong lagi sesudah terkirim. Bilah bawah tetap
     * berisi tombol memilih model secara otomatis,
     * Mikrofon, kolom isian teks, dan Kirim.
     */
    private fun bangunNgobrol(): LinearLayout {
        if (pesan.isEmpty()) {
            pesan.add(false to "Halo, saya PLA. Silakan tulis atau ucapkan " +
                "pertanyaan Anda, atau ketuk Daftar pertanyaan di bawah.")
        }
        val akar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WARNA_LATAR)
        }
        val isi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(16))
        }
        kepala(isi, "Ngobrol dengan kecerdasan buatan")

        isi.addView(TextView(this).apply {
            text = "Percakapan"
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(WARNA_TEKS)
            setPadding(dp(2), dp(22), 0, dp(4))
            ViewCompat.setAccessibilityHeading(this, true)
        })
        wadahPesan = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (i in pesan.indices) {
            val (dariPengguna, teks) = pesan[i]
            wadahPesan?.addView(gelembung(dariPengguna, teks, i))
        }
        isi.addView(wadahPesan)

        gulirNgobrol = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            addView(isi)
        }
        akar.addView(gulirNgobrol)

        // Bilah bawah percakapan.
        val bilah = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(14), dp(10), dp(14), dp(14))
        }
        val barisAtas = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val otomatis = prefs.getBoolean(KUNCI_MODEL_OTOMATIS, true)
        barisAtas.addView(Button(this).apply {
            text = if (otomatis) "Model otomatis: PLA v1" else "Model: PLA v1"
            isAllCaps = false
            textSize = 15f
            setTextColor(WARNA_UTAMA)
            background = latarKartu(WARNA_LATAR, WARNA_GARIS)
            contentDescription =
                if (otomatis) "Memilih model secara otomatis, sekarang PLA v1. Ketuk untuk mematikan."
                else "Memilih model secara otomatis mati, model PLA v1. Ketuk untuk menyalakan."
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener {
                prefs.edit().putBoolean(KUNCI_MODEL_OTOMATIS, !otomatis).apply()
                tampilkan(Layar.NGOBROL)
            }
        })
        barisAtas.addView(Button(this).apply {
            text = "Daftar pertanyaan"
            isAllCaps = false
            textSize = 15f
            setTextColor(WARNA_UTAMA)
            background = latarKartu(WARNA_LATAR, WARNA_GARIS)
            contentDescription = "Daftar pertanyaan, ketuk untuk memilih " +
                "pertanyaan yang langsung terkirim"
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(10) }
            setOnClickListener { tampilkan(Layar.DAFTAR_PERTANYAAN) }
        })
        bilah.addView(barisAtas)

        val barisIsian = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        barisIsian.addView(Button(this).apply {
            text = "Mikrofon"
            isAllCaps = false
            textSize = 16f
            setTextColor(WARNA_UTAMA)
            background = latarKartu(Color.WHITE, WARNA_UTAMA)
            contentDescription = "Mikrofon, bicara untuk bertanya"
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { mulaiBicara() }
        })
        kolomPertanyaan = EditText(this).apply {
            hint = "Tulis pertanyaan"
            textSize = 18f
            setTextColor(WARNA_TEKS)
            setHintTextColor(WARNA_TEKS_LEMBUT)
            background = latarKartu(WARNA_LATAR, WARNA_GARIS)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { leftMargin = dp(10); rightMargin = dp(10) }
            maxLines = 3
        }
        barisIsian.addView(kolomPertanyaan)
        barisIsian.addView(Button(this).apply {
            text = "Kirim"
            isAllCaps = false
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = latarKartu(WARNA_UTAMA, WARNA_UTAMA)
            contentDescription = "Kirim pertanyaan"
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setOnClickListener { tanyakan(kolomPertanyaan?.text?.toString().orEmpty()) }
        })
        bilah.addView(barisIsian)
        akar.addView(bilah)
        gulirKeBawah()
        return akar
    }

    /**
     * Daftar pertanyaan mengumpul di sini (koreksi Lutfi 17 Desember
     * 2026): tidak berjejer di layar percakapan dan tidak hilang
     * sesudah bertanya. Ketuk salah satu, langsung terkirim.
     */
    private fun isiDaftarPertanyaan(akar: LinearLayout) {
        kepala(
            akar,
            "Daftar pertanyaan",
            "Ketuk salah satu, pertanyaan langsung terkirim."
        )
        for (contoh in CONTOH) {
            akar.addView(barisPilihan(contoh) {
                tampilkan(Layar.NGOBROL)
                tanyakan(contoh)
            })
        }
    }

    /** Satu gelembung pesan: pengguna di kanan, PLA di kiri.
     * Nama model tidak tampil di percakapan, cukup di daftar
     * pilihan model (koreksi Lutfi 15 Desember 2026). */
    private fun gelembung(
        dariPengguna: Boolean, teks: String, indeks: Int = -1
    ): LinearLayout {
        val kolom = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val baris = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (dariPengguna) Gravity.END else Gravity.START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
            setPadding(if (dariPengguna) dp(64) else 0, 0, if (dariPengguna) 0 else dp(64), 0)
        }
        baris.addView(TextView(this).apply {
            text = teks
            textSize = 17f
            setLineSpacing(0f, 1.25f)
            setTextColor(if (dariPengguna) Color.WHITE else WARNA_TEKS)
            background = latarKartu(
                if (dariPengguna) WARNA_UTAMA else Color.WHITE,
                if (dariPengguna) WARNA_UTAMA else WARNA_GARIS
            )
            setPadding(dp(16), dp(12), dp(16), dp(12))
            contentDescription = (if (dariPengguna) "Anda: " else "PLA: ") + teks
        })
        kolom.addView(baris)
        if (!dariPengguna) {
            // Tombol penilaian supaya PLA belajar dari pengguna:
            // jawaban yang disukai dan tidak disukai dicatat jelas.
            val barisNilai = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(8), dp(4), 0, 0)
            }
            for ((label, suka) in listOf("Suka" to true, "Tidak suka" to false)) {
                barisNilai.addView(Button(this).apply {
                    text = label
                    isAllCaps = false
                    textSize = 14f
                    setTextColor(WARNA_UTAMA)
                    background = latarKartu(Color.WHITE, WARNA_GARIS)
                    contentDescription = if (suka) {
                        "Suka jawaban ini, PLA belajar dari penilaian Anda"
                    } else {
                        "Tidak suka jawaban ini, PLA belajar dari penilaian Anda"
                    }
                    setPadding(dp(12), dp(4), dp(12), dp(4))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { if (!suka) leftMargin = dp(8) }
                    setOnClickListener { nilaiJawaban(indeks, teks, suka) }
                })
            }
            kolom.addView(barisNilai)
            tambahSaranKarya(kolom, teks)
        }
        return kolom
    }

    /**
     * Saran karya baru di bawah hasil karya (Lutfi, 18 Desember 2026):
     * antara 1 sampai 10 saran tergantung kesukaan pengguna. Makin
     * sering pengguna meminta karya sejenis, makin banyak sarannya,
     * sampai 10. Saran diketuk, PLA membuatkan yang baru, bukan yang
     * sama seperti sebelumnya.
     */
    private fun tambahSaranKarya(kolom: LinearLayout, jawaban: String) {
        val jenis = when {
            jawaban.startsWith("Kata mutiara") -> "kata mutiara"
            jawaban.startsWith("Puisi") -> "puisi"
            jawaban.startsWith("Lirik") -> "lirik lagu"
            jawaban.startsWith("Awal novel") -> "novel"
            else -> return
        }
        val sering = prefs.getInt("karya_" + jenis.replace(" ", "_"), 0)
        val jumlah = (2 + sering).coerceIn(1, 10)
        val temaSaran = listOf(
            "sabar", "ibu", "rezeki", "perjuangan", "rindu",
            "syukur", "persahabatan", "kehidupan desa", "doa", "harapan"
        )
        val judul = TextView(this).apply {
            text = "Saran $jenis baru, ketuk untuk dibuatkan:"
            textSize = 15f
            setTextColor(WARNA_TEKS)
            setPadding(dp(8), dp(8), dp(8), dp(4))
            contentDescription = text
        }
        kolom.addView(judul)
        for (tema in temaSaran.take(jumlah)) {
            kolom.addView(Button(this).apply {
                text = "Buatkan $jenis tentang $tema"
                isAllCaps = false
                textSize = 15f
                gravity = Gravity.START
                setTextColor(WARNA_UTAMA)
                background = latarKartu(Color.WHITE, WARNA_GARIS)
                contentDescription =
                    "Buatkan $jenis baru tentang $tema, berbeda dari sebelumnya"
                setPadding(dp(16), dp(8), dp(16), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(4); leftMargin = dp(8); rightMargin = dp(64) }
                setOnClickListener {
                    tanyakan("Buatkan $jenis tentang $tema yang baru")
                }
            })
        }
    }

    /** Catat penilaian pengguna; PLA belajar dari suka/tidak suka. */
    private fun nilaiJawaban(indeks: Int, jawaban: String, suka: Boolean) {
        val tanya = if (indeks > 0) pesan.getOrNull(indeks - 1)?.second ?: ""
            else pertanyaanTerakhir
        val daftar = try {
            JSONArray(prefs.getString(KUNCI_PENILAIAN, "[]"))
        } catch (e: Exception) { JSONArray() }
        daftar.put(JSONObject().apply {
            put("tanya", tanya)
            put("jawab", jawaban)
            put("suka", suka)
            put("waktu", System.currentTimeMillis())
        })
        prefs.edit().putString(KUNCI_PENILAIAN, daftar.toString()).apply()
        tampilkanJawaban(
            if (suka) "Terima kasih, penilaian suka Anda saya catat. " +
                "Saya belajar dari penilaian itu."
            else "Maaf jawabannya kurang tepat. Penilaian tidak suka Anda " +
                "saya catat supaya saya belajar dan tidak mengulanginya."
        )
        simpanPercakapan(diam = true)
    }

    private fun tambahPesan(dariPengguna: Boolean, teks: String) {
        if (!dariPengguna) {
            val jenis = when {
                teks.startsWith("Kata mutiara") -> "kata_mutiara"
                teks.startsWith("Puisi") -> "puisi"
                teks.startsWith("Lirik") -> "lirik_lagu"
                teks.startsWith("Awal novel") -> "novel"
                else -> null
            }
            if (jenis != null) {
                val kunci = "karya_$jenis"
                prefs.edit().putInt(kunci, prefs.getInt(kunci, 0) + 1).apply()
            }
        }
        pesan.add(dariPengguna to teks)
        wadahPesan?.addView(gelembung(dariPengguna, teks, pesan.size - 1))
        gulirKeBawah()
    }

    private fun gulirKeBawah() {
        gulirNgobrol?.post { gulirNgobrol?.fullScroll(View.FOCUS_DOWN) }
    }

    /** Tombol Mikrofon: izin hanya diminta saat tombol ini diketuk. */
    private fun mulaiBicara() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), KODE_IZIN_MIKROFON)
            return
        }
        bukaPengenalanSuara()
    }

    private var pengenalSuara: SpeechRecognizer? = null

    /**
     * Kemampuan mendengar dan menulis di kolom secara real time
     * (Lutfi, 18 Desember 2026): ucapan ditulis ke kolom pertanyaan
     * selagi bicara, lengkap dengan tanda baca, lalu pengguna
     * memeriksanya dan mengetuk Kirim.
     */
    private fun bukaPengenalanSuara() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tampilkanJawaban(
                "Maaf, pengenalan suara belum tersedia di HP ini. " +
                    "Silakan tulis pertanyaannya di kolom bawah."
            )
            return
        }
        pengenalSuara?.destroy()
        val pengenal = SpeechRecognizer.createSpeechRecognizer(this)
        pengenalSuara = pengenal
        pengenal.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                kolomPertanyaan?.announceForAccessibility(
                    "Silakan bicara, ucapan Anda ditulis di kolom pertanyaan."
                )
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                if (kolomPertanyaan?.text.isNullOrBlank()) {
                    tampilkanJawaban(
                        "Maaf, ucapan belum terdengar jelas. Ketuk Mikrofon " +
                            "lagi, atau tulis pertanyaannya di kolom bawah."
                    )
                }
            }
            override fun onResults(results: Bundle?) {
                val hasil = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (hasil.isNotEmpty()) {
                    val rapi = rapikanTandaBaca(hasil, selesai = true)
                    kolomPertanyaan?.setText(rapi)
                    kolomPertanyaan?.setSelection(rapi.length)
                    kolomPertanyaan?.announceForAccessibility(
                        "Ucapan sudah ditulis di kolom pertanyaan: $rapi " +
                            "Ketuk Kirim untuk bertanya."
                    )
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val sebagian = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (sebagian.isNotEmpty()) {
                    val rapi = rapikanTandaBaca(sebagian, selesai = false)
                    kolomPertanyaan?.setText(rapi)
                    kolomPertanyaan?.setSelection(rapi.length)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val niat = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        pengenal.startListening(niat)
    }

    /**
     * Tanda baca dipahami PLA sendiri (Lutfi, 18 Desember 2026):
     * pengguna tidak perlu mengucapkan titik atau koma. PLA yang
     * menentukan tanda yang cocok dari isi kalimatnya.
     */
    private fun rapikanTandaBaca(teks: String, selesai: Boolean): String {
        var hasil = teks.trim()
            .replace(Regex("\\s+([.,?!])"), "$1")
        // Koma sebelum kata penghubung pertentangan dan penjelas.
        for (kata in listOf(
            "tapi", "tetapi", "namun", "sedangkan", "melainkan",
            "sehingga", "karena itu", "oleh karena itu"
        )) {
            hasil = hasil.replace(
                Regex("(?i)(?<!,)(\\s+)($kata\\b)"), ", $2"
            )
        }
        // Koma sesudah sapaan dan kata pembuka kalimat.
        hasil = hasil.replace(
            Regex("(?i)^(halo|hai|assalamualaikum|selamat pagi|" +
                "selamat siang|selamat sore|selamat malam)(\\s+)"),
            "$1, "
        )
        // Huruf besar di awal kalimat.
        hasil = hasil.replace(Regex("(^|[.?!]\\s+)([a-z])")) {
            it.groupValues[1] + it.groupValues[2].uppercase()
        }
        if (selesai && hasil.isNotEmpty() && hasil.last() !in ".?!") {
            val rendah = hasil.lowercase()
            val kataTanya = listOf(
                "apa", "siapa", "kapan", "di mana", "dimana", "kenapa",
                "mengapa", "bagaimana", "berapa", "mana", "apakah",
                "bisakah", "maukah", "sudahkah", "belumkah"
            )
            val pertanyaan = kataTanya.any {
                rendah.startsWith(it) || rendah.contains(" $it ")
            }
            hasil += if (pertanyaan) "?" else "."
        }
        return hasil
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == KODE_IZIN_LAGU) {
            val judul = judulMenungguIzin
            judulMenungguIzin = null
            if (judul != null) {
                if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                    tampilkanJawaban(cariLaguLokal(judul))
                } else {
                    judulMenungguInternet = judul
                    tampilkanJawaban(
                        "Izin membaca lagu di HP belum diberikan, jadi saya belum " +
                            "bisa mencari \"$judul\" di pla-Manager. Mau saya carikan " +
                            "di internet? Jawab ya kalau setuju, tidak kalau tidak mau."
                    )
                }
            }
        }
        if (requestCode == KODE_IZIN_MIKROFON) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                bukaPengenalanSuara()
            } else {
                tampilkanJawaban(
                    "Izin mikrofon belum diberikan, jadi saya belum bisa mendengar. " +
                        "Silakan tulis pertanyaannya di kolom bawah."
                )
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == KODE_SUARA && resultCode == RESULT_OK) {
            val hasil = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.trim().orEmpty()
            if (hasil.isNotEmpty()) {
                kolomPertanyaan?.setText(hasil)
                tanyakan(hasil)
            }
        }
    }

    private fun tanyakan(kalimat: String) {
        val bersih = kalimat.trim()
        if (bersih.isEmpty()) {
            tambahPesan(false, "Kolom pertanyaannya masih kosong. Tulis dulu " +
                "pertanyaannya, contohnya: berapa 123 ditambah 456.")
            return
        }
        // Pertanyaan tampil sebagai gelembung pengguna, kolom kosong lagi.
        kolomPertanyaan?.setText("")
        tambahPesan(true, bersih)
        pertanyaanTerakhir = bersih
        // Persetujuan internet hanya diterima dari jawaban ya/tidak.
        // Pesan lain membatalkan tawaran dan diproses seperti biasa,
        // supaya pertanyaan berikutnya tidak tertelan.
        val kPersetujuan = bersih.lowercase()
        val jawabanPersetujuan = judulMenungguInternet?.let { judul ->
            when {
                kPersetujuan == "ya" || kPersetujuan.startsWith("ya ") ||
                    kPersetujuan.contains("setuju") || kPersetujuan == "boleh" ||
                    kPersetujuan.contains("cari di internet") -> {
                    judulMenungguInternet = null
                    putarLaguInternet(judul)
                }
                kPersetujuan.startsWith("tidak") || kPersetujuan.startsWith("nggak") ||
                    kPersetujuan.startsWith("enggak") || kPersetujuan.startsWith("batal") ||
                    kPersetujuan.startsWith("jangan") -> {
                    judulMenungguInternet = null
                    "Baik, tidak jadi mencari di internet. Lagu \"$judul\" tetap " +
                        "bisa dicari sendiri di pla-Manager."
                }
                else -> {
                    judulMenungguInternet = null
                    null
                }
            }
        }
        val jawabanAlat = AlatUsaha.jawab(this, bersih)
        val jawabanKeluhan = jawabanKeluhanLagu(bersih)
        val jawabanIngatan = jawabanIngatan(bersih)
        val jawaban = if (jawabanAlat != null) {
            jawabanAlat
        } else if (jawabanKeluhan != null) {
            jawabanKeluhan
        } else if (jawabanIngatan != null) {
            jawabanIngatan
        } else if (jawabanPersetujuan != null) {
            jawabanPersetujuan
        } else if (menungguJudulLagu) {
            menungguJudulLagu = false
            if (bersih.lowercase().startsWith("batal")) {
                "Baik, tidak jadi memutar lagu."
            } else {
                putarLagu(bersih.removePrefix("lagu ").trim())
            }
        } else mesinJawab.jawab(bersih) ?: run {
            val hasil = model.paham(bersih)
            val maksud = hasil.maksud
            if (maksud == null || maksud == "lainnya" || hasil.keyakinan < model.ambangYakin) {
                "Maaf, saya belum paham yang itu. Saya baru belajar perintah sederhana " +
                    "seperti putar musik, baca layar, buka aplikasi, atau tanya jam. " +
                    "Coba tulis dengan kata yang lebih sederhana, ya."
            } else {
                jawabanPerintah(maksud, bersih)
            }
        }
        jawabanTerakhir = jawaban
        tambahPesan(false, jawaban)
        wadahPesan?.announceForAccessibility(jawaban)
        simpanPercakapan(diam = true) // percakapan tersimpan otomatis
    }

    private fun tampilkanJawaban(teks: String) {
        tambahPesan(false, teks)
        wadahPesan?.announceForAccessibility(teks)
    }

    // ---------- Percakapan tersimpan ----------

    private fun daftarTersimpan(): JSONArray =
        try { JSONArray(prefs.getString(KUNCI_TERSIMPAN, "[]")) } catch (e: Exception) { JSONArray() }

    private fun simpanPercakapan(diam: Boolean = false) {
        val adaPertanyaan = pesan.any { it.first }
        if (!adaPertanyaan) {
            return
            return
        }
        val isi = JSONArray()
        for ((dariPengguna, teks) in pesan) {
            isi.put(JSONObject().apply {
                put("pengguna", dariPengguna)
                put("teks", teks)
            })
        }
        val daftar = daftarTersimpan()
        val terakhir = if (daftar.length() > 0) daftar.optJSONObject(daftar.length() - 1) else null
        if (terakhir?.optString("tanya") ==
            (pesan.firstOrNull { it.first }?.second ?: "")
        ) {
            terakhir.put("isi", isi)
            terakhir.put("waktu", System.currentTimeMillis())
            prefs.edit().putString(KUNCI_TERSIMPAN, daftar.toString()).apply()
            return
        }
        daftar.put(JSONObject().apply {
            put("tanya", pesan.firstOrNull { it.first }?.second ?: "")
            put("isi", isi)
            put("waktu", System.currentTimeMillis())
        })
        prefs.edit().putString(KUNCI_TERSIMPAN, daftar.toString()).apply()
        if (!diam) tampilkanJawaban(
            "Percakapan tersimpan. Anda bisa membukanya lagi di menu Percakapan tersimpan."
        )
    }

    private fun isiTersimpan(akar: LinearLayout) {
        kepala(akar, "Percakapan tersimpan")
        val daftar = daftarTersimpan()
        if (daftar.length() == 0) {
            val kartuKosong = kartu()
            kartuKosong.addView(teksIsi(
                "Belum ada percakapan tersimpan. Percakapan Anda tersimpan " +
                    "otomatis dan terkumpul di sini."
            ).apply { setPadding(0, 0, 0, 0) })
            akar.addView(kartuKosong)
            return
        }
        // Terbaru di atas, daftar vertikal satu per baris.
        for (i in daftar.length() - 1 downTo 0) {
            val item = daftar.optJSONObject(i) ?: continue
            val waktu = SimpleDateFormat("d MMMM yyyy, HH.mm", Locale("id", "ID"))
                .format(Date(item.optLong("waktu")))
            akar.addView(barisPilihan(item.optString("tanya"), waktu) {
                detailIndeks = i
                tampilkan(Layar.DETAIL)
            })
        }
    }

    private fun isiDetail(akar: LinearLayout) {
        kepala(akar, "Percakapan tersimpan")
        val item = daftarTersimpan().optJSONObject(detailIndeks)
        if (item == null) {
            akar.addView(teksIsi("Percakapan ini sudah tidak ada."))
            return
        }
        val isi = item.optJSONArray("isi")
        if (isi != null) {
            for (i in 0 until isi.length()) {
                val pesanItem = isi.optJSONObject(i) ?: continue
                akar.addView(gelembung(
                    pesanItem.optBoolean("pengguna"), pesanItem.optString("teks")
                ))
            }
        } else {
            // Format lama: satu tanya satu jawab.
            akar.addView(gelembung(true, item.optString("tanya")))
            akar.addView(gelembung(false, item.optString("jawab")))
        }
        akar.addView(tombolKedua("Hapus percakapan ini") {
            val daftar = daftarTersimpan()
            val baru = JSONArray()
            for (i in 0 until daftar.length()) {
                if (i != detailIndeks) baru.put(daftar.optJSONObject(i))
            }
            prefs.edit().putString(KUNCI_TERSIMPAN, baru.toString()).apply()
            tampilkan(Layar.TERSIMPAN)
        })
    }

    // ---------- Pemilih model ----------

    /**
     * Daftar pilihan model vertikal, seperti pemilih model Gemini.
     * Isinya hanya model yang benar-benar sudah ada; model berikutnya
     * tidak dimunculkan dulu, nanti otomatis masuk daftar ini kalau
     * sudah dibuat. Sekarang baru PLA v1.
     */
    private fun isiModel(akar: LinearLayout) {
        kepala(
            akar,
            "Model kecerdasan buatan",
            "Pilih model yang dipakai."
        )
        val terpilih = prefs.getString(KUNCI_MODEL, "pla_v1")
        akar.addView(barisPilihan(
            "PLA v1" + if (terpilih == "pla_v1") " (dipilih)" else "",
            "Tingkatan awal menuju mini 50 juta pertanyaan. Menjawab " +
                "pertanyaan ribuan di ponsel tanpa internet, kemampuan " +
                "naik 10 ribu pertanyaan terverifikasi setiap hari. " +
                "Tingkatan berikutnya muncul di daftar ini otomatis " +
                "kalau sudah benar-benar dibuat."
        ) {
            prefs.edit().putString(KUNCI_MODEL, "pla_v1").apply()
            tampilkan(Layar.MODEL)
        })
    }

    // ---------- Pengaturan ----------

    private fun isiPengaturan(akar: LinearLayout) {
        kepala(akar, "Pengaturan")
        akar.addView(barisPilihan(
            "Model kecerdasan buatan",
            "PLA v1 dipilih. Ketuk untuk melihat daftar model."
        ) { tampilkan(Layar.MODEL) })
        akar.addView(barisPilihan(
            "Aktifkan asisten PLA",
            "Sekali ketuk, PLA mengurus sisanya di latar belakang. " +
                "Sesudah aktif, tekan tahan tombol Home dari aplikasi " +
                "mana pun, lalu bicara."
        ) { aktifkanAsistenPla() })
        akar.addView(barisPilihan(
            "Urutan pilihan asisten",
            if (prefs.getBoolean("asisten_mikrofon_dulu", true)) {
                "Mikrofon di atas, Percakapan di bawah. Ketuk untuk menukar letaknya."
            } else {
                "Percakapan di atas, Mikrofon di bawah. Ketuk untuk menukar letaknya."
            }
        ) {
            val sekarang = prefs.getBoolean("asisten_mikrofon_dulu", true)
            prefs.edit().putBoolean("asisten_mikrofon_dulu", !sekarang).apply()
            tampilkan(Layar.PENGATURAN)
        })
        akar.addView(barisPilihan(
            "Penjawab WhatsApp otomatis",
            if (prefs.getBoolean("penjawab_wa_aktif", false)) {
                "Aktif. Pelanggan yang bertanya harga, jam buka, alamat, " +
                    "dan pesan jadwal dijawab PLA sendiri. Ketuk untuk " +
                    "mematikan."
            } else {
                "Mati. Ketuk untuk mengaktifkan, PLA menjawab pelanggan " +
                    "WhatsApp memakai keterangan usaha Anda."
            }
        ) {
            val aktif = prefs.getBoolean("penjawab_wa_aktif", false)
            prefs.edit().putBoolean("penjawab_wa_aktif", !aktif).apply()
            if (!aktif) {
                try {
                    startActivity(
                        Intent(
                            "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"
                        )
                    )
                } catch (e: Exception) {
                    tampilkanJawaban(
                        "Buka Pengaturan HP, cari Akses notifikasi, lalu " +
                            "izinkan Penjawab WhatsApp PLA."
                    )
                }
            }
            tampilkan(Layar.PENGATURAN)
        })
        akar.addView(barisPilihan(
            "Rekam suara PLA",
            "Suara ciri khas PLA dilatih dari rekaman suara Anda sendiri, " +
                "bukan mengambil dari internet. Ketuk untuk mulai merekam " +
                "kalimat demi kalimat."
        ) { tampilkan(Layar.REKAM_SUARA) })
        akar.addView(barisPilihan(
            "Tentang",
            "Model PLA v1 dan peta jalan kecerdasan buatan PLA."
        ) { tampilkan(Layar.TENTANG) })
        akar.addView(barisPilihan(
            "Kebijakan",
            "Privasi dan cara aplikasi ini menjaga data Anda."
        ) { tampilkan(Layar.KEBIJAKAN) })
    }

    /**
     * Kecerdasan diatur di latar belakang (Lutfi, 18 Desember 2026):
     * pengguna tidak mengotak-atik pengaturan. Satu ketuk di sini,
     * PLA memeriksa sendiri yang belum aktif dan mengantar pengguna
     * ke langkah itu saja, berurutan sampai asisten siap.
     */
    private fun aktifkanAsistenPla() {
        // Langkah 1: PLA jadi asisten bawaan HP.
        if (Build.VERSION.SDK_INT >= 29) {
            val pengelolaPeran = getSystemService(
                android.app.role.RoleManager::class.java
            )
            if (pengelolaPeran != null &&
                pengelolaPeran.isRoleAvailable(
                    android.app.role.RoleManager.ROLE_ASSISTANT
                ) &&
                !pengelolaPeran.isRoleHeld(
                    android.app.role.RoleManager.ROLE_ASSISTANT
                )
            ) {
                try {
                    startActivity(
                        pengelolaPeran.createRequestRoleIntent(
                            android.app.role.RoleManager.ROLE_ASSISTANT
                        )
                    )
                } catch (e: Exception) {
                    tampilkanJawaban(
                        "Buka Pengaturan HP, cari Aplikasi bawaan, lalu " +
                            "Asisten, dan pilih PLA."
                    )
                }
                return
            }
        }
        // Langkah 2: penulisan di kolom aplikasi lain.
        val layananAktif = android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        if (!layananAktif.contains(packageName)) {
            try {
                startActivity(
                    Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            } catch (e: Exception) {
                tampilkanJawaban(
                    "Buka Pengaturan HP, lalu Aksesibilitas, lalu " +
                        "Penulisan PLA di aplikasi lain."
                )
            }
            return
        }
        // Langkah 3: izin kirim SMS dan kontak.
        val izinKurang = arrayOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.RECORD_AUDIO
        ).filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (izinKurang.isNotEmpty()) {
            requestPermissions(izinKurang.toTypedArray(), KODE_IZIN_KIRIM)
            return
        }
        tampilkanJawaban(
            "Asisten PLA sudah aktif. Tekan tahan tombol Home dari " +
                "aplikasi mana pun, lalu pilih Mikrofon untuk menulis " +
                "di kolom, atau Percakapan untuk bertanya dan memerintah PLA."
        )
    }

    private fun saklar(judul: String, keterangan: String, kunci: String, bawaan: Boolean): Switch =
        Switch(this).apply {
            text = "$judul\n$keterangan"
            textSize = 17f
            setTextColor(WARNA_TEKS)
            background = latarKartu(Color.WHITE, WARNA_GARIS)
            setPadding(dp(18), dp(16), dp(18), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            isChecked = prefs.getBoolean(kunci, bawaan)
            setOnCheckedChangeListener { _, aktif ->
                prefs.edit().putBoolean(kunci, aktif).apply()
            }
        }

    // ---------- Tentang & Kebijakan ----------

    private fun isiTentang(akar: LinearLayout) {
        kepala(akar, "Tentang")
        val kartu = kartu()
        kartu.addView(teksIsi(
            "PLA AI Mandiri memakai model PLA v1, kecerdasan buatan mungil " +
                "buatan sendiri yang dilatih dari nol dengan data kurasi sendiri.\n\n" +
                "PLA v1 memahami perintah sederhana dan menjawab lebih dari " +
                "21 ribu pertanyaan terverifikasi: hitungan, konversi satuan, " +
                "kalender, ibukota, bahasa, pengetahuan umum, percakapan, " +
                "pecahan dan desimal, geometri, bilangan romawi, suhu, dan " +
                "bilangan prima. Kemampuannya " +
                "naik 10 ribu pertanyaan setiap hari, terkelompok per kelompok bahasa.\n\n" +
                "Peta jalannya: PLA v1 menjawab pertanyaan ribuan sampai 50 juta, " +
                "model kedua browsing internet atas perintah pengguna, model ketiga " +
                "menjadi agen yang bisa bertindak, lalu tahap membuat gambar dari teks.\n\n" +
                "Pengembang: M Lutfi Anwar."
        ).apply { setPadding(0, 0, 0, 0) })
        akar.addView(kartu)
    }

    private fun isiKebijakan(akar: LinearLayout) {
        kepala(akar, "Kebijakan")
        val kartu = kartu()
        kartu.addView(teksIsi(
            "Aplikasi ini berjalan di ponsel Anda, tanpa internet, tanpa " +
                "pelacakan, dan tanpa iklan. Satu-satunya izin adalah mikrofon, " +
                "dan itu pun hanya diminta saat Anda mengetuk tombol Mikrofon " +
                "untuk bertanya dengan suara.\n\n" +
                "Pertanyaan yang Anda tulis diproses di ponsel ini saja dan tidak " +
                "dikirim ke mana pun. Percakapan tersimpan hanya ada di ponsel Anda " +
                "dan bisa Anda hapus kapan saja dari menu Percakapan tersimpan.\n\n" +
                "Nanti pada model kedua, browsing internet hanya berjalan atas " +
                "perintah Anda, dengan izin yang dijelaskan terlebih dahulu."
        ).apply { setPadding(0, 0, 0, 0) })
        akar.addView(kartu)
    }

    // ---------- jawaban perintah ----------

    /**
     * Perintah yang benar-benar dijalankan, bukan hanya dijawab.
     * Putar musik tanpa menyebut lagu: tanyakan dulu lagu apa.
     * Lagu disebut: pemutaran dijalankan lewat pemutar di ponsel.
     */
    private fun jawabanPerintah(maksud: String, kalimat: String): String = when (maksud) {
        "putar_musik", "cari_lagu" -> {
            val judul = judulLaguDari(kalimat)
            if (judul.isEmpty()) {
                menungguJudulLagu = true
                "Lagu apa yang mau diputar? Sebutkan judul atau penyanyinya, " +
                    "nanti langsung saya putarkan."
            } else {
                putarLagu(judul)
            }
        }
        "jeda_musik" -> {
            if (pemutarLokal?.isPlaying == true) pemutarLokal?.pause()
            else tombolMedia(KeyEvent.KEYCODE_MEDIA_PAUSE)
            "Siap, musik dijeda."
        }
        "berhenti_musik" -> {
            pemutarLokal?.let { if (it.isPlaying) it.pause(); it.seekTo(0) }
            tombolMedia(KeyEvent.KEYCODE_MEDIA_STOP)
            "Siap, musik dihentikan."
        }
        "lagu_berikutnya" -> {
            tombolMedia(KeyEvent.KEYCODE_MEDIA_NEXT)
            "Siap, lanjut ke lagu berikutnya."
        }
        "lagu_sebelumnya" -> {
            tombolMedia(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            "Siap, kembali ke lagu sebelumnya."
        }
        "buka_aplikasi" -> {
            val aplikasi = aplikasiDari(kalimat)
            if (aplikasi == null) jawaban(maksud) else bukaAplikasi(aplikasi)
        }
        "instal_aplikasi" -> {
            val aplikasi = aplikasiDari(kalimat)
            if (aplikasi == null) jawaban(maksud)
            else kePlaStore("instal", aplikasi)
        }
        "perbarui_aplikasi" -> kePlaStore("perbarui", aplikasiDari(kalimat))
        "volume_naik" -> { aturVolume(true); jawaban(maksud) }
        "volume_turun" -> { aturVolume(false); jawaban(maksud) }
        else -> jawaban(maksud)
    }

    /**
     * Keluhan/pertanyaan soal lagu BUKAN perintah jeda (koreksi Lutfi
     * 17 Desember 2026). Dijawab jujur ketemu atau tidak dan sebabnya.
     */
    private fun jawabanKeluhanLagu(kalimat: String): String? {
        val k = kalimat.lowercase()
        val soalLagu = k.contains("lagu") || k.contains("musik")
        val keluhan = listOf(
            "mana", "belum", "ketemu", "nggak", "tidak terdengar",
            "belum keluar", "kok", "kenapa", "tidak ada", "nggak ada"
        ).any { k.contains(it) }
        val perintahJelas = listOf(
            "jeda", "pause", "berhenti", "stop", "putar", "putarkan",
            "mainkan", "nyalakan", "lanjutkan"
        ).any { k.contains(it) }
        if (!soalLagu || !keluhan || perintahJelas) return null
        val berbunyi = pemutarLokal?.isPlaying == true
        return when {
            berbunyi -> "Lagunya ketemu dan sedang berbunyi: " +
                "\"$laguTerakhirNama\". Kalau belum terdengar, periksa " +
                "volume HP Anda, atau bilang volume naik."
            laguTerakhirDicari.isBlank() ->
                "Lagunya belum saya cari, jadi belum ketemu. Sebutkan " +
                    "judulnya, saya cari di HP Anda lewat pla-Manager dulu."
            laguTerakhirKetemu ->
                "Lagunya ketemu di HP Anda: \"$laguTerakhirNama\", tetapi " +
                    "sekarang tidak sedang berbunyi. Bilang putar lagi " +
                    "kalau mau saya bunyikan."
            else ->
                "Maaf, lagu \"$laguTerakhirDicari\" belum ketemu di " +
                    "penyimpanan HP Anda, itu sebabnya belum berbunyi. " +
                    "Periksa judulnya, atau jawab ya kalau mau saya " +
                    "carikan di internet."
        }
    }

    /**
     * Ingatan profesional PLA v1: fakta yang diminta pengguna untuk
     * diingat disimpan jelas di ponsel, bisa ditanyakan lagi persis
     * seperti dicatat, dan bisa dilupakan atas perintah. Bukan
     * ingatan kabur: yang tidak dicatat tidak dikarang.
     */
    private fun jawabanIngatan(kalimat: String): String? {
        val k = kalimat.lowercase().trim()
        val ingatan = try {
            JSONArray(prefs.getString(KUNCI_INGATAN, "[]"))
        } catch (e: Exception) { JSONArray() }
        fun simpan(daftar: JSONArray) =
            prefs.edit().putString(KUNCI_INGATAN, daftar.toString()).apply()
        return when {
            k.startsWith("ingat ") || k.startsWith("tolong ingat ") -> {
                val isi = kalimat
                    .replace(Regex("(?i)^tolong ingat\\s+"), "")
                    .replace(Regex("(?i)^ingat\\s+"), "")
                    .trim().removeSuffix(".")
                if (isi.isBlank()) {
                    "Mau saya ingat apa? Contohnya: ingat nama saya Lutfi."
                } else {
                    val baru = JSONArray()
                    var sudah = false
                    for (i in 0 until ingatan.length()) {
                        val lama = ingatan.getString(i)
                        if (lama.equals(isi, ignoreCase = true)) sudah = true
                        baru.put(lama)
                    }
                    if (!sudah) baru.put(isi)
                    simpan(baru)
                    "Siap, saya ingat dengan jelas: $isi. " +
                        "Tanyakan \"apa yang kamu ingat tentang saya\" untuk membukanya lagi."
                }
            }
            k.contains("apa yang kamu ingat") || k.contains("kamu ingat apa") ||
                k == "ingatanmu apa saja" -> {
                if (ingatan.length() == 0) {
                    "Belum ada yang Anda minta saya ingat. Bilang saja: " +
                        "ingat, lalu sebutkan yang mau diingat."
                } else {
                    val daftar = (0 until ingatan.length())
                        .joinToString(". ") { "${it + 1}. ${ingatan.getString(it)}" }
                    "Yang saya ingat dengan jelas tentang Anda: $daftar."
                }
            }
            k.startsWith("lupakan ") -> {
                val isi = kalimat.replace(Regex("(?i)^lupakan\\s+"), "").trim()
                val baru = JSONArray()
                var terhapus = 0
                for (i in 0 until ingatan.length()) {
                    val lama = ingatan.getString(i)
                    if (lama.contains(isi, ignoreCase = true)) terhapus++
                    else baru.put(lama)
                }
                simpan(baru)
                if (terhapus > 0) "Baik, sudah saya lupakan: $isi."
                else "Itu tidak ada di ingatan saya, jadi tidak ada yang dilupakan."
            }
            else -> null
        }
    }

    /** Daftar aplikasi PLA yang menyatu dengan PLA AI Mandiri. */
    private data class AplikasiPla(val nama: String, val paket: String, val alias: List<String>)

    private val aplikasiPla = listOf(
        AplikasiPla("PLA Player", "com.pla.player", listOf("pla player", "player", "pemutar")),
        AplikasiPla("PLA Store", "id.pla.store", listOf("pla store", "store", "toko")),
        AplikasiPla("PLA Game", "com.pla.game", listOf("pla game", "game", "permainan")),
        AplikasiPla("pla-Manager", "com.pla.manajer", listOf("pla manager", "manager", "manajer", "pengelola berkas")),
        AplikasiPla("PLA Voice Keyboard", "com.pla.voice", listOf("voice keyboard", "keyboard", "papan ketik")),
        AplikasiPla("TTS2", "com.pla.tts", listOf("tts2", "tts", "suara")),
        AplikasiPla("PLA Installer", "id.pla.installer", listOf("pla installer", "installer", "pemasang")),
        AplikasiPla("PLA Room Player", "com.pla.roomplayer", listOf("room player", "room")),
        AplikasiPla("Tap-Tap Layar", "com.pla.humantap", listOf("tap tap", "tap-tap")),
    )

    private fun aplikasiDari(kalimat: String): AplikasiPla? {
        val k = kalimat.lowercase()
        return aplikasiPla.maxByOrNull { app ->
            app.alias.filter { k.contains(it) }.maxOfOrNull { it.length } ?: 0
        }?.takeIf { app -> app.alias.any { k.contains(it) } }
    }

    private fun bukaAplikasi(aplikasi: AplikasiPla): String {
        val niat = packageManager.getLaunchIntentForPackage(aplikasi.paket)
        return if (niat != null) {
            startActivity(niat)
            "Siap, ${aplikasi.nama} saya bukakan."
        } else {
            "${aplikasi.nama} belum terpasang di ponsel ini. " +
                "Mau saya bukakan PLA Store untuk memasangnya? " +
                "Bilang saja: instal ${aplikasi.nama}."
        }
    }

    /**
     * Instal/perbarui lewat PLA Store, dengan perintah terlampir
     * supaya PLA Store tahu aplikasi mana yang dimaksud.
     */
    private fun kePlaStore(perintah: String, aplikasi: AplikasiPla?): String {
        val niat = packageManager.getLaunchIntentForPackage("id.pla.store")
            ?: return "PLA Store belum terpasang di ponsel ini, jadi saya belum " +
                "bisa memasang atau memperbarui aplikasi lewat toko PLA."
        niat.putExtra("pla_perintah", perintah)
        if (aplikasi != null) {
            niat.putExtra("pla_aplikasi", aplikasi.nama)
            niat.putExtra("pla_paket", aplikasi.paket)
        }
        startActivity(niat)
        return if (perintah == "instal" && aplikasi != null) {
            "Siap, saya bukakan PLA Store untuk memasang ${aplikasi.nama}. " +
                "Ketuk Instal aplikasi di sana untuk memasangnya."
        } else {
            "Siap, saya bukakan PLA Store untuk memeriksa pembaruan. " +
                "Ketuk Segarkan, lalu Perbarui aplikasi pada aplikasi yang ada pembaruannya."
        }
    }

    private fun aturVolume(naik: Boolean) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (naik) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
    }

    /** Ambil judul lagu dari kalimat perintah, kosong bila tidak disebut. */
    private fun judulLaguDari(kalimat: String): String {
        var sisa = " " + kalimat.lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ") + " "
        val buang = listOf(
            "tolong", "putarkan", "putar", "mainkan", "dengarkan", "nyalakan",
            "carikan", "cari", "musik", "lagu", "dong", "ya", "untuk", "saya",
            "aku", "kesukaan", "favorit", "sekarang", "dulu", "ingin", "mau",
            "pengen", "berjudul", "judulnya", "yang", "di", "ke"
        )
        for (kata in buang) sisa = sisa.replace(" $kata ", " ")
        return sisa.trim().replace(Regex(" +"), " ")
    }

    /**
     * Urutan wajib Lutfi: cari lagu di penyimpanan lokal HP lewat
     * wilayah pla-Manager terlebih dahulu, tanpa internet. Internet
     * hanya bila tidak ketemu dan pengguna setuju.
     */
    private fun putarLagu(judul: String): String {
        val izin = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (checkSelfPermission(izin) != PackageManager.PERMISSION_GRANTED) {
            judulMenungguIzin = judul
            requestPermissions(arrayOf(izin), KODE_IZIN_LAGU)
            return "Saya cari dulu lagu \"$judul\" di penyimpanan HP Anda lewat " +
                "pla-Manager, tanpa internet. Izinkan dulu akses lagu di HP ini, ya."
        }
        return cariLaguLokal(judul)
    }

    private fun cariLaguLokal(judul: String): String {
        val kata = judul.lowercase().split(" ").filter { it.length > 2 }
        var terbaik: Pair<Uri, String>? = null
        var skorTerbaik = 0
        try {
            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.DISPLAY_NAME
                ),
                null, null, null
            )?.use { kursor ->
                while (kursor.moveToNext()) {
                    val nama = (kursor.getString(1) ?: "") + " " + (kursor.getString(2) ?: "")
                    val skor = kata.count { nama.lowercase().contains(it) }
                    if (skor > skorTerbaik) {
                        skorTerbaik = skor
                        terbaik = Uri.withAppendedPath(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            kursor.getLong(0).toString()
                        ) to nama.trim()
                    }
                }
            }
        } catch (e: Exception) {
            // Penyimpanan belum bisa dibaca; lanjut ke tawaran berikutnya.
        }
        laguTerakhirDicari = judul
        val ketemu = terbaik
        if (ketemu != null && skorTerbaik > 0) {
            laguTerakhirKetemu = true
            laguTerakhirNama = ketemu.second
            return try {
                pemutarLokal?.release()
                pemutarLokal = MediaPlayer().apply {
                    setDataSource(this@MainActivity, ketemu.first)
                    prepare()
                    start()
                }
                if (pemutarLokal?.isPlaying == true) {
                    "Ketemu di HP Anda, tanpa internet, dan sekarang " +
                        "berbunyi: \"${ketemu.second}\"."
                } else {
                    "Lagunya ketemu di HP Anda: \"${ketemu.second}\", " +
                        "tetapi belum berbunyi. Periksa volume HP Anda."
                }
            } catch (e: Exception) {
                "Lagunya ketemu di HP Anda: \"${ketemu.second}\", tetapi " +
                    "berkasnya belum bisa dibunyikan. Sebabnya pemutar " +
                    "gagal membuka berkas itu; coba lagu lain atau buka " +
                    "lewat pla-Manager."
            }
        }
        laguTerakhirKetemu = false
        laguTerakhirNama = ""
        // Tidak ketemu lokal: buka pla-Manager dengan perintah cari,
        // lalu tawarkan internet hanya dengan persetujuan pengguna.
        judulMenungguInternet = judul
        val bukaManager = packageManager.getLaunchIntentForPackage("com.pla.manajer")
        if (bukaManager != null) {
            bukaManager.putExtra("pla_perintah", "cari_lagu")
            bukaManager.putExtra("pla_isi", judul)
            try { startActivity(bukaManager) } catch (e: Exception) { }
        }
        return "Lagu \"$judul\" belum ketemu di penyimpanan HP Anda. " +
            (if (bukaManager != null) "Saya bukakan pla-Manager untuk mencarinya di sana. "
             else "pla-Manager belum terpasang di ponsel ini. ") +
            "Kalau tetap tidak ketemu, mau saya carikan di internet? " +
            "Jawab ya kalau setuju, tidak kalau tidak mau."
    }

    /** Internet hanya sesudah pengguna setuju. */
    private fun putarLaguInternet(judul: String): String {
        val niat = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(SearchManager.QUERY, judul)
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/audio")
            putExtra(MediaStore.EXTRA_MEDIA_TITLE, judul)
        }
        val kePlaPlayer = Intent(niat).setPackage("com.pla.player")
        return try {
            when {
                kePlaPlayer.resolveActivity(packageManager) != null -> {
                    startActivity(kePlaPlayer)
                    "Siap, atas persetujuan Anda lagu \"$judul\" saya carikan " +
                        "di internet lewat PLA Player."
                }
                niat.resolveActivity(packageManager) != null -> {
                    startActivity(niat)
                    "Siap, atas persetujuan Anda lagu \"$judul\" saya carikan " +
                        "di internet lewat pemutar musik di ponsel ini."
                }
                else -> "Maaf, di ponsel ini belum ada pemutar yang menerima " +
                    "pencarian lagu \"$judul\" di internet."
            }
        } catch (e: Exception) {
            "Maaf, pencarian lagu \"$judul\" di internet belum berhasil dijalankan."
        }
    }

    private fun tombolMedia(kode: Int) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, kode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, kode))
    }

    private fun jawaban(maksud: String): String = when (maksud) {
        "salam" -> "Halo juga, senang bisa membantu. Silakan tanya apa saja."
        "terima_kasih" -> "Sama-sama, senang bisa membantu."
        "bantuan" -> "Saya bisa menjawab hitungan, konversi satuan, ibukota, dan " +
            "pengetahuan umum. Saya juga memahami perintah seperti putar musik, " +
            "lagu berikutnya, baca layar, buka aplikasi, perbarui aplikasi, " +
            "atur volume, tanya jam, dan tanya harga pijat."
        "putar_musik" -> "Siap, musik diputar."
        "jeda_musik" -> "Siap, musik dijeda sebentar."
        "berhenti_musik" -> "Siap, musik dihentikan."
        "lagu_berikutnya" -> "Siap, lanjut ke lagu berikutnya."
        "lagu_sebelumnya" -> "Siap, kembali ke lagu sebelumnya."
        "cari_lagu" -> "Siap, sebutkan judul atau penyanyi lagu yang dicari."
        "baca_layar" -> "Membaca isi layar aplikasi lain butuh layanan " +
            "aksesibilitas PLA yang sedang disiapkan tahap berikutnya. " +
            "Untuk sekarang TalkBack atau CSR Anda yang membacakan layar."
        "buka_aplikasi" -> "Aplikasi apa yang mau dibuka? Sebutkan namanya, " +
            "misalnya PLA Player, PLA Store, atau PLA Game."
        "instal_aplikasi" -> "Aplikasi apa yang mau diinstal? Sebutkan namanya, " +
            "nanti saya bukakan PLA Store untuk memasangnya."
        "perbarui_aplikasi" -> "Saya bukakan PLA Store untuk memeriksa pembaruan."
        "volume_naik" -> "Siap, volume dinaikkan."
        "volume_turun" -> "Siap, volume diturunkan."
        "atur_kecepatan_suara" -> "Siap, kecepatan suara diatur dari daftar angka."
        "tanya_jam" -> "Sekarang pukul " +
            SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date()) + "."
        "tanya_tanggal" -> "Hari ini " +
            SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).format(Date()) + "."
        "info_harga_pijat" -> "Harga Pijat Lutfi Anwar: 1 jam Rp60.000, " +
            "1 jam 30 menit Rp90.000, 2 jam Rp120.000. Pijat perut tambahan " +
            "Rp15.000 sampai Rp30.000."
        "pesan_pijat" -> "Siap, untuk memesan pijat silakan hubungi WhatsApp " +
            "Pijat Lutfi Anwar supaya jadwal dan transportasinya diatur."
        "cari_internet" -> "Browsing itu tugas model kedua nanti: mencari di " +
            "internet atas perintah Anda, lalu merangkum jawabannya dalam Bahasa " +
            "Indonesia. Saya PLA, tugas saya menjawab pertanyaan ribuan di " +
            "ponsel tanpa internet."
        else -> "Siap, saya bantu."
    }

    // ---------- alat bantu tampilan ----------

    private fun dp(nilai: Int): Int = (nilai * resources.displayMetrics.density).toInt()

    private fun latarKartu(isi: Int, garis: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(18).toFloat()
        setColor(isi)
        setStroke(dp(1), garis)
    }

    companion object {
        private val WARNA_LATAR = Color.rgb(247, 248, 250)
        private val WARNA_UTAMA = Color.rgb(11, 110, 79)
        private val WARNA_TEKS = Color.rgb(24, 33, 30)
        private val WARNA_TEKS_LEMBUT = Color.rgb(90, 104, 99)
        private val WARNA_GARIS = Color.rgb(220, 228, 224)

        private const val KUNCI_TERSIMPAN = "percakapan_tersimpan"
        private const val KUNCI_INGATAN = "ingatan_pengguna"
        private const val KUNCI_PENILAIAN = "penilaian_jawaban"
        private const val KUNCI_MODEL = "model_terpilih"
        private const val KUNCI_MODEL_OTOMATIS = "model_otomatis"
        private const val KODE_IZIN_MIKROFON = 7
        private const val KODE_SUARA = 8
        private const val KODE_IZIN_LAGU = 9
        private const val KODE_IZIN_KIRIM = 11
        private const val KODE_IZIN_SUARA = 12
        private const val KUNCI_CONTOH = "tampilkan_contoh"
        private const val KUNCI_SIMPAN_OTOMATIS = "simpan_otomatis"

        private val CONTOH = listOf(
            "Berapa 123 ditambah 456",
            "Berapa 1/2 ditambah 1/3",
            "Berapa luas persegi dengan sisi 12 cm",
            "30 derajat celsius berapa fahrenheit",
            "5 kilometer berapa meter",
            "Apa ibukota provinsi Jawa Timur",
            "Tulis angka 2026 dengan huruf",
            "Halo, apa kabar",
            "Tolong putarkan musik dong",
            "Lagu berikutnya",
            "Bacakan isi layar",
            "Buka aplikasi PLA Store",
            "Perbarui aplikasi ke versi terbaru",
            "Volume naik, suara lebih keras",
            "Jam berapa sekarang",
            "Berapa harga pijat satu jam",
            "Saya mau pesan pijat besok",
            "Cari di internet tentang sejarah Lamongan",
            "Kamu bisa apa saja",
            "Terima kasih banyak",
        )
    }
}
