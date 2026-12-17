package id.pla.aimandiri

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * PLA sebagai asisten bawaan HP (Lutfi, 18 Desember 2026): tekan tahan
 * tombol Home dari aplikasi mana pun, misalnya WhatsApp, lalu bicara.
 * Ucapan ditulis secara real time ke kolom yang sedang aktif di
 * aplikasi itu, lengkap dengan tanda baca yang dipahami PLA sendiri.
 */
class LayananAsistenPla : VoiceInteractionService()

class LayananSesiAsistenPla : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        SesiAsistenPla(this)
}

/** Layanan pengenal suara PLA; pengenalan memakai mesin bawaan HP. */
class PengenalSuaraPla : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }
    override fun onCancel(listener: Callback?) {}
    override fun onStopListening(listener: Callback?) {}
}

class SesiAsistenPla(context: android.content.Context) :
    VoiceInteractionSession(context) {

    private enum class Cara { BELUM_PILIH, MIKROFON, PERCAKAPAN }

    private var cara = Cara.BELUM_PILIH
    private var wadah: LinearLayout? = null
    private var status: TextView? = null
    private var pengenal: SpeechRecognizer? = null
    private var teksAwalKolom: String = ""

    override fun onCreateContentView(): View {
        wadah = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 40, 48, 40)
        }
        tampilkanPilihan()
        return wadah!!
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        teksAwalKolom = LayananAksesibilitasPla.teksKolomFokus()
        cara = Cara.BELUM_PILIH
        tampilkanPilihan()
    }

    override fun onHide() {
        pengenal?.stopListening()
        pengenal?.destroy()
        pengenal = null
        super.onHide()
    }

    /**
     * Pengguna memilih sendiri (Lutfi, 18 Desember 2026): Mikrofon
     * berarti PLA menulis sebagai tangan ke kolom aplikasi lain;
     * Percakapan berarti tampil seperti asisten, tanya jawab dengan
     * PLA. Pilihan kamera menyusul bila kemampuan melihat sudah ada,
     * tidak dimunculkan sebelum benar-benar ada. Urutan pilihan bisa
     * diatur pengguna di Pengaturan PLA.
     */
    private fun tampilkanPilihan() {
        val akar = wadah ?: return
        akar.removeAllViews()
        status = TextView(context).apply {
            text = "PLA. Mau yang mana?"
            textSize = 20f
        }
        akar.addView(status)
        val tombolMikrofon = Button(context).apply {
            text = "Mikrofon, menulis di kolom"
            isAllCaps = false
            contentDescription = "Mikrofon, PLA menulis ucapan Anda " +
                "sebagai tangan ke kolom yang sedang aktif"
            setOnClickListener {
                cara = Cara.MIKROFON
                status?.text = "PLA mendengarkan. Silakan bicara, " +
                    "ucapan ditulis ke kolom yang sedang aktif."
                mulaiMendengar()
            }
        }
        val tombolPercakapan = Button(context).apply {
            text = "Percakapan dengan PLA"
            isAllCaps = false
            contentDescription = "Percakapan dengan PLA, bertanya dan " +
                "dijawab PLA seperti asisten"
            setOnClickListener {
                cara = Cara.PERCAKAPAN
                status?.text = "Halo, saya PLA. Silakan bertanya."
                mulaiMendengar()
            }
        }
        val mikrofonDulu = context
            .getSharedPreferences("pla_ai_mandiri", android.content.Context.MODE_PRIVATE)
            .getBoolean("asisten_mikrofon_dulu", true)
        if (mikrofonDulu) {
            akar.addView(tombolMikrofon)
            akar.addView(tombolPercakapan)
        } else {
            akar.addView(tombolPercakapan)
            akar.addView(tombolMikrofon)
        }
    }

    private fun tampilkanHasilPercakapan(tanya: String, jawab: String) {
        val akar = wadah ?: return
        akar.removeAllViews()
        status = TextView(context).apply {
            text = "Anda: $tanya\nPLA: $jawab"
            textSize = 18f
        }
        akar.addView(status)
        akar.addView(Button(context).apply {
            text = "Bicara lagi"
            isAllCaps = false
            setOnClickListener { mulaiMendengar() }
        })
        akar.addView(Button(context).apply {
            text = "Ganti pilihan"
            isAllCaps = false
            setOnClickListener {
                cara = Cara.BELUM_PILIH
                tampilkanPilihan()
            }
        })
    }

    private fun mulaiMendengar() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            status?.text = "Pengenalan suara belum tersedia di HP ini."
            return
        }
        pengenal?.destroy()
        val p = SpeechRecognizer.createSpeechRecognizer(context)
        pengenal = p
        p.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                status?.text = "Ucapan belum terdengar jelas. " +
                    "Tekan tahan tombol Home lagi untuk mencoba."
            }
            override fun onResults(results: Bundle?) {
                val hasil = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (hasil.isEmpty()) return
                val rapi = TandaBaca.rapikan(hasil, selesai = true)
                if (cara == Cara.MIKROFON) {
                    val gabung = gabungkan(teksAwalKolom, rapi)
                    val tertulis =
                        LayananAksesibilitasPla.tulisKeKolomFokus(gabung)
                    status?.text = if (tertulis) {
                        "Sudah ditulis di kolom: $rapi"
                    } else {
                        "Ucapan: $rapi. Kolom aktif belum ditemukan, " +
                            "aktifkan penulisan PLA di Pengaturan aksesibilitas."
                    }
                } else if (!jalankanPerintahKirim(rapi)) {
                    val jawaban = try {
                        MesinJawab(
                            context.assets.open("pengetahuan.json")
                                .bufferedReader().readText()
                        ).jawab(rapi)
                    } catch (e: Exception) {
                        null
                    } ?: "Maaf, saya belum bisa menjawab itu. " +
                        "Kemampuan saya masih bertambah."
                    tampilkanHasilPercakapan(rapi, jawaban)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val sebagian = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (sebagian.isEmpty()) return
                val rapi = TandaBaca.rapikan(sebagian, selesai = false)
                status?.text = rapi
                if (cara == Cara.MIKROFON) {
                    LayananAksesibilitasPla.tulisKeKolomFokus(
                        gabungkan(teksAwalKolom, rapi)
                    )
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
        p.startListening(niat)
    }

    /**
     * Aturan buatan pengguna sendiri, seperti Tasker tetapi buatan
     * PLA sendiri: kata pemicu menjalankan perintah yang diatur
     * pengguna di Pengaturan. Perintah kirim WhatsApp/SMS selalu
     * ditegaskan dulu dengan tombol sebelum benar-benar dikirim.
     * Cara Mikrofon di kolom tidak melewati sini, jadi tidak perlu
     * kontak dan tidak ditanya mau dikirim ke siapa.
     */
    private fun jalankanPerintahKirim(kalimat: String): Boolean {
        var perintah = kalimat
        val prefs = context.getSharedPreferences(
            "pla_ai_mandiri", android.content.Context.MODE_PRIVATE
        )
        try {
            val aturan = org.json.JSONArray(
                prefs.getString("aturan_asisten", "[]")
            )
            for (i in 0 until aturan.length()) {
                val satu = aturan.getJSONObject(i)
                if (kalimat.lowercase().contains(
                        satu.getString("pemicu").lowercase()
                    )
                ) {
                    perintah = satu.getString("perintah")
                    break
                }
            }
        } catch (e: Exception) {
        }
        val kirim = PengirimPesan.bacaPerintah(perintah) ?: return false
        val nomor = PengirimPesan.nomorTujuan(context, kirim.tujuan)
        val akar = wadah ?: return true
        akar.removeAllViews()
        val lewat = if (kirim.lewatWhatsApp) "WhatsApp" else "SMS"
        status = TextView(context).apply {
            text = if (nomor == null) {
                "Kontak ${kirim.tujuan} belum ditemukan. Periksa nama " +
                    "kontaknya, atau sebut nomornya langsung."
            } else {
                "Kirim $lewat ke ${kirim.tujuan} ($nomor), isinya: " +
                    kirim.isi
            }
            textSize = 18f
        }
        akar.addView(status)
        if (nomor != null) {
            akar.addView(Button(context).apply {
                text = "Kirim sekarang"
                isAllCaps = false
                setOnClickListener {
                    val berhasil = if (kirim.lewatWhatsApp) {
                        PengirimPesan.bukaWhatsApp(context, nomor, kirim.isi)
                    } else {
                        PengirimPesan.kirimSms(context, nomor, kirim.isi)
                    }
                    status?.text = when {
                        berhasil && kirim.lewatWhatsApp ->
                            "WhatsApp dibuka pada percakapan ${kirim.tujuan}, " +
                                "teksnya sudah tertulis. Ketuk tombol kirim " +
                                "di WhatsApp untuk mengirimnya."
                        berhasil -> "SMS terkirim ke ${kirim.tujuan}."
                        else -> "Belum bisa dikirim. Periksa izin SMS dan " +
                            "kontak di Pengaturan PLA."
                    }
                }
            })
        }
        akar.addView(Button(context).apply {
            text = "Batal"
            isAllCaps = false
            setOnClickListener { tampilkanPilihan() }
        })
        return true
    }

    private fun gabungkan(awal: String, baru: String): String =
        if (awal.isBlank()) baru else awal.trimEnd() + " " + baru
}

/** Tanda baca dipahami PLA sendiri; pengguna tidak mengucapkannya. */
object TandaBaca {
    fun rapikan(teks: String, selesai: Boolean): String {
        var hasil = teks.trim().replace(Regex("\\s+([.,?!])"), "$1")
        for (kata in listOf(
            "tapi", "tetapi", "namun", "sedangkan", "melainkan",
            "sehingga", "karena itu", "oleh karena itu"
        )) {
            hasil = hasil.replace(Regex("(?i)(?<!,)(\\s+)($kata\\b)"), ", $2")
        }
        hasil = hasil.replace(
            Regex(
                "(?i)^(halo|hai|assalamualaikum|selamat pagi|" +
                    "selamat siang|selamat sore|selamat malam)(\\s+)"
            ),
            "$1, "
        )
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
}
