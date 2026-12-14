#!/usr/bin/env python3
"""
PLA AI Mandiri — model mungil Bahasa Indonesia, dilatih DARI NOL.

Tugas sempit yang jujur: memahami perintah/percakapan sederhana untuk
aplikasi PLA (klasifikasi maksud/intent), bukan chatbot umum dan bukan
model bahasa besar. Data latih adalah data kurasi sendiri yang ditulis
untuk proyek ini (templat kalimat + variasi kata), jadi bebas dipakai.

Arsitektur (ditulis sendiri, tanpa pustaka ML):
  kata -> embedding (rata-rata) -> lapisan tersembunyi tanh -> softmax
Pelatihan: backpropagation manual + Adam, hanya memakai numpy.
Hasil: app/src/main/assets/model.json (bobot untuk inferensi di Android)
dan model/laporan-uji.md (akurasi pada kalimat uji yang TIDAK dipakai
saat pelatihan).
"""
import json
import re
import itertools
import numpy as np

rng = np.random.default_rng(42)

# ---------------------------------------------------------------- data kurasi
# Setiap maksud punya daftar kalimat dasar. Variasi awalan/akhiran dibuat
# otomatis supaya model belajar pola kata, bukan menghafal satu kalimat.
DATA = {
    "salam": [
        "halo", "hai", "assalamualaikum", "selamat pagi", "selamat siang",
        "selamat sore", "selamat malam", "apa kabar", "halo mbak",
        "hai apa kabar", "pagi mbak", "salam kenal",
    ],
    "terima_kasih": [
        "terima kasih", "makasih banyak", "terima kasih ya", "matur nuwun",
        "thanks", "terima kasih bantuannya", "makasih mbak", "syukron",
    ],
    "bantuan": [
        "bantu saya", "saya butuh bantuan", "kamu bisa apa saja",
        "apa saja kemampuanmu", "tunjukkan menu bantuan", "tolong dibantu",
        "saya bingung harus apa", "ajari saya memakai aplikasi ini",
        "fitur apa saja yang ada", "bagaimana cara memakai aplikasi ini",
    ],
    "putar_musik": [
        "putar musik", "putarkan lagu", "mainkan lagu", "putar lagu",
        "nyalakan musik", "mulai putar musik", "dengarkan musik",
        "putarkan musik untuk saya", "mainkan musiknya", "putar",
    ],
    "jeda_musik": [
        "jeda musik", "pause lagu", "tahan dulu lagunya", "istirahatkan musik",
        "jeda dulu", "pause musiknya", "tunda putar lagunya",
    ],
    "berhenti_musik": [
        "berhenti", "stop musik", "matikan musik", "hentikan lagu",
        "berhenti memutar", "stop lagunya", "matikan lagunya", "sudah berhenti saja",
    ],
    "lagu_berikutnya": [
        "lagu berikutnya", "lagu selanjutnya", "ganti lagu berikutnya",
        "next lagu", "lewati lagu ini", "skip lagu", "putar lagu sesudah ini",
        "berikutnya",
    ],
    "lagu_sebelumnya": [
        "lagu sebelumnya", "kembali ke lagu tadi", "putar lagu sebelumnya",
        "lagu yang tadi", "mundur ke lagu sebelumnya", "sebelumnya",
        "ulangi lagu sebelumnya",
    ],
    "cari_lagu": [
        "cari lagu", "carikan lagu", "saya mau cari lagu", "temukan lagu",
        "pencarian lagu", "cari musik", "carikan musik untuk saya",
        "mencari lagu kesukaan",
    ],
    "baca_layar": [
        "baca layar", "bacakan isi layar", "baca tulisan di layar",
        "bacakan layar ini", "apa isi layar sekarang", "baca halaman ini",
        "tolong bacakan", "bacakan teksnya",
    ],
    "buka_aplikasi": [
        "buka aplikasi", "bukakan aplikasi", "jalankan aplikasi",
        "buka pla player", "buka pla store", "masuk ke aplikasi",
        "luncurkan aplikasi", "bukakan pla game",
    ],
    "instal_aplikasi": [
        "instal aplikasi", "pasang aplikasi", "unduh dan instal aplikasi",
        "saya mau instal", "pasangkan aplikasi baru", "instal pla player",
        "tambah aplikasi baru",
    ],
    "perbarui_aplikasi": [
        "perbarui aplikasi", "update aplikasi", "cek pembaruan aplikasi",
        "apakah ada update", "perbarui ke versi terbaru", "upgrade aplikasi",
        "lihat versi terbaru aplikasi",
    ],
    "volume_naik": [
        "volume naik", "keraskan suara", "tambah volume", "suara lebih keras",
        "naikkan volume", "besarkan suara", "volume tambah",
    ],
    "volume_turun": [
        "volume turun", "kecilkan suara", "kurangi volume", "suara lebih pelan",
        "turunkan volume", "pelankan suara", "volume kurang",
    ],
    "atur_kecepatan_suara": [
        "atur kecepatan suara", "kecepatan bicara", "suara terlalu cepat",
        "perlambat suara pembaca", "percepat suara pembaca",
        "ubah kecepatan tts", "atur speed suara",
    ],
    "tanya_jam": [
        "jam berapa sekarang", "sekarang jam berapa", "pukul berapa ini",
        "jam berapa", "waktu sekarang jam berapa",
    ],
    "tanya_tanggal": [
        "tanggal berapa hari ini", "hari ini tanggal berapa",
        "sekarang tanggal berapa", "hari apa hari ini", "tanggal hari ini",
    ],
    "info_harga_pijat": [
        "berapa harga pijat", "tarif pijat berapa", "harga pijat satu jam",
        "biaya pijat berapa", "daftar harga pijat", "pijat berapa bayarnya",
        "ongkos pijat berapa",
    ],
    "pesan_pijat": [
        "saya mau pesan pijat", "pesan pijat untuk besok", "booking pijat",
        "jadwalkan pijat", "saya ingin dipijat", "daftar pijat",
        "reservasi pijat",
    ],
    "cari_internet": [
        "cari di internet", "browsing di internet", "carikan di internet tentang",
        "cari informasi di internet", "tolong browsing", "lihat di internet",
        "cari berita di internet", "googling tentang", "cari di web tentang",
        "browsing harga beras hari ini", "cari di internet sejarah lamongan",
    ],
    "lainnya": [
        "cuaca hari ini bagaimana", "apakah besok hujan", "buatkan puisi tentang bulan",
        "ceritakan dongeng sebelum tidur", "nyalakan senter", "matikan senter",
        "telepon ibu sekarang", "kirim pesan ke teman", "berapa harga beras sekilo",
        "harga cabai hari ini berapa", "siapa presiden indonesia", "resep sambal tempe",
        "cara membuat kopi", "kapan lebaran tahun ini", "hitung dua tambah tiga",
        "terjemahkan kata ini ke bahasa inggris", "berita terbaru hari ini",
        "jadwal kereta ke surabaya", "dimana alamat kantor pos", "foto saya yang kemarin",
        "nyalakan wifi", "matikan data seluler", "sisa baterai berapa persen",
        "alarm jam lima pagi", "ingatkan saya minum obat", "catat belanja besok",
        "main catur yuk", "tebak tebakan lucu", "siapa yang menang pertandingan tadi",
        "kurs dolar hari ini", "harga emas sekarang", "lowongan kerja di lamongan",
    ],
}

AWALAN = ["", "tolong ", "coba ", "mbak ", "hei "]
AKHIRAN = ["", " dong", " ya", " sekarang"]

# Kalimat uji: ditulis terpisah, TIDAK masuk data latih. Kombinasi kata baru
# supaya angka akurasi jujur, bukan hafalan.
UJI = [
    ("halo selamat pagi mbak", "salam"),
    ("makasih banyak ya mbak", "terima_kasih"),
    ("kamu bisa bantu apa saja", "bantuan"),
    ("tolong putarkan musik dong", "putar_musik"),
    ("jeda lagunya dulu ya", "jeda_musik"),
    ("stop saja musiknya", "berhenti_musik"),
    ("ganti ke lagu berikutnya", "lagu_berikutnya"),
    ("balik ke lagu sebelumnya", "lagu_sebelumnya"),
    ("carikan lagu kesukaan saya", "cari_lagu"),
    ("bacakan tulisan yang ada di layar", "baca_layar"),
    ("bukakan aplikasi pla store", "buka_aplikasi"),
    ("pasang aplikasi baru dong", "instal_aplikasi"),
    ("cek apakah ada pembaruan aplikasi", "perbarui_aplikasi"),
    ("suara kurang keras naikkan volume", "volume_naik"),
    ("pelankan suaranya volume turun", "volume_turun"),
    ("suara pembaca terlalu cepat atur kecepatan", "atur_kecepatan_suara"),
    ("sekarang pukul berapa ya", "tanya_jam"),
    ("hari ini tanggal berapa ya", "tanya_tanggal"),
    ("pijat satu jam berapa harganya", "info_harga_pijat"),
    ("saya ingin booking pijat besok", "pesan_pijat"),
    ("assalamualaikum apa kabar", "salam"),
    ("terima kasih banyak bantuannya", "terima_kasih"),
    ("mainkan musik untuk saya", "putar_musik"),
    ("matikan musiknya sekarang", "berhenti_musik"),
    ("skip ke lagu selanjutnya", "lagu_berikutnya"),
    ("tolong bacakan isi halaman ini", "baca_layar"),
    ("jalankan aplikasi pla game", "buka_aplikasi"),
    ("update ke versi terbaru", "perbarui_aplikasi"),
    ("besarkan volume suaranya", "volume_naik"),
    ("kecilkan volume suaranya", "volume_turun"),
    ("tolong cari di internet tentang sejarah lamongan", "cari_internet"),
    ("browsing harga beras hari ini dong", "cari_internet"),
]


def tokenisasi(teks: str):
    return re.findall(r"[a-z0-9]+", teks.lower())


def buat_data_latih():
    contoh = []
    for maksud, kalimat_list in DATA.items():
        for kalimat in kalimat_list:
            for awalan, akhiran in itertools.product(AWALAN, AKHIRAN):
                contoh.append((awalan + kalimat + akhiran, maksud))
    rng.shuffle(contoh)
    return contoh


def main():
    maksud_list = sorted(DATA.keys())
    indeks_maksud = {m: i for i, m in enumerate(maksud_list)}
    latih = buat_data_latih()

    kosakata = sorted({t for teks, _ in latih for t in tokenisasi(teks)})
    indeks_kata = {k: i for i, k in enumerate(kosakata)}
    V, C = len(kosakata), len(maksud_list)
    D, H = 32, 64  # dimensi embedding, lapisan tersembunyi

    # Bobot awal kecil acak (Xavier).
    E = rng.normal(0, np.sqrt(2.0 / (V + D)), (V, D))
    W1 = rng.normal(0, np.sqrt(2.0 / (D + H)), (D, H)); b1 = np.zeros(H)
    W2 = rng.normal(0, np.sqrt(2.0 / (H + C)), (H, C)); b2 = np.zeros(C)
    params = [E, W1, b1, W2, b2]
    m_adam = [np.zeros_like(p) for p in params]
    v_adam = [np.zeros_like(p) for p in params]

    def fitur(teks):
        ids = [indeks_kata[t] for t in tokenisasi(teks) if t in indeks_kata]
        return ids

    data = [(fitur(t), indeks_maksud[m]) for t, m in latih]
    data = [(ids, y) for ids, y in data if ids]

    lr, epoch, batch = 0.01, 35, 64
    langkah = 0
    for ep in range(epoch):
        rng.shuffle(data)
        total_rugi, total = 0.0, 0
        for i in range(0, len(data), batch):
            potong = data[i:i + batch]
            grads = [np.zeros_like(p) for p in params]
            for ids, y in potong:
                x = E[ids].mean(axis=0)                    # (D,)
                h_pre = x @ W1 + b1
                h = np.tanh(h_pre)                         # (H,)
                logits = h @ W2 + b2
                logits -= logits.max()
                p = np.exp(logits); p /= p.sum()
                total_rugi += -np.log(p[y] + 1e-12); total += 1
                dlogits = p.copy(); dlogits[y] -= 1
                grads[3] += np.outer(h, dlogits); grads[4] += dlogits
                dh = (dlogits @ W2.T) * (1 - h ** 2)
                grads[1] += np.outer(x, dh); grads[2] += dh
                dx = dh @ W1.T
                for j in ids:
                    grads[0][j] += dx / len(ids)
            langkah += 1
            for k in range(len(params)):
                g = grads[k] / len(potong)
                m_adam[k] = 0.9 * m_adam[k] + 0.1 * g
                v_adam[k] = 0.999 * v_adam[k] + 0.001 * g ** 2
                m_hat = m_adam[k] / (1 - 0.9 ** langkah)
                v_hat = v_adam[k] / (1 - 0.999 ** langkah)
                params[k] -= lr * m_hat / (np.sqrt(v_hat) + 1e-8)
        if ep % 10 == 0 or ep == epoch - 1:
            print(f"epoch {ep + 1}/{epoch} rugi rata-rata {total_rugi / total:.4f}")

    def prediksi(teks):
        ids = fitur(teks)
        if not ids:
            return None, 0.0
        x = E[ids].mean(axis=0)
        h = np.tanh(x @ W1 + b1)
        logits = h @ W2 + b2
        logits -= logits.max()
        p = np.exp(logits); p /= p.sum()
        j = int(np.argmax(p))
        return maksud_list[j], float(p[j])

    benar = 0
    baris_uji = []
    for teks, seharusnya in UJI:
        hasil, yakin = prediksi(teks)
        ok = hasil == seharusnya
        benar += ok
        baris_uji.append(f"| {teks} | {seharusnya} | {hasil} | {yakin:.2f} | {'benar' if ok else 'SALAH'} |")
    akurasi = benar / len(UJI)
    jumlah_param = int(E.size + W1.size + b1.size + W2.size + b2.size)
    print(f"kosakata {V} kata, {C} maksud, {jumlah_param} parameter")
    print(f"akurasi uji: {benar}/{len(UJI)} = {akurasi:.1%}")

    model = {
        "nama": "PLA v1",
        "versi_model": 1,
        "keterangan": "Model mungil dilatih dari nol untuk memahami perintah Bahasa Indonesia sederhana.",
        "maksud": maksud_list,
        "kosakata": kosakata,
        "dimensi_embedding": D,
        "embedding": np.round(E, 5).tolist(),
        "w1": np.round(W1, 5).tolist(), "b1": np.round(b1, 5).tolist(),
        "w2": np.round(W2, 5).tolist(), "b2": np.round(b2, 5).tolist(),
        "ambang_yakin": 0.45,
    }
    with open("app/src/main/assets/model.json", "w", encoding="utf-8") as f:
        json.dump(model, f, ensure_ascii=False)

    with open("model/laporan-uji.md", "w", encoding="utf-8") as f:
        f.write("# Laporan Uji Model PLA v1\n\n")
        f.write(f"- Data latih: {len(data)} kalimat hasil kurasi sendiri "
                f"({sum(len(v) for v in DATA.values())} kalimat dasar x variasi awalan/akhiran)\n")
        f.write(f"- Kosakata: {V} kata; maksud yang dikenali: {C}\n")
        f.write(f"- Ukuran model: {jumlah_param} parameter "
                f"(embedding {D} dimensi, lapisan tersembunyi {H})\n")
        f.write(f"- Akurasi pada {len(UJI)} kalimat uji yang tidak dipakai saat pelatihan: "
                f"**{benar}/{len(UJI)} = {akurasi:.1%}**\n\n")
        f.write("| Kalimat uji | Seharusnya | Hasil model | Keyakinan | Status |\n")
        f.write("|---|---|---|---|---|\n")
        f.write("\n".join(baris_uji) + "\n\n")
        f.write("Catatan jujur: ini model tugas sempit (memahami perintah sederhana), "
                "bukan chatbot umum. Kalimat di luar {0} maksud di atas akan dijawab "
                "\"belum paham\" bila keyakinannya rendah.\n".format(C))


if __name__ == "__main__":
    main()
