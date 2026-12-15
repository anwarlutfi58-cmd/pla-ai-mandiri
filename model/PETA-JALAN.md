# Peta Jalan AI Mandiri PLA

Rancangan Lutfi (15 Desember 2026). Tiga model, bertahap, satu per satu
sampai tuntas, tidak dicampur.

## PLA v1 — menjawab pertanyaan ribuan (sedang berjalan)

- Menjawab pertanyaan Bahasa Indonesia dengan hitungan ribuan:
  mulai 10 ribu pertanyaan terverifikasi, naik 10 ribu setiap hari,
  tidak boleh turun.
- Bahasa terkelompok per kelompok bahasa supaya tidak panjang, enak
  dirawat, dan bisa menampung ribuan sampai jutaan.
- Berjalan di ponsel tanpa internet dan tanpa izin apa pun.
- Tembus 50 juta pertanyaan terverifikasi adalah titik selesai PLA v1
  dan titik membuat model kedua.
- PLA v1 boleh mengenali perintah browsing supaya penggunanya paham
  arahnya, tetapi browsing sungguhan bukan tugas PLA v1.

## Tingkatan tiap model (rancangan Lutfi 15 Desember 2026)

- Tiap model punya tingkatan yang bisa dipilih pengguna, naik
  bertingkat: PLA v1 mini sekitar 50 juta pertanyaan, menengah
  sekitar 100 juta, lalu tingkatan berikutnya naik lagi. Begitu
  pula model kedua, ketiga, dan seterusnya.
- Daftar pilihan di aplikasi hanya menampilkan tingkatan yang
  benar-benar sudah ada. Tingkatan berikutnya tidak dimunculkan
  dulu; ia muncul otomatis di daftar yang sama kalau sudah dibuat.
- Yang ada sekarang: PLA v1 tingkatan awal menuju mini 50 juta.
  Bank soal terverifikasi naik 10 ribu per hari dalam pengumpulan,
  diterapkan ke aplikasi sebagai paket mingguan.

## Ingatan profesional (rancangan Lutfi 15 Desember 2026)

- AI wajib punya ingatan yang profesional: ingat dengan jelas,
  bukan ingatan yang kabur.
- Fakta yang diminta pengguna untuk diingat ("ingat nama saya
  ...") disimpan persis seperti dicatat di ponsel, bisa
  ditanyakan lagi ("apa yang kamu ingat tentang saya") dan
  dibuka kembali apa adanya, bisa dilupakan atas perintah.
- Percakapan tersimpan menyimpan seluruh rangkaian gelembung dan
  bisa dibuka lagi persis seperti semula.
- Yang tidak dicatat tidak dikarang. Ingatan hanya di ponsel,
  tidak dikirim ke mana pun.
- Rinciannya di `model/RANCANGAN-TINGKATAN-DAN-INGATAN.md`.

## Model kedua — browsing internet atas perintah pengguna

- Memahami perintah browsing, mencari di internet, lalu merangkum
  jawaban Bahasa Indonesia yang ramah TalkBack dengan sumber dikutip.
- Izin internet yang jelas dan aman: hanya saat pengguna memberi
  perintah, tanpa pelacakan, riwayat di ponsel saja dan bisa dihapus.
- Keamanan: isi web adalah data bukan perintah; tidak memasukkan
  kata sandi, PIN, atau kode; tidak mengunduh atau memasang aplikasi
  dari hasil browsing.
- Rancangan tahapannya di `model/RANCANGAN-BROWSING.md`.

## Model ketiga — agen yang bisa bertindak

- Harapan Lutfi: model ketiga menjadi agen yang bisa bertindak,
  bukan hanya menjawab dan browsing.
- Tindakan hanya atas perintah dan persetujuan pengguna, dengan
  batas yang jelas, tercatat, dan bisa dibatalkan.
- Rinciannya dirancang sesudah model kedua terbukti, supaya fondasi
  menjawab dan browsing-nya kuat dulu.

## Tahap pembuat gambar — teks menjadi gambar, hasil harus bagus

- Sesudah model ketiga, kecerdasan buatan PLA wajib bisa membuat
  gambar dari teks dan hasilnya harus bagus, bukan asal jadi
  (perintah Lutfi 15 Desember 2026).
- Jalannya model difusi yang dipelajari sungguh-sungguh, data
  pasangan gambar-teks yang sah (domain publik/CC0 dan karya
  sendiri), dan mutu diukur dengan bank perintah gambar serta
  penilaian manusia sebelum diklaim bisa.
- Rancangan tahapannya di `model/RANCANGAN-GAMBAR.md`.

## Sasaran akhir dan skala pelatihan (rancangan Lutfi 15 Desember 2026)

- Sasaran akhir level terakhir (level 5: chatbot, penalar, agen,
  penemu, pengelola organisasi).
- Skala pelatihan model kedua ratusan juta, dua kali lipat model
  sebelumnya; model-model berikutnya naik lagi sampai miliaran bila
  ratusan juta belum cukup.
- Berkas selalu terpisah per kelompok bahasa, tidak satu berkas
  panjang, supaya ringan dan mudah tumbuh.
- Lutfi belum punya komputer/server sendiri; pelatihan dan build
  tetap di GitHub Actions dan model kecil berjalan di ponsel sampai
  laptop terbeli.

## Urutan tidak boleh dilompati

PLA v1 dituntaskan sampai 50 juta dulu. Model kedua sesudahnya.
Model ketiga sesudah model kedua. Pembuat gambar sesudah model ketiga. Setiap model dibuktikan dengan uji
terverifikasi dan uji coba Lutfi sebelum diterbitkan ke PLA Store.
