# Rancangan model PLA terpisah dari aplikasi

Arah Bos, 23 Desember 2026: model seperti Gemini dan Meta, tinggal
diunduh. Aplikasi diinstal sekali, tidak diupdate terus-terusan
hanya karena model bertambah pintar.

## Susunan

- Berkas model terpisah dari APK: model pengenal maksud dan
  pengetahuan dalam satu paket model berversi.
- Katalog model di repo PLA: nama, versi, ukuran, tingkatan
  (mini untuk RAM 3-4 GB, menengah RAM 6-8 GB, besar di atasnya),
  alamat unduh, dan sidik jari SHA-256.
- Unduh di dalam aplikasi hanya atas ketukan pengguna, persen
  diumumkan TalkBack, bisa lanjut kalau putus (Range), sidik jari
  diperiksa sebelum dipakai, tanda tangan paket diperiksa.
- Model baru disimpan di tempatnya sendiri, diganti tanpa instal
  ulang aplikasi. Unduhan gagal atau sidik jari tidak cocok:
  aplikasi tetap jalan dengan model lama, tidak rusak.
- Model bawaan kecil tetap tertanam supaya aplikasi langsung bisa
  dipakai sebelum unduh apa pun dan tetap jalan tanpa internet.
- Pilihan ukuran menyesuaikan RAM HP; hanya tingkatan yang
  benar-benar ada yang ditampilkan.
- Izin internet hanya untuk mengunduh model atas ketukan pengguna.
  Ini bukan browsing; browsing tetap tugas model kedua.
