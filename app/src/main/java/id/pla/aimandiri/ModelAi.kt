package id.pla.aimandiri

import org.json.JSONObject
import kotlin.math.exp
import kotlin.math.tanh

/** Hasil pemahaman satu kalimat oleh model mungil PLA AI Mandiri. */
data class HasilPaham(val maksud: String?, val keyakinan: Double)

/**
 * Inferensi model yang dilatih dari nol (lihat model/latih_model.py):
 * kata -> embedding rata-rata -> lapisan tersembunyi tanh -> softmax.
 * Semua berjalan di ponsel, tanpa internet dan tanpa data keluar.
 */
class ModelAi(jsonTeks: String) {
    private val maksudList: List<String>
    private val indeksKata: Map<String, Int>
    private val embedding: Array<DoubleArray>
    private val w1: Array<DoubleArray>
    private val b1: DoubleArray
    private val w2: Array<DoubleArray>
    private val b2: DoubleArray
    val ambangYakin: Double

    init {
        val root = JSONObject(jsonTeks)
        maksudList = root.getJSONArray("maksud").let { a -> List(a.length()) { a.getString(it) } }
        val kosakata = root.getJSONArray("kosakata").let { a -> List(a.length()) { a.getString(it) } }
        indeksKata = kosakata.withIndex().associate { (i, kata) -> kata to i }
        fun matriks(nama: String): Array<DoubleArray> {
            val a = root.getJSONArray(nama)
            return Array(a.length()) { i ->
                val baris = a.getJSONArray(i)
                DoubleArray(baris.length()) { j -> baris.getDouble(j) }
            }
        }
        fun vektor(nama: String): DoubleArray {
            val a = root.getJSONArray(nama)
            return DoubleArray(a.length()) { a.getDouble(it) }
        }
        embedding = matriks("embedding")
        w1 = matriks("w1"); b1 = vektor("b1")
        w2 = matriks("w2"); b2 = vektor("b2")
        ambangYakin = root.optDouble("ambang_yakin", 0.45)
    }

    fun paham(kalimat: String): HasilPaham {
        val ids = tokenisasi(kalimat).mapNotNull { indeksKata[it] }
        if (ids.isEmpty()) return HasilPaham(null, 0.0)
        val d = embedding[0].size
        val x = DoubleArray(d)
        for (id in ids) for (j in 0 until d) x[j] += embedding[id][j] / ids.size
        val h = DoubleArray(b1.size) { j ->
            var s = b1[j]
            for (i in 0 until d) s += x[i] * w1[i][j]
            tanh(s)
        }
        val logits = DoubleArray(b2.size) { j ->
            var s = b2[j]
            for (i in h.indices) s += h[i] * w2[i][j]
            s
        }
        val maks = logits.max()
        var total = 0.0
        val p = DoubleArray(logits.size) { val e = exp(logits[it] - maks); total += e; e }
        var terbaik = 0
        for (i in p.indices) if (p[i] > p[terbaik]) terbaik = i
        return HasilPaham(maksudList[terbaik], p[terbaik] / total)
    }

    companion object {
        /** Sama persis dengan tokenisasi di model/latih_model.py. */
        fun tokenisasi(teks: String): List<String> =
            Regex("[a-z0-9]+").findAll(teks.lowercase()).map { it.value }.toList()
    }
}
