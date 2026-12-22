# Rancangan Pengelompokan Bahasa PLA v1

Izin dan rancangan Lutfi (15 Desember 2026): model ditingkatkan terus
dengan hitungan kemampuan dalam ribuan — mulai 10 ribu pertanyaan, naik
10 ribu per hari, tidak boleh turun, sampai jutaan baru model baru.
Kalau sudah tembus 50 juta, bahasanya dibuat terkelompok supaya tidak
panjang, enak dipakai, dan bisa menampung ribuan.

## Prinsip

1. **Terkelompok sejak awal.** Kemampuan tidak ditumpuk dalam satu berkas
   panjang. Setiap kelompok bahasa berdiri sendiri: data pengetahuan,
   bank soal, dan hitungannya sendiri. Fondasinya dipasang sekarang,
   bukan menunggu 50 juta, supaya tidak bongkar ulang di tengah jalan.
2. **Hitungan dalam ribuan.** Kemampuan dilaporkan dalam ribuan
   (10 ribu, 20 ribu, dan seterusnya), bukan puluhan atau ratusan.
   Manifest bank soal menyimpan total dan jumlah per kelompok dalam
   satuan ribu.
3. **Naik tidak boleh turun.** Kelompok dan kategori lama tidak dihapus.
   Kenaikan harian minimal 10 ribu pertanyaan terverifikasi baru.
4. **Tembus 50 juta = model baru.** PLA v1 ditingkatkan sampai 50 juta
   pertanyaan terverifikasi. Di titik itu model baru dibuat dengan
   bahasa yang sudah terkelompok penuh.

## Kelompok bahasa saat ini

- `hitungan` — tambah, kurang, kali, bagi, persen, kuadrat, akar kuadrat.
- `satuan-dan-angka` — konversi satuan dan angka ke kata.
- `geografi` — ibukota provinsi dan negara.
- `kalender-dan-waktu` — bulan, hari, dan urutannya.
- `bahasa` — sinonim dan antonim.
- `pengetahuan` — fakta umum dan info Pijat Lutfi Anwar.
- `percakapan` — percakapan sehari-hari.
- `pecahan-dan-desimal` — tambah/kurang pecahan, pecahan ke desimal,
  desimal ke persen (16 Desember 2026, 3.000 soal).
- `geometri` — luas dan keliling persegi, persegi panjang, segitiga
  (16 Desember 2026, 3.000 soal).
- `bilangan-romawi` — angka ke romawi dan romawi ke angka
  (16 Desember 2026, 1.500 soal).
- `suhu` — Celsius ke Fahrenheit dan sebaliknya
  (16 Desember 2026, 1.500 soal).
- `bilangan-istimewa` — genap/ganjil, bilangan prima, banyak faktor
  (16 Desember 2026, 1.500 soal).
- `waktu-dan-tanggal-hitungan` — menit/detik/jam/hari/bulan hitungan
  dan hari ditambah sekian hari (17 Desember 2026, 3.200 soal).
- `belanja-dan-uang` — total belanja, uang kembalian, harga setelah
  diskon (17 Desember 2026, 2.500 soal).
- `perbandingan-dan-skala` — sederhanakan perbandingan, jarak
  sebenarnya dari skala peta, kecepatan rata-rata
  (17 Desember 2026, 2.200 soal).
- `pola-bilangan` — suku berikutnya dan suku ke-n pola aritmetika
  (17 Desember 2026, 1.700 soal).
- `konversi-luas-volume-data` — konversi luas, volume kubik, dan data
  digital biner 1024 (17 Desember 2026, 1.700 soal).

- `geometri-lanjutan-dan-bangun-ruang` — luas jajar genjang/trapesium,
  keliling segitiga, volume kubus/balok (18 Desember 2026, 3.200 soal).
- `pecahan-lanjutan` — kali/bagi pecahan, pecahan ke persen
  (18 Desember 2026, 2.400 soal).
- `bilangan-berpangkat-dan-kelipatan` — pangkat tiga, FPB, KPK,
  kelipatan ke-n (18 Desember 2026, 2.700 soal).
- `statistika-dasar` — rata-rata, median, jangkauan
  (18 Desember 2026, 2.000 soal).
- `satuan-jumlah` — lusin, kodi, gros, rim (18 Desember 2026, 1.400 soal).
- Pengetahuan Indonesia ditambah 24 fakta kurasi sendiri
  (18 Desember 2026).

Total terkumpul 18 Desember 2026: 44.047 soal (44,047 ribu), naik
11.724 dari 32.323 pada 17 Desember 2026, dan naik 23.024 dari 21.023
pada paket 16 Desember 2026. Pengumpulan 17–18 Desember ini disimpan di
cabang pengumpulan-mingguan dan baru diterapkan ke aplikasi pada paket
mingguan 23 Desember 2026.

- `kalender-nusantara` — urutan bulan Hijriah dan Jawa, pasaran, weton,
  neptu, tahun windu (19 Desember 2026, 177 soal).
- `lingkaran-dan-sudut` — luas/keliling lingkaran (pi 3,14) dan sudut
  ketiga segitiga (19 Desember 2026, 100 soal contoh pola).
- `persamaan-dan-jarak` — persamaan linear sederhana, jarak dan waktu
  tempuh, tahun kabisat (19 Desember 2026, 160 soal contoh pola).
- `perintah-aplikasi-pla` — cara instal/perbarui/buka lewat PLA Store,
  putar lagu, volume, jam, weton, ingatan, Beranda (19 Desember 2026,
  20 soal).
- Pengetahuan Indonesia/pelajaran ditambah 36 fakta, percakapan 24,
  sinonim dan antonim masing-masing 20 kata baru (19 Desember 2026).

Pengumpulan 19 Desember 2026 menggantikan 13.280 soal variasi angka
berulang dari pola lama dengan 597 kemampuan sungguhan di atas. Total
bank soal menjadi 31.364 soal dalam 26 kelompok dan 80 kategori; total
turun karena penggantian soal berulang, kemampuan sungguhannya naik dan
tidak turun. Sisa kelompok yang masih menggelembung digantikan bertahap
pada putaran berikutnya sampai contoh per pola tinggal secukupnya.
Pengumpulan tetap di cabang pengumpulan-mingguan, paket mingguan
berikutnya 23 Desember 2026.

- Kelompok baru 23 Desember 2026 (paket mingguan, kejar hari kosong):
  `bahasa-inggris` (543 kata dua arah), `bahasa-jawa` (293 krama),
  `peribahasa-dan-kata-baku` (127+157), `unsur-kimia` (118 dua arah),
  `surat-al-quran` (114 dua arah), `pahlawan-dan-budaya` (76+130),
  `singkatan-dan-hari-besar` (192+35),
  `asmaul-husna-malaikat-nabi` (99+10+25), `geografi-indonesia`
  (171 geografi + 504 ibukota kabupaten/kota + 28 kecamatan Lamongan),
  serta alat pola baru `bangun-ruang-lanjutan`, `matematika-lanjutan`,
  `bilangan-basis`, `fisika-dasar`, `uang-dan-usaha`, `suhu-lanjutan`
  (54 pola, contoh secukupnya). Sinonim/antonim dan ibukota negara
  diperluas di kelompok lama. Contoh per pola lama dikecilkan menjadi
  sekitar 40; total bank 9.271 soal dalam 41 kelompok. Total turun
  karena soal berulang digantikan, kemampuan sungguhan naik.

## Cara menampung jutaan sampai 50 juta

- Bank soal disimpan per kelompok (`app/src/test/resources/bank-soal/`
  berisi satu berkas per kelompok plus `manifest.json`), bukan satu
  berkas raksasa. Uji unit membaca manifest lalu menjalankan semua
  kelompok; kelompok bisa diuji sejajar supaya CI tetap cepat.
- Pengetahuan aplikasi dipecah per kelompok yang sama dan dimuat
  seperlunya (kelompok yang ditanyakan saja), supaya aplikasi tetap
  ringan walau pengetahuan membesar.
- Soal hitungan dan konversi tidak perlu disimpan satu per satu di
  aplikasi: mesin jawab menghitungnya langsung, jadi kelompok hitungan
  bisa menampung jutaan kombinasi tanpa membengkakkan APK. Yang
  disimpan adalah bank soal ujinya, terkelompok dan terkompresi bila
  sudah besar.
- Indeks kata kunci memetakan pertanyaan ke kelompoknya, jadi menambah
  kelompok baru tidak memperlambat kelompok lama.
