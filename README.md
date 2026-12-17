# PLA AI Mandiri — Model PLA v1

AI mungil buatan sendiri milik Lutfi Anwar, dilatih **dari nol** untuk tugas
sempit yang berguna: memahami perintah dan percakapan sederhana Bahasa
Indonesia untuk aplikasi PLA (putar musik, baca layar, buka aplikasi,
instal/perbarui aplikasi, atur volume dan kecepatan suara, tanya jam/tanggal,
info dan pesan pijat, salam, bantuan, terima kasih).

Ini **bukan** chatbot umum dan bukan model orang lain yang dibungkus ulang.
Batasnya jujur: kalimat di luar 20 maksud yang dilatih dijawab "belum paham".

## Cara model dibuat

- Data latih kurasi sendiri: kalimat dasar per maksud di `model/latih_model.py`
  plus variasi awalan/akhiran, dan kelas "lainnya" untuk kalimat di luar
  cakupan supaya model tidak menebak sembarangan.
- Arsitektur ditulis sendiri: embedding kata (rata-rata) -> lapisan
  tersembunyi tanh -> softmax. Pelatihan backpropagation manual + Adam,
  hanya numpy. Tanpa pustaka ML, tanpa data dari internet.
- Bobot hasil latih disimpan di `app/src/main/assets/model.json` dan
  inferensinya berjalan penuh di ponsel (Kotlin), tanpa internet,
  tanpa izin apa pun.
- Akurasi diukur pada kalimat uji yang tidak dipakai saat pelatihan:
  lihat `model/laporan-uji.md`.

Latih ulang kapan saja:

```bash
python3 model/latih_model.py
```

## Aplikasi Android

- Semua teks Bahasa Indonesia, pilihan contoh perintah berupa daftar
  vertikal satu per baris, ramah TalkBack/CSR (judul, label kolom,
  hasil diumumkan lewat live region).
- Build hanya di GitHub Actions, ditandatangani kunci bersama PLA
  (lihat `SIGNING-BERSAMA.md`), sidik sertifikat diverifikasi di workflow.
- Status: **uji coba dulu oleh Lutfi**. Belum didaftarkan ke katalog
  PLA Store sebelum hasil uji coba dinyatakan bagus.

## Kemampuan menjawab pertanyaan (PLA v1)

Selain memahami perintah, PLA v1 menjawab pertanyaan lewat mesin jawab
di ponsel: hitungan, persen, kuadrat/akar, konversi satuan, angka ke
kata, kalender, ibukota 38 provinsi dan negara-negara, fakta umum,
sinonim, antonim, percakapan sehari-hari, pecahan dan desimal,
geometri (luas dan keliling), bilangan romawi, suhu Celsius dan
Fahrenheit, serta bilangan genap/ganjil/prima dan banyak faktor.
Bank soal terverifikasi 21.023 pertanyaan (21,023 ribu) pada paket
16 Desember 2026. Pengumpulan harian 17 Desember 2026 di cabang
pengumpulan-mingguan menambah kelompok waktu dan tanggal hitungan,
belanja dan uang, perbandingan dan skala, pola bilangan, serta
konversi luas/volume/data digital, sehingga terkumpul 32.323
pertanyaan (32,323 ribu), naik 11.300; pengumpulan ini baru diterapkan
ke aplikasi pada paket mingguan 23 Desember 2026. Pengumpulan
18 Desember 2026 menambah geometri lanjutan dan bangun ruang, pecahan
lanjutan, bilangan berpangkat dan kelipatan, statistika dasar, satuan
jumlah (lusin/kodi/gros/rim), serta 24 fakta pengetahuan Indonesia,
sehingga terkumpul 44.047 pertanyaan (44,047 ribu), naik 11.724 dari
32.323 kemarin. Pengumpulan minggu ini (17–18 Desember) naik 23.024 dari
paket 16 Desember dan baru diterapkan pada paket mingguan 23 Desember 2026. Kemampuannya diukur dengan bank soal
`app/src/test/resources/bank-soal/` (terkelompok per kelompok bahasa + manifest) yang dibuat
`model/buat_bank_soal.py` dari data kurasi sendiri; uji unit Android
menjalankan seluruh bank soal itu dan build gagal bila ada satu soal
saja yang salah. Rincian jumlah per kategori ada di
`model/laporan-bank-soal.md`.

Aturan pertumbuhan dari Lutfi (15 Desember 2026): kemampuan naik
10.000 pertanyaan terverifikasi setiap hari, tidak boleh turun, sampai
jutaan, baru membuat model baru. Bank soal karena itu hanya boleh
bertambah; kategori lama tidak dihapus.

Pengelompokan bahasa mengikuti rancangan Lutfi: kemampuan dipecah per
kelompok supaya tidak panjang, enak dirawat, dan bisa menampung ribuan
sampai jutaan; hitungan kemampuan dalam ribuan. Rancangan lengkapnya di
`model/RANCANGAN-PENGELOMPOKAN-BAHASA.md`. Tembus 50 juta pertanyaan
terverifikasi adalah titik membuat model baru.

## Peta jalan: PLA v1, model kedua browsing, model ketiga agen

PLA v1 menjawab pertanyaan ribuan sampai 50 juta. Model kedua bisa
browsing di internet atas perintah pengguna: memahami perintah,
mencari, lalu merangkum jawaban Bahasa Indonesia yang ramah TalkBack,
dengan izin internet yang jelas dan aman. Tahap awalnya sudah dimulai:
model mengenali maksud `cari_internet` dan menjawab jujur bahwa
browsing belum tersambung. Rancangan tahapannya ada di
`model/RANCANGAN-BROWSING.md`.

Peta jalan lengkapnya di `model/PETA-JALAN.md`.

Tahap pembuat gambar dari teks (hasil harus bagus) dirancang di `model/RANCANGAN-GAMBAR.md`, sesudah model ketiga.
