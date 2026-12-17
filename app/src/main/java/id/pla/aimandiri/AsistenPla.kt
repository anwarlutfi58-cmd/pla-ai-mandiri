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

    private var status: TextView? = null
    private var pengenal: SpeechRecognizer? = null
    private var teksAwalKolom: String = ""

    override fun onCreateContentView(): View {
        val akar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 40, 48, 40)
        }
        status = TextView(context).apply {
            text = "PLA mendengarkan. Silakan bicara, ucapan ditulis " +
                "ke kolom yang sedang aktif."
            textSize = 18f
        }
        akar.addView(status)
        return akar
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        teksAwalKolom = LayananAksesibilitasPla.teksKolomFokus()
        mulaiMendengar()
    }

    override fun onHide() {
        pengenal?.stopListening()
        pengenal?.destroy()
        pengenal = null
        super.onHide()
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
                if (hasil.isNotEmpty()) {
                    val rapi = TandaBaca.rapikan(hasil, selesai = true)
                    val gabung = gabungkan(teksAwalKolom, rapi)
                    val tertulis = LayananAksesibilitasPla.tulisKeKolomFokus(gabung)
                    status?.text = if (tertulis) {
                        "Sudah ditulis di kolom: $rapi"
                    } else {
                        "Ucapan: $rapi. Kolom aktif belum ditemukan, " +
                            "aktifkan penulisan PLA di Pengaturan aksesibilitas."
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val sebagian = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (sebagian.isNotEmpty()) {
                    val rapi = TandaBaca.rapikan(sebagian, selesai = false)
                    status?.text = rapi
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
