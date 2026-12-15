package id.pla.aimandiri

import android.app.Activity
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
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

    private enum class Layar { BERANDA, NGOBROL, TERSIMPAN, DETAIL, MODEL, PENGATURAN, TENTANG, KEBIJAKAN }

    private lateinit var model: ModelAi
    private lateinit var mesinJawab: MesinJawab
    private var layar = Layar.BERANDA

    private var kolomPertanyaan: EditText? = null
    private var wadahPesan: LinearLayout? = null
    private var gulirNgobrol: ScrollView? = null
    // Percakapan dua arah ala WhatsApp: (dariPengguna, isi pesan).
    private val pesan = mutableListOf<Pair<Boolean, String>>()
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
        else tampilkan(if (layar == Layar.DETAIL) Layar.TERSIMPAN else Layar.BERANDA)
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
            Layar.TERSIMPAN -> isiTersimpan(akar)
            Layar.DETAIL -> isiDetail(akar)
            Layar.MODEL -> isiModel(akar)
            Layar.PENGATURAN -> isiPengaturan(akar)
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
            "Model, contoh pertanyaan, penyimpanan, Tentang, dan Kebijakan."
        ) { tampilkan(Layar.PENGATURAN) })
    }

    private fun isiPengaturan(akar: LinearLayout) {
        kepala(akar, "Pengaturan")
        akar.addView(saklar(
            "Tampilkan contoh pertanyaan",
            "Daftar contoh pertanyaan di layar Ngobrol.",
            KUNCI_CONTOH, true
        ))
        akar.addView(saklar(
            "Simpan percakapan otomatis",
            "Setiap tanya jawab langsung masuk Percakapan tersimpan.",
            KUNCI_SIMPAN_OTOMATIS, false
        ))
        akar.addView(barisPilihan(
            "Model kecerdasan buatan",
            "PLA v1 dipilih. Ketuk untuk melihat daftar model."
        ) { tampilkan(Layar.MODEL) })
        akar.addView(barisPilihan(
            "Tentang",
            "Model PLA v1 dan peta jalan kecerdasan buatan PLA."
        ) { tampilkan(Layar.TENTANG) })
        akar.addView(barisPilihan(
            "Kebijakan",
            "Privasi dan cara aplikasi ini menjaga data Anda."
        ) { tampilkan(Layar.KEBIJAKAN) })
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
                "10 ribu pertanyaan terverifikasi: hitungan, konversi satuan, " +
                "kalender, ibukota, bahasa, dan pengetahuan umum. Kemampuannya " +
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
        "baca_layar" -> "Siap, isi layar dibacakan."
        "buka_aplikasi" -> "Siap, aplikasinya dibuka."
        "instal_aplikasi" -> "Siap, aplikasi diinstal dari PLA Store."
        "perbarui_aplikasi" -> "Siap, pembaruan aplikasi diperiksa di PLA Store."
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
            "Indonesia. Saya PLA v1, tugas saya menjawab pertanyaan ribuan di " +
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
        private const val KUNCI_MODEL = "model_terpilih"
        private const val KUNCI_MODEL_OTOMATIS = "model_otomatis"
        private const val KODE_IZIN_MIKROFON = 7
        private const val KODE_SUARA = 8
        private const val KUNCI_CONTOH = "tampilkan_contoh"
        private const val KUNCI_SIMPAN_OTOMATIS = "simpan_otomatis"

        private val CONTOH = listOf(
            "Berapa 123 ditambah 456",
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
