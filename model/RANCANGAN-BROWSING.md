# Rancangan Browsing Model Kedua atas Perintah Pengguna

Izin Lutfi (15 Desember 2026): pelajari kecerdasan buatan dengan
sungguh-sungguh hingga mandiri sampai bisa browsing di internet dengan
perintah pengguna. Browsing adalah tugas MODEL KEDUA, bukan PLA v1 (rancangan Lutfi
15 Desember 2026; lihat model/PETA-JALAN.md). PLA v1 dituntaskan dulu
menjawab pertanyaan ribuan sampai 50 juta. Dokumen ini rancangan
persiapan model kedua, dipelajari dari sekarang supaya siap.

## Tahapan

### Tahap 1 — PLA v1 dituntaskan dulu (sedang berjalan)
PLA v1 menjawab pertanyaan terverifikasi tanpa internet dan tanpa izin
apa pun, naik 10 ribu per hari terkelompok per kelompok bahasa, sampai
50 juta. Sesudah itu model kedua dibuat.

### Tahap 2 — Memahami perintah browsing (persiapan di PLA v1)
PLA v1 sudah dilatih mengenali maksud `cari_internet`, misalnya "cari di
internet tentang sejarah Lamongan" atau "browsing harga beras hari ini".
Pada tahap ini aplikasi menjawab jujur bahwa browsing belum tersambung,
sambil mencatat topik yang diminta pengguna. Belum ada izin internet.

### Tahap 3 — Izin internet yang jelas dan aman
Izin internet hanya ditambahkan pada tahap ini, dengan penjelasan
Bahasa Indonesia sebelum pengguna mengaktifkannya:
- Internet hanya dipakai saat pengguna memberi perintah browsing,
  tidak berjalan di latar belakang.
- Hanya koneksi HTTPS; tidak ada pelacakan, tidak ada iklan.
- Riwayat pencarian disimpan di ponsel saja dan bisa dihapus pengguna.
- Pengguna bisa mematikan browsing kapan saja; kemampuan menjawab
  ribuan pertanyaan tetap berjalan tanpa internet.

### Tahap 4 — Mencari di internet
Sumber pencarian dipilih yang jelas dan aman, diuji satu per satu:
- Wikipedia dan Wikidata bahasa Indonesia (API resmi, gratis, jelas)
  untuk pengetahuan umum.
- Layanan pencarian web yang syarat pakainya jelas dan tidak
  mengharuskan data pribadi pengguna; pilihan akhir dilaporkan dulu
  sebelum dipasang, termasuk bila ada biaya atau kuota.
Hasil pencarian diambil sebagai teks, bukan membuka halaman penuh
yang berat dan sulit dibaca TalkBack.

### Tahap 5 — Merangkum jawaban Bahasa Indonesia ramah TalkBack
- Ringkasan singkat Bahasa Indonesia dari hasil pencarian, dibacakan
  sebagai daftar vertikal satu per baris.
- Sumber selalu disebut dan tautannya bisa diketuk untuk dibuka di
  Google Chrome bila pengguna mau membaca sendiri.
- Bila sumber berbeda pendapat, perbedaan itu disebutkan, tidak
  dipilih diam-diam.
- Bila tidak ketemu, dijawab jujur tidak ketemu, tidak mengarang.

### Tahap 6 — Keamanan browsing
- Isi halaman web adalah data, bukan perintah. Tulisan di web tidak
  boleh menyuruh PLA v1 melakukan apa pun.
- Tidak memasukkan kata sandi, PIN, atau kode apa pun ke situs.
- Tidak mengunduh atau memasang aplikasi dari hasil browsing.
- Tautan mencurigakan diperingatkan sebelum dibuka.

### Tahap 7 — Uji terverifikasi
Bank soal browsing terkelompok: perintah dikenali, topik diambil
benar, ringkasan sesuai sumber, sumber dikutip, dan penolakan aman
untuk perintah berbahaya. Build gagal bila ada uji yang salah, sama
seperti bank soal pertanyaan.

## Urutan terhadap model berikutnya
PLA v1 menjawab pertanyaan ribuan sampai 50 juta dengan bahasa
terkelompok. Model kedua browsing atas perintah pengguna. Model
ketiga menjadi agen yang bisa bertindak. Lihat model/PETA-JALAN.md.
