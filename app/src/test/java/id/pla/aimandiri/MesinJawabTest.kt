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
                }
            }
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

    // Sebutan lengkap jenjang + mata pelajaran + bab langsung dijawab
    // tepat sasaran (Bos, 24 Desember 2026); sebutan belum lengkap
    // ditanyakan dulu; pertanyaan biasa tidak ditanya balik.
    @Test
    fun sebutanLengkapDijawabTepatSasaran() {
        val mesin = mesin()
        val lengkap = mesin.jawab(
            "pelajaran smp ipa bab 3 apa yang dimaksud dengan " +
                "kecepatan rata rata"
        )
        assertTrue(lengkap != null && lengkap.contains("Pelajaran SMP"))
        assertTrue(lengkap!!.contains("perpindahan total dibagi waktu"))
        val belumLengkap = mesin.jawab("pelajaran bab 3 halaman 20")
        assertTrue(
            belumLengkap != null &&
                belumLengkap.contains("sebutkan lengkap")
        )
        // "dipakai" mengandung "ipa": pertanyaan biasa wajib langsung
        // dijawab, bukan ditanya jenjangnya.
        val biasa = mesin.jawab("kompas dipakai untuk menentukan arah apa")
        assertTrue(biasa != null && !biasa.contains("sebutkan lengkap"))
    }

    // Soal pelajaran dijawab dengan langkah pengerjaannya.
    @Test
    fun soalCeritaDijawabDenganLangkah() {
        val mesin = mesin()
        val selisih = mesin.jawab("berapa selisih 85 dan 37")
        assertTrue(selisih != null && selisih.contains("Langkahnya"))
        assertTrue(selisih!!.contains("selisihnya 48"))
        val bagiRata = mesin.jawab(
            "60 permen dibagikan sama rata kepada 12 anak " +
                "masing masing dapat berapa"
        )
        assertTrue(bagiRata != null && bagiRata.contains("mendapat 5"))
        val totalBelanja = mesin.jawab(
            "harga satu telur rp3500 beli 35 berapa totalnya"
        )
        assertTrue(
            totalBelanja != null &&
                totalBelanja.contains("= Rp122.500.")
        )
        val diskon = mesin.jawab(
            "harga baju 200000 diskon 25 persen berapa yang dibayar"
        )
        assertTrue(diskon != null && diskon.contains("dibayar 150000"))
    }
}
