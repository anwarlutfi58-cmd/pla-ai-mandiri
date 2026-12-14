package id.pla.aimandiri

import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class MesinJawabTest {

    private fun mesin(): MesinJawab {
        val berkas = listOf(
            File("src/main/assets/pengetahuan.json"),
            File("app/src/main/assets/pengetahuan.json")
        ).first { it.exists() }
        return MesinJawab(berkas.readText())
    }

    /**
     * Seluruh bank soal PLA v1 dijalankan ke mesin jawab aplikasi.
     * Satu soal saja salah, build gagal. Inilah bukti angka kemampuan.
     */
    @Test
    fun seluruhBankSoalDijawabBenar() {
        val teks = javaClass.classLoader
            ?.getResourceAsStream("bank-soal.json")
            ?.bufferedReader()?.readText()
            ?: fail("bank-soal.json tidak ditemukan")
        val bank = JSONArray(teks as String)
        assertTrue("Bank soal harus minimal 10.000", bank.length() >= 10_000)
        val mesin = mesin()
        val gagal = mutableListOf<String>()
        for (i in 0 until bank.length()) {
            val soal = bank.getJSONObject(i)
            val jawaban = mesin.jawab(soal.getString("tanya"))
            val harap = soal.getString("harap")
            if (jawaban == null || !jawaban.contains(harap)) {
                gagal += "${soal.getString("tanya")} -> $jawaban (harap memuat: $harap)"
                if (gagal.size >= 20) break
            }
        }
        if (gagal.isNotEmpty()) {
            fail("${gagal.size} soal gagal, contoh:\n" + gagal.joinToString("\n"))
        }
        println("PLA v1 menjawab benar ${bank.length()} soal bank terverifikasi.")
    }

    @Test
    fun pertanyaanDiLuarKemampuanTidakDitebak() {
        val mesin = mesin()
        // Boleh null (belum bisa), yang penting tidak mengarang jawaban pasti.
        val jawaban = mesin.jawab("siapa yang akan menang pertandingan besok")
        assertTrue(jawaban == null)
    }
}
