# Rancangan Pembuat Gambar dari Teks (Tahap Sesudah Model Ketiga)

Perintah Lutfi (15 Desember 2026): kecerdasan buatan PLA nanti wajib
bisa membuat gambar dari teks, dan hasilnya harus bagus. Ini tahap
sesudah PLA v1 (menjawab pertanyaan ribuan sampai 50 juta), model
kedua (browsing), dan model ketiga (agen yang bisa bertindak).
Lihat model/PETA-JALAN.md. Belum diklaim bisa sebelum terbukti hasil
gambarnya bagus.

## Cara kerja model difusi (hasil belajar)

- Saat pelatihan, gambar bersih dirusak bertahap dengan derau acak
  (forward diffusion), lalu jaringan belajar menebak derau yang
  ditambahkan pada gambar berderau beserta keterangan teksnya
  (reverse diffusion). Ulangi untuk jutaan pasangan gambar-teks.
- Saat membuat gambar, mulai dari derau acak murni, lalu derau
  dihapus sedikit demi sedikit dalam puluhan langkah, dipandu teks
  perintah lewat cross-attention dan classifier-free guidance, sampai
  gambar yang sesuai perintah muncul.
- Difusi laten bekerja di ruang terkompresi autoencoder (VAE), bukan
  piksel penuh, supaya jauh lebih ringan. Riset model ponsel
  menunjukkan arsitektur efisien di bawah 400 juta parameter dengan
  distilasi langkah bisa membuat gambar 512x512 di ponsel dalam
  hitungan detik pada perangkat kelas atas.
- Keterangan teks (caption) menentukan ketepatan mengikuti perintah:
  keterangan yang rinci dan benar membuat model paham hubungan kata
  dan piksel.

Sumber belajar:
- https://www.manning.com/preview/grokking-ai-algorithms-second-edition/chapter-12
- https://arxiv.org/html/2311.16567v1 (MobileDiffusion)
- https://arxiv.org/abs/2306.00980v1 (SnapFusion)

## Data pasangan gambar-teks yang sah dipakai

- PD12M / PD3M: 12,4 juta (subset 3,3 juta) pasangan gambar-teks dari
  gambar domain publik dan CC0 saja, dirancang untuk melatih model
  teks-ke-gambar dengan risiko hak cipta minimal.
  https://arxiv.org/abs/2410.23144?context=cs
- Koleksi museum CC0, misalnya The Met Open Access.
- Karya sendiri: foto dan gambar milik Lutfi dengan keterangan
  Bahasa Indonesia yang ditulis sendiri, termasuk gaya khas PLA.
- Render sintetis buatan sendiri untuk objek, warna, jumlah, dan
  posisi yang terkendali.
- Dihindari: dataset hasil kerukan web yang hak gambarnya kabur.
  Lisensi paket dataset tidak sama dengan hak atas gambarnya.
- Keterangan diterjemahkan dan dikurasi ke Bahasa Indonesia bertahap,
  dibersihkan dari watermark, duplikat, dan isi tidak aman.

## Tahapan pembangunan

1. Belajar dan prototipe mungil: difusi 64x64 untuk objek sederhana
   (bunga, buah, bentuk) dari data sah kecil, membuktikan pipa
   pelatihan jalan dan hasil bisa diukur.
2. Naik ke 256x256 lalu 512x512 dengan difusi laten, keterangan
   Bahasa Indonesia, dan kelompok gaya (foto, ilustrasi, poster).
3. Ringankan untuk ponsel: arsitektur efisien, distilasi langkah
   (puluhan langkah menjadi sedikit langkah), dan kuantisasi,
   tanpa mengorbankan mutu di bawah ambang yang disepakati.
4. Aplikasi ramah TalkBack: perintah Bahasa Indonesia, pilihan
   ukuran dan gaya berupa daftar vertikal, kemajuan pembuatan yang
   jujur, hasil bisa disimpan dan dibagikan, dan deskripsi hasil
   dibacakan supaya Lutfi bisa menilai tanpa melihat.
5. Keamanan dan kejujuran: gambar hasil AI diberi tanda metadata;
   tidak membuat wajah orang nyata untuk menipu, tidak meniru karya
   seniman hidup, dan penolakan aman untuk permintaan berbahaya.

## Syarat "hasilnya harus bagus" (diukur, bukan diklaim)

- Ketepatan perintah: objek, warna, jumlah, posisi, dan teks pada
  gambar sesuai perintah, diuji bank perintah gambar terkelompok.
- Mutu gambar: tajam, anatomi dan tangan wajar, tanpa watermark,
  dinilai ukuran teknis (mis. FID dan skor kesesuaian teks-gambar)
  DAN penilaian manusia.
- Verifikasi untuk Lutfi: hasil gambar dideskripsikan balik oleh
  sistem dan diperiksa visual oleh Mawar sebelum dinyatakan bagus;
  Lutfi tidak diminta menilai gambar secara visual.
- Belum dinyatakan bisa sebelum bukti gambar bagus itu ada dan
  Lutfi menyatakannya bagus.

## Batas jujur soal komputasi

Melatih model difusi bermutu tinggi butuh GPU besar dan data jutaan;
GitHub Actions gratis cukup untuk prototipe mungil, bukan model
fondasi gambar. Keputusan komputasi besar diambil bertahap dan
dilaporkan dulu, tidak dijanjikan sekarang.
