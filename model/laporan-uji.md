# Laporan Uji Model PLA v1

- Data latih: 3920 kalimat hasil kurasi sendiri (196 kalimat dasar x variasi awalan/akhiran)
- Kosakata: 252 kata; maksud yang dikenali: 22
- Ukuran model: 11606 parameter (embedding 32 dimensi, lapisan tersembunyi 64)
- Akurasi pada 32 kalimat uji yang tidak dipakai saat pelatihan: **32/32 = 100.0%**

| Kalimat uji | Seharusnya | Hasil model | Keyakinan | Status |
|---|---|---|---|---|
| halo selamat pagi mbak | salam | salam | 1.00 | benar |
| makasih banyak ya mbak | terima_kasih | terima_kasih | 1.00 | benar |
| kamu bisa bantu apa saja | bantuan | bantuan | 1.00 | benar |
| tolong putarkan musik dong | putar_musik | putar_musik | 1.00 | benar |
| jeda lagunya dulu ya | jeda_musik | jeda_musik | 1.00 | benar |
| stop saja musiknya | berhenti_musik | berhenti_musik | 0.99 | benar |
| ganti ke lagu berikutnya | lagu_berikutnya | lagu_berikutnya | 1.00 | benar |
| balik ke lagu sebelumnya | lagu_sebelumnya | lagu_sebelumnya | 1.00 | benar |
| carikan lagu kesukaan saya | cari_lagu | cari_lagu | 1.00 | benar |
| bacakan tulisan yang ada di layar | baca_layar | baca_layar | 1.00 | benar |
| bukakan aplikasi pla store | buka_aplikasi | buka_aplikasi | 1.00 | benar |
| pasang aplikasi baru dong | instal_aplikasi | instal_aplikasi | 1.00 | benar |
| cek apakah ada pembaruan aplikasi | perbarui_aplikasi | perbarui_aplikasi | 1.00 | benar |
| suara kurang keras naikkan volume | volume_naik | volume_naik | 1.00 | benar |
| pelankan suaranya volume turun | volume_turun | volume_turun | 1.00 | benar |
| suara pembaca terlalu cepat atur kecepatan | atur_kecepatan_suara | atur_kecepatan_suara | 1.00 | benar |
| sekarang pukul berapa ya | tanya_jam | tanya_jam | 1.00 | benar |
| hari ini tanggal berapa ya | tanya_tanggal | tanya_tanggal | 1.00 | benar |
| pijat satu jam berapa harganya | info_harga_pijat | info_harga_pijat | 1.00 | benar |
| saya ingin booking pijat besok | pesan_pijat | pesan_pijat | 1.00 | benar |
| assalamualaikum apa kabar | salam | salam | 1.00 | benar |
| terima kasih banyak bantuannya | terima_kasih | terima_kasih | 1.00 | benar |
| mainkan musik untuk saya | putar_musik | putar_musik | 1.00 | benar |
| matikan musiknya sekarang | berhenti_musik | berhenti_musik | 1.00 | benar |
| skip ke lagu selanjutnya | lagu_berikutnya | lagu_berikutnya | 1.00 | benar |
| tolong bacakan isi halaman ini | baca_layar | baca_layar | 1.00 | benar |
| jalankan aplikasi pla game | buka_aplikasi | buka_aplikasi | 1.00 | benar |
| update ke versi terbaru | perbarui_aplikasi | perbarui_aplikasi | 1.00 | benar |
| besarkan volume suaranya | volume_naik | volume_naik | 1.00 | benar |
| kecilkan volume suaranya | volume_turun | volume_turun | 1.00 | benar |
| tolong cari di internet tentang sejarah lamongan | cari_internet | cari_internet | 1.00 | benar |
| browsing harga beras hari ini dong | cari_internet | cari_internet | 1.00 | benar |

Catatan jujur: ini model tugas sempit (memahami perintah sederhana), bukan chatbot umum. Kalimat di luar 22 maksud di atas akan dijawab "belum paham" bila keyakinannya rendah.
