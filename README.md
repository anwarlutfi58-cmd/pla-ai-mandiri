# PLA AI Mandiri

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
