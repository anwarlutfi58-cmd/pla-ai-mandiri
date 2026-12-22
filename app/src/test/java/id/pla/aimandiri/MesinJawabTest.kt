package id.pla.aimandiri

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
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

    private fun bacaSumber(nama: String): String =
        javaClass.classLoader?.getResourceAsStream(nama)
            ?.bufferedReader()?.readText()
            ?: fail("$nama tidak ditemukan").let { "" }

    /**
     * Seluruh bank soal PLA v1 yang TERKELOMPOK per kelompok bahasa
     * dijalankan ke mesin jawab aplikasi. Satu soal saja salah, build
     * gagal. Inilah bukti angka kemampuan dalam ribuan.
     */
    @Test
    fun seluruhBankSoalTerkelompokDijawabBenar() {
        val manifest = JSONObject(bacaSumber("bank-soal/manifest.json"))
        val total = manifest.getInt("total")
        // Sejak 18 Desember 2026 total soal boleh turun karena soal variasi
        // berulang digantikan kemampuan sungguhan; yang wajib naik adalah
        // kemampuan, bukan jumlah soal. Batas bawah menjaga bank tidak kosong.
        assertTrue("Bank soal terverifikasi harus minimal 5 ribu", total >= 5_000)
        val kelompok = manifest.getJSONObject("kelompok")
        val mesin = mesin()
        val gagal = mutableListOf<String>()
        var diuji = 0
        for (nama in kelompok.keys()) {
            val info = kelompok.getJSONObject(nama)
            val bank = JSONArray(bacaSumber("bank-soal/" + info.getString("berkas")))
            assertEquals(
                "Jumlah kelompok $nama tidak cocok manifest",
                info.getInt("jumlah"), bank.length()
            )
            for (i in 0 until bank.length()) {
                val soal = bank.getJSONObject(i)
                val jawaban = mesin.jawab(soal.getString("tanya"))
                val harap = soal.getString("harap")
                diuji++
                if (jawaban == null || !jawaban.contains(harap)) {
                    gagal += "[$nama] ${soal.getString("tanya")} -> $jawaban (harap: $harap)"
                    if (gagal.size >= 20) break
                }
            }
            if (gagal.isNotEmpty()) break
        }
        if (gagal.isNotEmpty()) {
            fail("${gagal.size} soal gagal, contoh:\n" + gagal.joinToString("\n"))
        }
        assertEquals("Total soal diuji harus sama dengan manifest", total, diuji)
        println("PLA v1 menjawab benar $total soal bank terverifikasi dari ${kelompok.length()} kelompok bahasa.")
    }

    @Test
    fun pertanyaanDiLuarKemampuanTidakDitebak() {
        val mesin = mesin()
        val jawaban = mesin.jawab("siapa yang akan menang pertandingan besok")
        assertTrue(jawaban == null)
    }
}
