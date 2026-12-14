package id.pla.aimandiri

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PLA AI Mandiri — aplikasi uji coba model AI mungil buatan sendiri.
 * Semua teks Bahasa Indonesia, pilihan berupa daftar vertikal satu per
 * baris, ramah TalkBack/CSR. Model berjalan penuh di ponsel.
 */
class MainActivity : Activity() {

    private lateinit var model: ModelAi
    private lateinit var mesinJawab: MesinJawab
    private lateinit var kolomKalimat: EditText
    private lateinit var teksHasil: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = ModelAi(assets.open("model.json").bufferedReader().readText())
        mesinJawab = MesinJawab(assets.open("pengetahuan.json").bufferedReader().readText())

        val akar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        akar.addView(TextView(this).apply {
            text = "PLA AI Mandiri — Model PLA v1"
            textSize = 26f
            ViewCompat.setAccessibilityHeading(this, true)
        })
        akar.addView(TextView(this).apply {
            text = "Model PLA v1, AI mungil buatan sendiri yang dilatih dari nol. " +
                "Bisa memahami perintah sederhana dan menjawab lebih dari 10.000 " +
                "pertanyaan terverifikasi: hitungan, konversi satuan, kalender, " +
                "ibukota, dan pengetahuan umum. Semua diproses di ponsel ini, " +
                "tanpa internet. Tulis pertanyaan atau perintah, lalu ketuk tombol Tanyakan ke AI."
            textSize = 16f
        })

        kolomKalimat = EditText(this).apply {
            hint = "Tulis pertanyaan di sini, contoh: berapa 123 ditambah 456"
            contentDescription = "Kolom pertanyaan untuk AI PLA v1"
            textSize = 18f
        }
        akar.addView(kolomKalimat)

        akar.addView(Button(this).apply {
            text = "Tanyakan ke AI"
            textSize = 18f
            setOnClickListener { tanyakan(kolomKalimat.text.toString()) }
        })

        teksHasil = TextView(this).apply {
            text = "Hasil pemahaman AI akan muncul di sini."
            textSize = 18f
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        akar.addView(teksHasil)

        akar.addView(TextView(this).apply {
            text = "Contoh perintah, ketuk satu untuk mencobanya:"
            textSize = 16f
            ViewCompat.setAccessibilityHeading(this, true)
        })
        // Daftar vertikal: satu pilihan per baris, tidak berdampingan.
        for (contoh in CONTOH) {
            akar.addView(Button(this).apply {
                text = contoh
                textSize = 16f
                setOnClickListener {
                    kolomKalimat.setText(contoh)
                    tanyakan(contoh)
                }
            })
        }

        setContentView(ScrollView(this).apply { addView(akar) })
    }

    private fun tanyakan(kalimat: String) {
        val bersih = kalimat.trim()
        if (bersih.isEmpty()) {
            tampilkan("Kolomnya masih kosong. Tulis pertanyaan dulu, contoh: berapa 123 ditambah 456.")
            return
        }
        mesinJawab.jawab(bersih)?.let { jawaban ->
            tampilkan(jawaban)
            return
        }
        val hasil = model.paham(bersih)
        val maksud = hasil.maksud
        if (maksud == null || maksud == "lainnya" || hasil.keyakinan < model.ambangYakin) {
            tampilkan(
                "Maaf, saya belum paham perintah itu. Saya baru belajar perintah sederhana " +
                    "seperti putar musik, baca layar, buka aplikasi, atau tanya jam. " +
                    "Coba tulis dengan kata yang lebih sederhana."
            )
            return
        }
        val persen = (hasil.keyakinan * 100).toInt()
        tampilkan("Saya paham maksudnya: ${namaMaksud(maksud)} (keyakinan $persen persen). " +
            jawaban(maksud))
    }

    private fun tampilkan(teks: String) {
        teksHasil.text = teks
        teksHasil.sendAccessibilityEvent(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
        teksHasil.announceForAccessibility(teks)
    }

    private fun namaMaksud(maksud: String): String = when (maksud) {
        "salam" -> "menyapa"
        "terima_kasih" -> "berterima kasih"
        "bantuan" -> "meminta bantuan"
        "putar_musik" -> "memutar musik"
        "jeda_musik" -> "menjeda musik"
        "berhenti_musik" -> "menghentikan musik"
        "lagu_berikutnya" -> "lagu berikutnya"
        "lagu_sebelumnya" -> "lagu sebelumnya"
        "cari_lagu" -> "mencari lagu"
        "baca_layar" -> "membaca layar"
        "buka_aplikasi" -> "membuka aplikasi"
        "instal_aplikasi" -> "menginstal aplikasi"
        "perbarui_aplikasi" -> "memperbarui aplikasi"
        "volume_naik" -> "menaikkan volume"
        "volume_turun" -> "menurunkan volume"
        "atur_kecepatan_suara" -> "mengatur kecepatan suara"
        "tanya_jam" -> "bertanya jam"
        "tanya_tanggal" -> "bertanya tanggal"
        "info_harga_pijat" -> "bertanya harga pijat"
        "pesan_pijat" -> "memesan pijat"
        "cari_internet" -> "mencari di internet"
        else -> maksud
    }

    private fun jawaban(maksud: String): String = when (maksud) {
        "salam" -> "Halo juga, senang bisa membantu."
        "terima_kasih" -> "Sama-sama, senang bisa membantu."
        "bantuan" -> "Saya bisa memahami perintah seperti putar musik, lagu berikutnya, " +
            "baca layar, buka aplikasi, instal aplikasi, perbarui aplikasi, atur volume, " +
            "tanya jam, dan tanya harga pijat."
        "putar_musik" -> "Siap, musik diputar. Di versi uji coba ini saya baru menunjukkan " +
            "pemahamannya; menyambung ke PLA Player adalah langkah berikutnya."
        "jeda_musik" -> "Siap, musik dijeda sebentar."
        "berhenti_musik" -> "Siap, musik dihentikan."
        "lagu_berikutnya" -> "Siap, lanjut ke lagu berikutnya."
        "lagu_sebelumnya" -> "Siap, kembali ke lagu sebelumnya."
        "cari_lagu" -> "Siap, sebutkan judul atau penyanyi lagu yang dicari."
        "baca_layar" -> "Siap, isi layar dibacakan."
        "buka_aplikasi" -> "Siap, aplikasi dibuka."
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
            "1 jam 30 menit Rp90.000, 2 jam Rp120.000. Pijat perut tambahan Rp15.000 sampai Rp30.000."
        "pesan_pijat" -> "Siap, untuk memesan pijat silakan hubungi WhatsApp Pijat Lutfi Anwar " +
            "supaya jadwal dan transportasinya diatur."
        "cari_internet" -> "Perintah browsing saya pahami. Tahap browsing PLA v1 sedang " +
            "disiapkan: nanti saya mencari di internet atas perintah Anda lalu merangkum " +
            "jawabannya dalam Bahasa Indonesia. Saat ini saya belum tersambung ke internet " +
            "dan belum memakai izin apa pun, jadi pencarian belum dijalankan."
        else -> ""
    }

    companion object {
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
