# Rancangan Penyatuan PLA AI Mandiri dengan Semua Aplikasi PLA

Perintah Lutfi 15 Desember 2026 pukul 17.01 WIB: PLA AI Mandiri wajib
menyatu di semua aplikasi PLA yang sudah dibuat. Satu kesatuan.

## Prinsip

- Perintah pengguna ke PLA v1 dijalankan sungguhan di aplikasi PLA
  yang berwenang, bukan hanya dijawab "siap".
- Jalur perintah memakai intent Android dengan lampiran baku:
  `pla_perintah` (misalnya instal, perbarui, putar), `pla_aplikasi`
  (nama), `pla_paket` (nama paket), `pla_isi` (judul lagu dan
  sejenisnya).
- Keamanan: semua aplikasi PLA memakai satu kunci tanda tangan yang
  sama. Tahap berikutnya tiap aplikasi menyatakan izin khusus
  tingkat tanda tangan (signature) `id.pla.izin.PERINTAH`, sehingga
  hanya aplikasi PLA bertanda tangan sama yang bisa saling
  memerintah. Aplikasi luar tidak bisa.
- Tindakan yang mengubah keadaan (instal, hapus, bayar, kirim atas
  nama pengguna) selalu menunggu ketukan/persetujuan pengguna di
  aplikasi tujuan. AI membuka dan menyiapkan, pengguna memutuskan.
- Bila aplikasi tujuan belum terpasang atau belum menerima perintah,
  AI mengatakannya jujur dan menawarkan jalan berikutnya, tidak diam.

## Peta aplikasi dan perintahnya

- PLA Player (com.pla.player): putar lagu, jeda, berhenti, lagu
  berikutnya/sebelumnya. Tahap 1 berjalan lewat perintah
  putar-dari-pencarian standar dan tombol media. Tambalan PLA Player
  berikutnya: menerima perintah itu langsung dan memutar hasil
  pertama, plus menerima lampiran pla_perintah=putar.
- PLA Store (id.pla.store): instal dan perbarui aplikasi. Tahap 1
  AI membuka PLA Store dengan lampiran perintah dan nama aplikasi.
  Tambalan PLA Store berikutnya: langsung membuka halaman aplikasi
  yang dimaksud dan menyorot tombol Instal aplikasi/Perbarui
  aplikasi, tetap menunggu ketukan pengguna.
- PLA Game (com.pla.game), pla-Manager (com.pla.manajer), PLA Voice
  Keyboard (com.pla.voice), TTS2 (com.pla.tts), PLA Installer
  (id.pla.installer), PLA Room Player (com.pla.roomplayer), Tap-Tap
  Layar (com.pla.humantap): tahap 1 perintah buka aplikasi berjalan
  sungguhan; perintah khusus tiap aplikasi menyusul per aplikasi.
- Nusantara AI dan PLA Pembaca Layar: nama paket diverifikasi dulu
  dari repo masing-masing sebelum disambungkan, tidak ditebak.
  Nusantara AI kelak menerima perintah putar qari/surah dan lagu
  karya; Pembaca Layar menerima perintah baca layar lewat layanan
  aksesibilitasnya.
- Volume naik/turun dijalankan langsung oleh AI di ponsel.

## Tahapan

1. Tahap 1 (selesai di PLA AI Mandiri): daftar aplikasi PLA, buka
   aplikasi sungguhan, instal/perbarui membuka PLA Store dengan
   lampiran perintah, musik nyata, volume nyata, jawaban jujur bila
   aplikasi belum terpasang.
2. Tahap 2: tambalan PLA Player menerima perintah putar langsung;
   tambalan PLA Store membuka halaman aplikasi yang dimaksud.
3. Tahap 3: izin tanda tangan bersama dan penerima perintah di tiap
   aplikasi PLA, satu per satu dengan bukti uji.
4. Tahap 4: Nusantara AI dan Pembaca Layar disambungkan sesudah nama
   paket dan jalurnya terverifikasi.
