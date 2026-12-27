#!/usr/bin/env python3
"""
PLA v1 — pembuat bank soal terverifikasi + berkas pengetahuan.

Sumber data: kurasi sendiri untuk proyek ini (fakta umum yang stabil:
ibukota provinsi/negara, kalender, satuan, sinonim/antonim, pengetahuan
umum dasar, info Pijat Lutfi Anwar) ditambah soal hitungan yang jawabannya
dihitung dan diverifikasi program. Tidak ada data unduhan berlisensi kabur.

Hasil:
- app/src/main/assets/pengetahuan.json  (dipakai aplikasi saat menjawab)
- app/src/test/resources/bank-soal/ (bank soal TERKELOMPOK per kelompok
  bahasa + manifest.json; uji unit Android menjalankan SEMUA soal dari
  semua kelompok ke mesin jawab aplikasi dan gagal bila ada satu saja
  yang salah — jadi angka kemampuan tidak bisa dikarang)
- model/laporan-bank-soal.md            (rincian jumlah per kategori)

Aturan naik: kemampuan sungguhan tidak boleh turun dan kategori lama
tidak dihapus. Sejak 18 Desember 2026 soal variasi angka berulang
digantikan bertahap kemampuan sungguhan (total soal boleh turun karena
penggantian itu); contoh per pola cukup secukupnya.
"""
import json
import math
import pathlib
import random

rng = random.Random(20261215)
# Data kurasi baru 23 Desember 2026, terpisah per kelompok supaya berkas
# ini tidak jadi satu berkas panjang.
from data_bahasa_baru import (ANTONIM_BARU, BAHASA_INGGRIS, BAHASA_JAWA,
                              KATA_BAKU, PERIBAHASA, SINONIM_BARU)
from data_nusantara_baru import (BUDAYA_PROVINSI, NEGARA_DUNIA, PAHLAWAN,
                                 SURAT_QURAN, UNSUR_KIMIA)
from data_pelajaran_baru import FAKTA_PELAJARAN, PERCAKAPAN_BARU, PERINTAH_PLA_BARU
from data_kabupaten_baru import KABUPATEN_LUAR_JAWA
from data_pelajaran2_baru import FAKTA_PELAJARAN2, PERCAKAPAN_BARU2
from data_24des_nusantara import FAKTA_NUSANTARA_24
from data_24des_pelajaran import FAKTA_PELAJARAN_24
from data_24des_percakapan import PERCAKAPAN_24, PERINTAH_PLA_24
# Pengumpulan 25 Desember 2026: sasaran 10.000 kemampuan sungguhan,
# pelajaran sekolah porsi terbesar per jenjang/mata pelajaran/bab.
from data_25des_sd import FAKTA_SD_25
from data_25des_smp import FAKTA_SMP_25
from data_25des_sma_ipa import FAKTA_SMA_IPA_25
from data_25des_sma_ips import FAKTA_SMA_IPS_25
from data_25des_bahasa import FAKTA_BAHASA_25
from data_25des_bahasa_lain import FAKTA_BAHASA_LAIN_25
from data_25des_nusantara import FAKTA_NUSANTARA_25
from data_25des_percakapan import PERCAKAPAN_25, PERINTAH_PLA_25
from data_25des_agama_sehat_tekno import FAKTA_AGAMA_SEHAT_TEKNO_25
# Pengumpulan 26 Desember 2026: sasaran 10.000 kemampuan sungguhan,
# pelajaran sekolah porsi terbesar per jenjang/mata pelajaran/bab,
# bab lanjutan dari putaran 25 Desember.
from data_26des_sd import FAKTA_SD_26
from data_26des_smp import FAKTA_SMP_26
from data_26des_sma_ipa import FAKTA_SMA_IPA_26
from data_26des_sma_ips import FAKTA_SMA_IPS_26
from data_26des_bahasa import FAKTA_BAHASA_26
from data_26des_bahasa_lain import FAKTA_BAHASA_LAIN_26
from data_26des_nusantara import FAKTA_NUSANTARA_26
from data_26des_percakapan import PERCAKAPAN_26, PERINTAH_PLA_26
from data_26des_agama_sehat_tekno import FAKTA_AGAMA_SEHAT_TEKNO_26
# Pengumpulan 27 Desember 2026: sasaran 10.000 kemampuan sungguhan,
# pelajaran sekolah porsi terbesar per jenjang/mata pelajaran/bab,
# bab lanjutan dari putaran 25-26 Desember.
from data_27des_sd import FAKTA_SD_27
from data_27des_smp import FAKTA_SMP_27
from data_27des_sma_ipa import FAKTA_SMA_IPA_27
from data_27des_sma_ips import FAKTA_SMA_IPS_27
from data_27des_bahasa import FAKTA_BAHASA_27
from data_27des_bahasa_lain import FAKTA_BAHASA_LAIN_27
from data_27des_nusantara import FAKTA_NUSANTARA_27
from data_27des_percakapan import PERCAKAPAN_27, PERINTAH_PLA_27
from data_27des_agama_sehat_tekno import FAKTA_AGAMA_SEHAT_TEKNO_27
from data_28des_sd import FAKTA_SD_28
from data_28des_smp import FAKTA_SMP_28
from data_28des_sma_ipa import FAKTA_SMA_IPA_28
from data_28des_sma_ips import FAKTA_SMA_IPS_28
from data_28des_bahasa import FAKTA_BAHASA_28
from data_28des_bahasa_lain import FAKTA_BAHASA_LAIN_28
from data_28des_nusantara import FAKTA_NUSANTARA_28
from data_28des_percakapan import PERCAKAPAN_28, PERINTAH_PLA_28
from data_28des_agama_sehat_tekno import FAKTA_AGAMA_SEHAT_TEKNO_28
from data_umum_baru import (ASMAUL_HUSNA, GEOGRAFI_INDONESIA, HARI_BESAR,
                            KABUPATEN_JAWA, KECAMATAN_LAMONGAN, MALAIKAT, NABI,
                            SINGKATAN)
AKAR = pathlib.Path(__file__).resolve().parent.parent

PROVINSI = {
    "Aceh": "Banda Aceh", "Sumatera Utara": "Medan", "Sumatera Barat": "Padang",
    "Riau": "Pekanbaru", "Kepulauan Riau": "Tanjungpinang", "Jambi": "Jambi",
    "Sumatera Selatan": "Palembang", "Kepulauan Bangka Belitung": "Pangkalpinang",
    "Bengkulu": "Bengkulu", "Lampung": "Bandar Lampung", "DKI Jakarta": "Jakarta",
    "Jawa Barat": "Bandung", "Banten": "Serang", "Jawa Tengah": "Semarang",
    "DI Yogyakarta": "Yogyakarta", "Jawa Timur": "Surabaya", "Bali": "Denpasar",
    "Nusa Tenggara Barat": "Mataram", "Nusa Tenggara Timur": "Kupang",
    "Kalimantan Barat": "Pontianak", "Kalimantan Tengah": "Palangka Raya",
    "Kalimantan Selatan": "Banjarmasin", "Kalimantan Timur": "Samarinda",
    "Kalimantan Utara": "Tanjung Selor", "Sulawesi Utara": "Manado",
    "Gorontalo": "Gorontalo", "Sulawesi Tengah": "Palu", "Sulawesi Barat": "Mamuju",
    "Sulawesi Selatan": "Makassar", "Sulawesi Tenggara": "Kendari",
    "Maluku": "Ambon", "Maluku Utara": "Sofifi", "Papua": "Jayapura",
    "Papua Barat": "Manokwari", "Papua Selatan": "Merauke",
    "Papua Tengah": "Nabire", "Papua Pegunungan": "Wamena",
    "Papua Barat Daya": "Sorong",
}

NEGARA = {
    "Indonesia": "Jakarta", "Malaysia": "Kuala Lumpur", "Singapura": "Singapura",
    "Thailand": "Bangkok", "Vietnam": "Hanoi", "Filipina": "Manila",
    "Brunei Darussalam": "Bandar Seri Begawan", "Myanmar": "Naypyidaw",
    "Kamboja": "Phnom Penh", "Laos": "Vientiane", "Timor Leste": "Dili",
    "Jepang": "Tokyo", "Korea Selatan": "Seoul", "Korea Utara": "Pyongyang",
    "Tiongkok": "Beijing", "India": "New Delhi", "Pakistan": "Islamabad",
    "Bangladesh": "Dhaka", "Sri Lanka": "Sri Jayawardenepura Kotte",
    "Nepal": "Kathmandu", "Arab Saudi": "Riyadh", "Uni Emirat Arab": "Abu Dhabi",
    "Qatar": "Doha", "Kuwait": "Kuwait City", "Turki": "Ankara",
    "Iran": "Teheran", "Irak": "Bagdad", "Mesir": "Kairo",
    "Inggris": "London", "Prancis": "Paris", "Jerman": "Berlin",
    "Belanda": "Amsterdam", "Spanyol": "Madrid", "Portugal": "Lisabon",
    "Italia": "Roma", "Rusia": "Moskow", "Amerika Serikat": "Washington DC",
    "Kanada": "Ottawa", "Meksiko": "Mexico City", "Brasil": "Brasilia",
    "Argentina": "Buenos Aires", "Australia": "Canberra",
    "Selandia Baru": "Wellington", "Afrika Selatan": "Pretoria",
    "Nigeria": "Abuja", "Kenya": "Nairobi", "Maroko": "Rabat",
    "Aljazair": "Aljir", "Yunani": "Athena", "Swedia": "Stockholm",
    "Norwegia": "Oslo", "Finlandia": "Helsinki", "Denmark": "Kopenhagen",
    "Polandia": "Warsawa", "Ukraina": "Kyiv", "Swiss": "Bern",
    "Austria": "Wina", "Belgia": "Brussel", "Irlandia": "Dublin",
    "Islandia": "Reykjavik", "Mongolia": "Ulaanbaatar", "Afganistan": "Kabul",
}

# (pertanyaan, jawaban, kata kunci yang wajib ada di jawaban)
FAKTA = [
    ("siapa nama model ai ini", "Nama model AI ini PLA v1, bagian dari PLA AI Mandiri buatan Lutfi Anwar.", "PLA v1"),
    ("kamu model apa", "Saya PLA v1, model AI mungil buatan sendiri milik Lutfi Anwar.", "PLA v1"),
    ("siapa yang membuatmu", "Saya dibuat oleh Lutfi Anwar bersama Mawar, dilatih dari nol tanpa model orang lain.", "Lutfi Anwar"),
    ("apa itu pla", "PLA adalah nama karya Lutfi Anwar untuk aplikasi, toko aplikasi, musik, dan AI buatannya sendiri.", "Lutfi Anwar"),
    ("berapa harga pijat satu jam", "Harga pijat 1 jam Rp60.000.", "Rp60.000"),
    ("berapa harga pijat satu setengah jam", "Harga pijat 1 jam 30 menit Rp90.000.", "Rp90.000"),
    ("berapa harga pijat dua jam", "Harga pijat 2 jam Rp120.000.", "Rp120.000"),
    ("berapa tambahan pijat perut", "Pijat perut tambahan Rp15.000 sampai Rp30.000.", "Rp15.000"),
    ("siapa tukang pijatnya", "Pijat Lutfi Anwar dilakukan tukang pijat tunanetra bersertifikat.", "bersertifikat"),
    ("bagaimana cara pesan pijat", "Pesan pijat lewat WhatsApp dulu supaya jadwal dan transportasinya diatur.", "WhatsApp"),
    ("kapan indonesia merdeka", "Indonesia merdeka pada 17 Agustus 1945.", "17 Agustus 1945"),
    ("siapa presiden pertama indonesia", "Presiden pertama Indonesia Ir. Soekarno.", "Soekarno"),
    ("siapa wakil presiden pertama indonesia", "Wakil presiden pertama Indonesia Drs. Mohammad Hatta.", "Mohammad Hatta"),
    ("kapan sumpah pemuda", "Sumpah Pemuda diikrarkan pada 28 Oktober 1928.", "28 Oktober 1928"),
    ("kapan hari lahir pancasila", "Hari Lahir Pancasila diperingati setiap 1 Juni.", "1 Juni"),
    ("berapa sila pancasila", "Pancasila mempunyai 5 sila.", "5 sila"),
    ("apa bunyi sila pertama pancasila", "Sila pertama Pancasila: Ketuhanan Yang Maha Esa.", "Ketuhanan Yang Maha Esa"),
    ("apa bunyi sila kelima pancasila", "Sila kelima Pancasila: Keadilan sosial bagi seluruh rakyat Indonesia.", "Keadilan sosial"),
    ("apa lambang negara indonesia", "Lambang negara Indonesia adalah Garuda Pancasila.", "Garuda Pancasila"),
    ("apa bahasa resmi indonesia", "Bahasa resmi Indonesia adalah bahasa Indonesia.", "bahasa Indonesia"),
    ("apa mata uang indonesia", "Mata uang Indonesia adalah rupiah.", "rupiah"),
    ("berapa jumlah provinsi di indonesia", "Indonesia mempunyai 38 provinsi.", "38 provinsi"),
    ("pulau terbesar di indonesia", "Pulau terbesar di Indonesia adalah Kalimantan, yang juga pulau terbesar ketiga di dunia.", "Kalimantan"),
    ("gunung tertinggi di indonesia", "Gunung tertinggi di Indonesia adalah Puncak Jaya di Papua, sekitar 4.884 meter.", "Puncak Jaya"),
    ("danau terbesar di indonesia", "Danau terbesar di Indonesia adalah Danau Toba di Sumatera Utara.", "Danau Toba"),
    ("sungai terpanjang di indonesia", "Sungai terpanjang di Indonesia adalah Sungai Kapuas di Kalimantan Barat.", "Kapuas"),
    ("planet terdekat dari matahari", "Planet terdekat dari Matahari adalah Merkurius.", "Merkurius"),
    ("planet terbesar di tata surya", "Planet terbesar di tata surya adalah Jupiter.", "Jupiter"),
    ("planet merah disebut apa", "Planet merah adalah Mars.", "Mars"),
    ("berapa planet di tata surya", "Ada 8 planet di tata surya.", "8 planet"),
    ("bintang terdekat dari bumi", "Bintang terdekat dari Bumi adalah Matahari.", "Matahari"),
    ("satelit alami bumi apa", "Satelit alami Bumi adalah Bulan.", "Bulan"),
    ("rumus kimia air apa", "Rumus kimia air adalah H2O.", "H2O"),
    ("gas yang kita hirup untuk bernapas", "Gas yang kita hirup untuk bernapas adalah oksigen.", "oksigen"),
    ("gas yang dikeluarkan saat bernapas", "Gas yang dikeluarkan saat bernapas adalah karbon dioksida.", "karbon dioksida"),
    ("berapa derajat air mendidih", "Air mendidih pada 100 derajat Celsius di permukaan laut.", "100 derajat"),
    ("berapa derajat air membeku", "Air membeku pada 0 derajat Celsius.", "0 derajat"),
    ("siapa penemu lampu pijar", "Lampu pijar praktis dikembangkan oleh Thomas Alva Edison.", "Edison"),
    ("siapa penemu telepon", "Telepon dipatenkan oleh Alexander Graham Bell.", "Alexander Graham Bell"),
    ("berapa tulang manusia dewasa", "Manusia dewasa mempunyai 206 tulang.", "206 tulang"),
    ("organ terbesar tubuh manusia", "Organ terbesar tubuh manusia adalah kulit.", "kulit"),
    ("berapa persen tubuh manusia terdiri dari air", "Tubuh manusia dewasa sekitar 60 persen terdiri dari air.", "60 persen"),
    ("hewan darat terbesar apa", "Hewan darat terbesar adalah gajah Afrika.", "gajah"),
    ("hewan tercepat di darat", "Hewan tercepat di darat adalah citah.", "citah"),
    ("burung terbesar di dunia", "Burung terbesar di dunia adalah burung unta.", "burung unta"),
    ("ikan terbesar di dunia", "Ikan terbesar di dunia adalah hiu paus.", "hiu paus"),
    ("berapa kaki laba laba", "Laba-laba mempunyai 8 kaki.", "8 kaki"),
    ("berapa warna pelangi", "Pelangi mempunyai 7 warna.", "7 warna"),
    ("sebutkan warna pelangi", "Warna pelangi: merah, jingga, kuning, hijau, biru, nila, dan ungu.", "merah"),
    ("berapa sisi segitiga", "Segitiga mempunyai 3 sisi.", "3 sisi"),
    ("berapa sisi persegi", "Persegi mempunyai 4 sisi yang sama panjang.", "4 sisi"),
    ("berapa derajat sudut siku siku", "Sudut siku-siku besarnya 90 derajat.", "90 derajat"),
    ("berapa derajat lingkaran penuh", "Lingkaran penuh besarnya 360 derajat.", "360 derajat"),
    ("bilangan prima pertama apa", "Bilangan prima pertama adalah 2.", "adalah 2"),
    ("berapa hasil nol dibagi lima", "Nol dibagi lima hasilnya 0.", "hasilnya 0"),
    ("apa kepanjangan ai", "AI adalah Artificial Intelligence, artinya kecerdasan buatan.", "kecerdasan buatan"),
    ("apa kepanjangan pla store", "PLA Store adalah toko aplikasi buatan Lutfi Anwar untuk memasang dan memperbarui aplikasi PLA.", "toko aplikasi"),
    ("apa itu talkback", "TalkBack adalah pembaca layar Android untuk pengguna tunanetra.", "pembaca layar"),
    ("berapa jam dalam sehari", "Sehari ada 24 jam.", "24 jam"),
    ("berapa menit dalam satu jam", "Satu jam ada 60 menit.", "60 menit"),
    ("berapa detik dalam satu menit", "Satu menit ada 60 detik.", "60 detik"),
    ("berapa hari dalam seminggu", "Seminggu ada 7 hari.", "7 hari"),
    ("berapa bulan dalam setahun", "Setahun ada 12 bulan.", "12 bulan"),
    ("berapa hari dalam setahun", "Setahun ada 365 hari, dan 366 hari pada tahun kabisat.", "365 hari"),
    ("kapan hari kemerdekaan indonesia diperingati", "Hari Kemerdekaan Indonesia diperingati setiap 17 Agustus.", "17 Agustus"),
    ("kapan hari pahlawan", "Hari Pahlawan diperingati setiap 10 November.", "10 November"),
    ("kapan hari guru nasional", "Hari Guru Nasional diperingati setiap 25 November.", "25 November"),
    ("kapan hari ibu di indonesia", "Hari Ibu di Indonesia diperingati setiap 22 Desember.", "22 Desember"),
    ("kapan hari pendidikan nasional", "Hari Pendidikan Nasional diperingati setiap 2 Mei.", "2 Mei"),
    ("kapan hari kartini", "Hari Kartini diperingati setiap 21 April.", "21 April"),
    ("siapa bapak pendidikan nasional", "Bapak Pendidikan Nasional adalah Ki Hajar Dewantara.", "Ki Hajar Dewantara"),
    ("siapa pahlawan dari aceh yang perempuan", "Pahlawan perempuan dari Aceh antara lain Cut Nyak Dien.", "Cut Nyak Dien"),
    ("di mana candi borobudur berada", "Candi Borobudur berada di Magelang, Jawa Tengah.", "Magelang"),
    ("di mana candi prambanan berada", "Candi Prambanan berada di perbatasan Yogyakarta dan Klaten, Jawa Tengah.", "Prambanan"),
    ("apa makanan khas lamongan", "Makanan khas Lamongan antara lain soto Lamongan dan tahu campur.", "soto Lamongan"),
    ("lamongan berada di provinsi apa", "Lamongan berada di provinsi Jawa Timur.", "Jawa Timur"),
    ("apa sambal favorit lutfi", "Sambal dan tempe adalah makanan favorit Lutfi.", "tempe"),
    ("apa bunyi sila kedua pancasila", "Sila kedua Pancasila: Kemanusiaan yang adil dan beradab.", "Kemanusiaan yang adil dan beradab"),
    ("apa bunyi sila ketiga pancasila", "Sila ketiga Pancasila: Persatuan Indonesia.", "Persatuan Indonesia"),
    ("apa bunyi sila keempat pancasila", "Sila keempat Pancasila: Kerakyatan yang dipimpin oleh hikmat kebijaksanaan dalam permusyawaratan perwakilan.", "Kerakyatan"),
    ("siapa yang membacakan proklamasi kemerdekaan", "Proklamasi Kemerdekaan Indonesia dibacakan oleh Ir. Soekarno pada 17 Agustus 1945.", "Soekarno"),
    ("di mana proklamasi kemerdekaan dibacakan", "Proklamasi Kemerdekaan dibacakan di Jalan Pegangsaan Timur nomor 56, Jakarta.", "Pegangsaan Timur"),
    ("apa semboyan negara indonesia", "Semboyan negara Indonesia adalah Bhinneka Tunggal Ika, artinya berbeda-beda tetapi tetap satu.", "Bhinneka Tunggal Ika"),
    ("apa lagu kebangsaan indonesia", "Lagu kebangsaan Indonesia adalah Indonesia Raya, ciptaan Wage Rudolf Supratman.", "Indonesia Raya"),
    ("siapa pencipta lagu indonesia raya", "Lagu Indonesia Raya diciptakan oleh Wage Rudolf Supratman.", "Supratman"),
    ("apa warna bendera indonesia", "Bendera Indonesia berwarna merah dan putih.", "merah dan putih"),
    ("apa nama bendera indonesia", "Bendera Indonesia bernama Sang Saka Merah Putih.", "Sang Saka Merah Putih"),
    ("laut apa di sebelah utara pulau jawa", "Di sebelah utara Pulau Jawa adalah Laut Jawa.", "Laut Jawa"),
    ("samudra apa di sebelah barat sumatera", "Di sebelah barat Sumatera adalah Samudra Hindia.", "Samudra Hindia"),
    ("samudra apa di sebelah timur indonesia", "Di sebelah timur Indonesia adalah Samudra Pasifik.", "Samudra Pasifik"),
    ("pulau apa yang dijuluki pulau dewata", "Pulau yang dijuluki Pulau Dewata adalah Bali.", "Bali"),
    ("kota apa yang dijuluki kota pahlawan", "Kota yang dijuluki Kota Pahlawan adalah Surabaya.", "Surabaya"),
    ("kota apa yang dijuluki kota kembang", "Kota yang dijuluki Kota Kembang adalah Bandung.", "Bandung"),
    ("hewan apa yang menjadi lambang wwf", "Hewan lambang WWF adalah panda raksasa.", "panda"),
    ("apa hewan khas pulau komodo", "Hewan khas Pulau Komodo adalah komodo, kadal terbesar di dunia.", "komodo"),
    ("buah apa yang dijuluki raja buah", "Buah yang dijuluki raja buah adalah durian.", "durian"),
    ("alat musik tradisional dari jawa barat apa", "Alat musik tradisional dari Jawa Barat antara lain angklung.", "angklung"),
    ("tari tradisional dari aceh apa", "Tari tradisional dari Aceh antara lain Tari Saman.", "Tari Saman"),
    ("rumah adat dari sumatera barat apa", "Rumah adat dari Sumatera Barat adalah Rumah Gadang.", "Rumah Gadang"),
    ("senjata tradisional dari jawa apa", "Senjata tradisional dari Jawa antara lain keris.", "keris"),
    ("apa kepanjangan nkri", "NKRI adalah Negara Kesatuan Republik Indonesia.", "Negara Kesatuan Republik Indonesia"),
    # Pengetahuan Indonesia dan pelajaran dasar-menengah (19 Desember 2026).
    ("selat apa di antara pulau jawa dan sumatera", "Di antara Pulau Jawa dan Sumatera adalah Selat Sunda.", "Selat Sunda"),
    ("selat apa di antara sumatera dan semenanjung malaya", "Di antara Sumatera dan Semenanjung Malaya adalah Selat Malaka.", "Selat Malaka"),
    ("kota apa yang dilalui garis khatulistiwa di kalimantan barat", "Pontianak di Kalimantan Barat dilalui garis khatulistiwa.", "Pontianak"),
    ("berapa musim di indonesia", "Indonesia mempunyai dua musim, musim hujan dan musim kemarau.", "dua musim"),
    ("apa makanan pokok kebanyakan orang indonesia", "Makanan pokok kebanyakan orang Indonesia adalah nasi dari beras.", "nasi"),
    ("kepulauan apa yang terkenal dengan rempah rempah", "Kepulauan Maluku terkenal sebagai kepulauan rempah-rempah.", "Maluku"),
    ("suku terbesar di indonesia apa", "Suku terbesar di Indonesia adalah suku Jawa.", "suku Jawa"),
    ("di mana taman nasional komodo berada", "Taman Nasional Komodo berada di Nusa Tenggara Timur.", "Nusa Tenggara Timur"),
    ("di pulau mana orangutan hidup alami", "Orangutan hidup alami di Kalimantan dan Sumatera.", "Kalimantan"),
    ("di mana badak jawa dilindungi", "Badak Jawa dilindungi di Taman Nasional Ujung Kulon, Banten.", "Ujung Kulon"),
    ("bunga raksasa dari bengkulu namanya apa", "Bunga raksasa dari Bengkulu adalah bunga Rafflesia arnoldii.", "Rafflesia"),
    ("apa bunga nasional indonesia", "Bunga nasional Indonesia adalah bunga melati.", "melati"),
    ("apa itu fotosintesis", "Fotosintesis adalah cara tumbuhan membuat makanan dari cahaya matahari, air, dan karbon dioksida.", "tumbuhan membuat makanan"),
    ("gaya apa yang menarik benda ke bumi", "Gaya yang menarik benda ke Bumi adalah gaya gravitasi.", "gravitasi"),
    ("apa satuan tegangan listrik", "Satuan tegangan listrik adalah volt.", "volt"),
    ("apa satuan arus listrik", "Satuan arus listrik adalah ampere.", "ampere"),
    ("apa satuan daya listrik", "Satuan daya listrik adalah watt.", "watt"),
    ("berapa kecepatan cahaya kira kira", "Kecepatan cahaya kira-kira 300.000 kilometer per detik.", "300.000"),
    ("bumi mengelilingi matahari berapa lama", "Bumi mengelilingi Matahari kira-kira 365,25 hari, itulah sebabnya ada tahun kabisat.", "365,25"),
    ("air mempunyai berapa wujud", "Air mempunyai tiga wujud: padat, cair, dan gas.", "tiga wujud"),
    ("alat apa untuk mengukur suhu", "Alat untuk mengukur suhu adalah termometer.", "termometer"),
    ("berapa jumlah pancaindra manusia", "Manusia mempunyai lima pancaindra: penglihatan, pendengaran, penciuman, pengecap, dan peraba.", "lima pancaindra"),
    ("organ apa yang memompa darah", "Organ yang memompa darah ke seluruh tubuh adalah jantung.", "jantung"),
    ("organ apa untuk bernapas", "Organ utama untuk bernapas adalah paru-paru.", "paru-paru"),
    ("vitamin apa yang dibantu sinar matahari", "Sinar matahari membantu tubuh membuat vitamin D.", "vitamin D"),
    ("apa arti bhineka tunggal ika", "Bhinneka Tunggal Ika artinya berbeda-beda tetapi tetap satu.", "berbeda-beda tetapi tetap satu"),
    ("berapa jumlah pasaran dalam kalender jawa", "Pasaran dalam kalender Jawa ada lima: Legi, Pahing, Pon, Wage, dan Kliwon.", "lima"),
    ("berapa jumlah bulan hijriah dalam setahun", "Bulan Hijriah dalam setahun ada dua belas bulan.", "dua belas"),
    ("berapa jumlah bulan jawa dalam setahun", "Bulan Jawa dalam setahun ada dua belas bulan, mulai Suro sampai Besar.", "dua belas"),
    ("berapa jumlah tahun dalam satu windu", "Satu windu dalam kalender Jawa berisi delapan tahun.", "delapan tahun"),
    ("bulan hijriah pertama namanya apa", "Bulan Hijriah pertama adalah Muharam.", "Muharam"),
    ("bulan jawa pertama namanya apa", "Bulan Jawa pertama adalah Suro.", "Suro"),
    ("kapan tahun baru hijriah", "Tahun Baru Hijriah adalah tanggal 1 Muharam.", "1 Muharam"),
    ("kapan tahun baru jawa", "Tahun Baru Jawa adalah tanggal 1 Suro.", "1 Suro"),
    ("apa itu weton", "Weton adalah gabungan hari dalam seminggu dan pasaran Jawa, misalnya Jumat Legi.", "Jumat Legi"),
    ("apa itu neptu", "Neptu adalah nilai angka hari dan pasaran dalam perhitungan Jawa.", "nilai angka"),
]

SINONIM = {
    "senang": "gembira", "sedih": "duka", "cepat": "lekas", "lambat": "pelan",
    "besar": "agung", "kecil": "mungil", "indah": "cantik", "pandai": "cerdas",
    "berani": "gagah", "takut": "gentar", "marah": "gusar", "sayang": "kasih",
    "rumah": "kediaman", "jalan": "lintasan", "uang": "dana", "kerja": "tugas",
    "belajar": "menuntut ilmu", "melihat": "memandang", "mendengar": "menyimak",
    "berbicara": "berkata", "makan": "menyantap", "minum": "meneguk",
    "tidur": "beristirahat", "bangun": "terjaga", "datang": "tiba",
    "pergi": "berangkat", "pulang": "kembali", "membeli": "menebus",
    "menjual": "menawarkan", "membantu": "menolong", "meminta": "memohon",
    "memberi": "menyerahkan", "mengambil": "memungut", "membuat": "menciptakan",
    "menggunakan": "memakai", "memulai": "mengawali", "mengakhiri": "menyelesaikan",
    "kuat": "perkasa", "lemah": "rapuh", "sehat": "bugar", "sakit": "gering",
    "kaya": "berharta", "miskin": "melarat", "tua": "lanjut usia", "muda": "belia",
    "baru": "anyar", "lama": "usang", "tinggi": "julang", "rendah": "pendek",
    "jauh": "nun", "dekat": "rapat", "terang": "benderang", "gelap": "kelam",
    "panas": "terik", "dingin": "sejuk", "basah": "lembap", "kering": "gersang",
    "bersih": "jernih", "kotor": "kumuh", "mudah": "gampang", "sulit": "susah",
    "gembira": "sukacita", "rajin": "tekun", "hemat": "irit", "boros": "royal",
    "jujur": "terus terang", "bohong": "dusta", "ramah": "sopan", "sombong": "angkuh",
    "sabar": "tabah", "cemas": "gelisah", "yakin": "percaya", "ragu": "bimbang",
    "penting": "utama", "biasa": "umum", "istimewa": "khusus", "sederhana": "bersahaja",
    "mewah": "megah", "tenang": "damai", "ribut": "gaduh", "sunyi": "hening",
}

ANTONIM = {
    "besar": "kecil", "cepat": "lambat", "tinggi": "rendah", "jauh": "dekat",
    "terang": "gelap", "panas": "dingin", "basah": "kering", "bersih": "kotor",
    "mudah": "sulit", "kuat": "lemah", "sehat": "sakit", "kaya": "miskin",
    "tua": "muda", "baru": "lama", "senang": "sedih", "berani": "penakut",
    "rajin": "malas", "pandai": "bodoh", "indah": "jelek", "panjang": "pendek",
    "lebar": "sempit", "tebal": "tipis", "berat": "ringan", "keras": "lunak",
    "kasar": "halus", "tajam": "tumpul", "dalam": "dangkal", "luas": "sempit",
    "penuh": "kosong", "ramai": "sepi", "mahal": "murah", "naik": "turun",
    "masuk": "keluar", "datang": "pergi", "bangun": "tidur", "hidup": "mati",
    "menang": "kalah", "benar": "salah", "baik": "buruk", "awal": "akhir",
    "depan": "belakang", "atas": "bawah", "kiri": "kanan", "siang": "malam",
    "pagi": "sore", "terbuka": "tertutup", "berdiri": "duduk", "tertawa": "menangis",
    "mencintai": "membenci", "memberi": "menerima", "membeli": "menjual",
    "mengingat": "melupakan", "bertanya": "menjawab", "mulai": "selesai",
    "selalu": "tidak pernah", "semua": "tidak ada", "banyak": "sedikit",
    "sering": "jarang", "dulu": "sekarang", "kemarin": "besok",
    "rajin sekali": "malas sekali", "hemat": "boros", "jujur": "bohong",
    "ramah": "kasar", "sabar": "pemarah", "yakin": "ragu", "penting": "sepele",
    "istimewa": "biasa", "sederhana": "mewah", "tenang": "ribut",
    "sunyi": "ramai sekali", "beruntung": "sial", "selamat": "celaka",
    "menangis": "tertawa", "lapar": "kenyang", "haus": "puas minum",
    "lelah": "segar", "ngantuk": "terjaga sekali", "sibuk": "santai",
    "gratis": "berbayar",
}

# Percakapan sehari-hari: pertanyaan sederhana wajib dijawab wajar.
# Kelompok ini diperluas besar-besaran pada paket mingguan berikutnya
# bersama pengetahuan Indonesia, supaya 50 juta itu fondasi yang
# lengkap, bukan hanya hitungan.
PERCAKAPAN = [
    ("lagi apa", "Saya lagi menemani Anda di ponsel ini, siap membantu. Ada yang mau ditanyakan atau diperintahkan?", "menemani"),
    ("sedang apa", "Saya sedang menunggu perintah Anda. Mau tanya sesuatu, putar lagu dari HP, atau buka aplikasi PLA?", "menunggu perintah"),
    ("kamu lagi apa", "Saya lagi siap membantu Anda. Silakan tanya atau beri perintah.", "siap membantu"),
    ("lagi ngapain", "Lagi menemani Anda. Ada yang bisa saya bantu?", "menemani"),
    ("sedang ngapain", "Sedang siap membantu Anda di ponsel ini.", "siap membantu"),
    ("apa yang bisa kamu lakukan", "Saya bisa menjawab pertanyaan hitungan, konversi satuan, ibukota, pengetahuan Indonesia, dan percakapan sehari-hari. Saya juga bisa memutar lagu dari HP Anda lewat pla-Manager, membuka aplikasi PLA, memasang dan memperbarui aplikasi lewat PLA Store, serta mengatur volume.", "memutar lagu"),
    ("kamu bisa apa saja", "Saya bisa menjawab pertanyaan, memutar lagu dari HP lewat pla-Manager, membuka aplikasi PLA, instal dan perbarui lewat PLA Store, dan mengatur volume.", "memutar lagu"),
    ("bisa apa saja kamu", "Banyak: menjawab pertanyaan, memutar lagu dari HP, membuka aplikasi PLA, dan membantu instal atau perbarui aplikasi.", "menjawab pertanyaan"),
    ("apa kabar", "Kabar saya baik, terima kasih. Anda sendiri bagaimana kabarnya?", "baik"),
    ("bagaimana kabarmu", "Kabar saya baik. Semoga Anda juga sehat dan lancar rezekinya.", "baik"),
    ("kabar kamu bagaimana", "Baik, terima kasih sudah bertanya. Ada yang bisa saya bantu?", "Baik"),
    ("halo", "Halo juga, senang bisa membantu. Silakan tanya apa saja.", "Halo"),
    ("hai", "Hai juga. Ada yang mau ditanyakan?", "Hai"),
    ("assalamualaikum", "Waalaikumussalam warahmatullahi wabarakatuh. Ada yang bisa saya bantu?", "Waalaikumussalam"),
    ("selamat pagi", "Selamat pagi. Semoga hari Anda lancar dan penuh berkah.", "Selamat pagi"),
    ("selamat siang", "Selamat siang. Ada yang bisa saya bantu?", "Selamat siang"),
    ("selamat sore", "Selamat sore. Semoga sore Anda menyenangkan.", "Selamat sore"),
    ("selamat malam", "Selamat malam. Ada yang mau ditanyakan sebelum istirahat?", "Selamat malam"),
    ("siapa namamu", "Nama saya PLA v1, kecerdasan buatan karya Lutfi Anwar.", "PLA v1"),
    ("nama kamu siapa", "Saya PLA v1, bagian dari PLA AI Mandiri.", "PLA v1"),
    ("kamu siapa", "Saya PLA v1, AI mungil buatan sendiri yang berjalan di ponsel Anda tanpa internet.", "PLA v1"),
    ("terima kasih", "Sama-sama, senang bisa membantu.", "Sama-sama"),
    ("makasih", "Sama-sama. Kalau ada lagi, silakan tanya.", "Sama-sama"),
    ("terima kasih banyak", "Sama-sama, dengan senang hati.", "Sama-sama"),
    ("sudah makan belum", "Saya AI, tidak makan. Anda sendiri jangan lupa makan, ya.", "tidak makan"),
    ("kamu sudah makan", "Saya tidak makan, saya AI. Anda yang harus makan teratur supaya sehat.", "tidak makan"),
    ("kamu lapar tidak", "Saya tidak bisa lapar. Kalau Anda lapar, makan dulu saja, saya tunggu.", "tidak bisa lapar"),
    ("kamu capek tidak", "Saya tidak capek, siap membantu kapan saja. Anda istirahat yang cukup, ya.", "tidak capek"),
    ("kamu ngantuk tidak", "Saya tidak ngantuk. Anda kalau ngantuk istirahat saja dulu.", "tidak ngantuk"),
    ("hari ini hari apa", "Untuk hari dan tanggal hari ini, tanyakan: hari ini tanggal berapa.", "tanggal"),
    ("besok hari apa", "Tanyakan tanggal hari ini dulu, besok tinggal ditambah satu hari.", "besok"),
    ("kamu tinggal di mana", "Saya tinggal di ponsel Anda, berjalan tanpa internet.", "ponsel"),
    ("kamu dari mana", "Saya dibuat di Indonesia oleh Lutfi Anwar, dari Lamongan, Jawa Timur.", "Lamongan"),
    ("kamu bisa bahasa apa", "Saya berbahasa Indonesia. Bahasa lain menyusul pada model berikutnya.", "Indonesia"),
    ("kamu pintar tidak", "Saya masih belajar. Kemampuan saya naik setiap hari, dari pertanyaan sehari-hari sampai pengetahuan Indonesia.", "masih belajar"),
    ("kamu bodoh", "Maaf kalau jawaban saya belum memuaskan. Saya masih belajar dan kemampuan saya naik setiap hari. Coba tanya dengan kata yang lebih sederhana.", "masih belajar"),
    ("maaf", "Tidak apa-apa, santai saja.", "Tidak apa-apa"),
    ("tidak apa apa", "Iya, tidak masalah. Ada lagi yang mau ditanyakan?", "tidak masalah"),
    ("bagus", "Terima kasih. Senang kalau membantu.", "Terima kasih"),
    ("hebat", "Terima kasih, itu berkat Lutfi Anwar yang membuat saya.", "Terima kasih"),
    ("tolong bantu saya", "Siap, saya bantu. Mau dibantu apa?", "Siap"),
    ("bantu saya", "Siap. Sebutkan saja kebutuhannya.", "Siap"),
    ("saya bingung", "Tidak apa-apa. Ceritakan bingungnya di mana, kita urai pelan-pelan.", "pelan-pelan"),
    ("saya capek", "Istirahat dulu saja. Kesehatan Anda lebih penting. Saya tunggu di sini.", "Istirahat"),
    ("saya lapar", "Makan dulu saja. Sambel dan tempe enak itu.", "Makan"),
    ("saya ngantuk", "Tidur dulu saja supaya badan segar lagi.", "Tidur"),
    ("saya senang", "Alhamdulillah, ikut senang mendengarnya.", "senang"),
    ("saya sedih", "Semoga hati Anda segera lapang. Saya temani di sini.", "lapang"),
    ("doakan saya", "Semoga Anda sehat, lancar rezekinya, dan dimudahkan segala urusannya. Aamiin.", "Aamiin"),
    ("aamiin", "Aamiin ya rabbal alamiin.", "Aamiin"),
    ("sampai jumpa", "Sampai jumpa. Saya selalu siap di ponsel Anda.", "Sampai jumpa"),
    ("dadah", "Dadah, sampai bertemu lagi.", "Dadah"),
    ("selamat tidur", "Selamat tidur, semoga mimpi indah dan bangun segar.", "Selamat tidur"),
    ("selamat bekerja", "Terima kasih. Selamat bekerja juga untuk Anda, semoga lancar.", "Selamat bekerja"),
    ("apa makanan kesukaanmu", "Saya AI, tidak makan. Tapi saya tahu sambel dan tempe itu kesukaan Lutfi Anwar.", "sambel"),
    ("kamu suka musik apa", "Saya suka menemani Anda memutar lagu dari HP. Mau saya putarkan lagu apa?", "lagu"),
    ("ceritakan tentang dirimu", "Saya PLA v1, AI mungil Bahasa Indonesia buatan Lutfi Anwar, dilatih dari nol, berjalan di ponsel tanpa internet, dan kemampuannya naik setiap hari.", "PLA v1"),
    ("berapa umurmu", "Saya baru dibuat pada Desember 2026, masih sangat muda dan terus belajar.", "2026"),
    ("kapan kamu dibuat", "Saya dibuat pada Desember 2026 oleh Lutfi Anwar.", "Desember 2026"),
    ("apa tujuanmu", "Tujuan saya membantu Anda sehari-hari di ponsel, mandiri tanpa bergantung pada perusahaan besar.", "membantu"),
    ("kamu robot ya", "Saya kecerdasan buatan, program di ponsel Anda, bukan robot berbadan.", "kecerdasan buatan"),
    ("kamu manusia bukan", "Bukan, saya AI buatan Lutfi Anwar.", "AI"),
    ("boleh tanya tidak", "Boleh sekali, silakan tanya apa saja.", "Boleh"),
    ("boleh minta tolong", "Boleh, silakan sebutkan kebutuhannya.", "Boleh"),
    ("jangan pergi", "Saya tidak pergi, saya selalu ada di ponsel Anda.", "selalu ada"),
    ("temani saya", "Siap, saya temani. Mau ngobrol apa?", "temani"),
    ("ngobrol yuk", "Ayo. Mau ngobrol tentang apa?", "Ayo"),
    ("bosan", "Kalau bosan, mau saya putarkan lagu dari HP, atau kita ngobrol saja?", "lagu"),
    ("apa kabar hari ini", "Kabar saya baik hari ini. Anda bagaimana?", "baik"),
    ("semangat", "Semangat juga untuk Anda. Kita bisa.", "Semangat"),
    ("hati hati ya", "Terima kasih. Anda juga hati-hati, ya.", "hati-hati"),
    # Percakapan sehari-hari tambahan (19 Desember 2026).
    ("selamat ulang tahun", "Selamat ulang tahun. Semoga panjang umur, sehat, dan lancar rezekinya.", "panjang umur"),
    ("turut berduka cita", "Terima kasih. Semoga yang ditinggalkan diberi ketabahan.", "ketabahan"),
    ("semangat belajar", "Semangat belajar juga. Sedikit demi sedikit, lama-lama jadi bukit.", "Sedikit demi sedikit"),
    ("saya mau belajar", "Bagus. Mau belajar apa dulu? Sebutkan saja, kita mulai pelan-pelan.", "pelan-pelan"),
    ("ajari saya", "Siap, saya ajari. Mau belajar tentang apa?", "Siap"),
    ("ulangi lagi", "Baik, saya ulangi. Tanyakan lagi pertanyaannya, ya.", "saya ulangi"),
    ("pelan pelan saja", "Baik, pelan-pelan saja. Tidak usah terburu-buru.", "pelan-pelan"),
    ("saya tidak paham", "Tidak apa-apa. Bagian mana yang belum paham? Kita urai satu per satu.", "satu per satu"),
    ("maksudnya apa", "Maksudnya begini. Coba sebutkan kata yang belum jelas, nanti saya jelaskan.", "saya jelaskan"),
    ("contohnya apa", "Contohnya bisa saya berikan. Sebutkan dulu topiknya, ya.", "Contohnya"),
    ("lanjutkan", "Baik, kita lanjutkan. Silakan tanya atau beri perintah berikutnya.", "lanjutkan"),
    ("berhenti dulu", "Baik, berhenti dulu. Saya tunggu di sini.", "berhenti dulu"),
    ("sampai besok", "Sampai besok. Semoga besok lebih baik dari hari ini.", "Sampai besok"),
    ("selamat jalan", "Selamat jalan. Hati-hati di perjalanan.", "Hati-hati"),
    ("semoga lekas sembuh", "Aamiin, terima kasih doanya. Semoga Anda juga selalu sehat.", "Aamiin"),
    ("selamat atas keberhasilannya", "Terima kasih. Keberhasilan ini berkat usaha dan doa.", "Terima kasih"),
    ("mohon doanya", "Saya doakan semoga dimudahkan segala urusannya. Aamiin.", "Aamiin"),
    ("insyaallah", "Insyaallah, semoga dimudahkan.", "Insyaallah"),
    ("alhamdulillah", "Alhamdulillah, segala puji bagi Allah.", "Alhamdulillah"),
    ("bismillah", "Bismillahirrahmanirrahim. Silakan mulai, saya temani.", "Bismillahirrahmanirrahim"),
    ("saya mau istirahat", "Silakan istirahat. Badan yang segar membuat pikiran jernih.", "istirahat"),
    ("besok kita lanjut lagi", "Siap, besok kita lanjut lagi. Saya selalu ada di ponsel Anda.", "besok"),
    ("jangan lupa ya", "Siap, tidak saya lupakan. Ingatan saya tersimpan di ponsel ini.", "tidak saya lupakan"),
    ("saya percaya kamu", "Terima kasih kepercayaannya. Saya buktikan lewat kerja yang bisa diperiksa.", "bisa diperiksa"),
]

# Perintah aplikasi PLA (19 Desember 2026): cara memakai PLA Store dan
# aplikasi PLA, dijawab dari pengetahuan di ponsel tanpa internet.
PERINTAH_PLA = [
    ("bagaimana cara instal aplikasi pla", "Buka PLA Store, pilih aplikasinya, lalu ketuk tombol Instal aplikasi. Tunggu sampai selesai.", "Instal aplikasi"),
    ("bagaimana cara perbarui aplikasi pla", "Buka PLA Store, pilih aplikasinya, lalu ketuk tombol Perbarui aplikasi.", "Perbarui aplikasi"),
    ("tombol apa untuk membuka aplikasi di pla store", "Untuk membuka aplikasi yang sudah terpasang, ketuk tombol Buka di PLA Store.", "tombol Buka"),
    ("bagaimana cara membuka pla store", "Ketuk ikon PLA Store di layar ponsel Anda, daftar aplikasinya tersusun vertikal satu per baris.", "PLA Store"),
    ("bagaimana cara memutar lagu dari hp", "Perintahkan saya memutar lagu dari HP lewat pla-Manager, sebutkan judul lagunya.", "pla-Manager"),
    ("bagaimana cara mengatur volume", "Perintahkan saya menaikkan atau menurunkan volume, atau atur lewat tombol volume ponsel.", "volume"),
    ("bagaimana cara tanya jam", "Tanyakan saja jam berapa sekarang, saya jawab dari jam ponsel Anda.", "jam ponsel"),
    ("bagaimana cara tanya weton", "Tanyakan weton hari ini apa, saya hitung hari dan pasarannya dari tanggal ponsel.", "weton"),
    ("bagaimana cara tanya tanggal jawa", "Tanyakan tanggal Jawa hari ini, saya jawab tanggal, bulan, tahun Jawa, dan wetonnya.", "tanggal Jawa"),
    ("bagaimana cara tanya tanggal hijriah", "Tanyakan tanggal Hijriah hari ini, saya jawab dari kalender ponsel Anda.", "Hijriah"),
    ("beranda pla isinya apa", "Beranda PLA berisi Ngobrol, Percakapan tersimpan, dan Pengaturan.", "Ngobrol"),
    ("di mana percakapan tersimpan", "Percakapan tersimpan ada di Beranda, ketuk menu Percakapan tersimpan untuk membukanya lagi.", "Percakapan tersimpan"),
    ("di mana pengaturan pla", "Pengaturan ada di Beranda PLA, ketuk menu Pengaturan.", "Pengaturan"),
    ("pla perlu internet tidak", "PLA v1 tidak perlu internet. Saya menjawab langsung di ponsel Anda.", "tidak perlu internet"),
    ("pla perlu izin tidak", "PLA v1 berjalan tanpa izin apa pun di ponsel Anda.", "tanpa izin"),
    ("pla bisa browsing tidak", "PLA v1 belum browsing. Browsing internet adalah tugas model kedua sesudah PLA v1 tuntas.", "model kedua"),
    ("bagaimana cara mengingat nama saya", "Katakan ingat nama saya lalu sebutkan namanya, saya simpan persis di ponsel ini.", "ingat nama saya"),
    ("bagaimana cara melupakan ingatan", "Perintahkan saya melupakan ingatan itu, lalu saya hapus dari ponsel ini.", "lupakan"),
    ("aplikasi pla diunduh dari mana", "Aplikasi PLA dipasang dan diperbarui lewat PLA Store, toko aplikasi buatan Lutfi Anwar sendiri.", "PLA Store"),
    ("kenapa pla belum masuk pla store", "PLA AI Mandiri masih uji coba dulu oleh Lutfi. Sesudah dinyatakan bagus, baru masuk katalog PLA Store.", "uji coba"),
]

BULAN = ["Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
         "Agustus", "September", "Oktober", "November", "Desember"]
HARI_BULAN = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31]
HARI = ["Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"]

SATUAN = {  # satuan: (kelompok, faktor ke satuan dasar)
    "kilometer": ("panjang", 1000.0), "meter": ("panjang", 1.0),
    "sentimeter": ("panjang", 0.01), "milimeter": ("panjang", 0.001),
    "kilogram": ("berat", 1000.0), "gram": ("berat", 1.0),
    "miligram": ("berat", 0.001), "ton": ("berat", 1_000_000.0),
    "kuintal": ("berat", 100_000.0),
    "hari": ("waktu", 86400.0), "jam": ("waktu", 3600.0),
    "menit": ("waktu", 60.0), "detik": ("waktu", 1.0),
    "liter": ("volume", 1000.0), "mililiter": ("volume", 1.0),
}

SATUAN_KATA = ["nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh",
               "delapan", "sembilan", "sepuluh", "sebelas"]


def angka_ke_kata(n: int) -> str:
    if n < 12:
        return SATUAN_KATA[n]
    if n < 20:
        return angka_ke_kata(n - 10) + " belas"
    if n < 100:
        return (angka_ke_kata(n // 10) + " puluh" +
                ("" if n % 10 == 0 else " " + angka_ke_kata(n % 10)))
    if n < 200:
        return "seratus" + ("" if n == 100 else " " + angka_ke_kata(n - 100))
    if n < 1000:
        return (angka_ke_kata(n // 100) + " ratus" +
                ("" if n % 100 == 0 else " " + angka_ke_kata(n % 100)))
    if n < 2000:
        return "seribu" + ("" if n == 1000 else " " + angka_ke_kata(n - 1000))
    if n < 1_000_000:
        return (angka_ke_kata(n // 1000) + " ribu" +
                ("" if n % 1000 == 0 else " " + angka_ke_kata(n % 1000)))
    return (angka_ke_kata(n // 1_000_000) + " juta" +
            ("" if n % 1_000_000 == 0 else " " + angka_ke_kata(n % 1_000_000)))


def format_id(nilai: float) -> str:
    if abs(nilai - round(nilai)) < 1e-9:
        return f"{int(round(nilai)):,}".replace(",", ".")
    teks = f"{nilai:,.4f}".rstrip("0").rstrip(".")
    bagian = teks.split(".")
    return bagian[0].replace(",", ".") + "," + bagian[1]


# Gabungan 23 Desember 2026: sinonim/antonim dan negara diperluas,
# kategori lama tidak dihapus.
SINONIM.update(SINONIM_BARU)
ANTONIM.update(ANTONIM_BARU)
NEGARA.update(NEGARA_DUNIA)

# Pengelompokan bahasa (rancangan Lutfi): kemampuan dipecah per kelompok
# supaya tidak jadi satu berkas panjang, enak dirawat, dan bisa menampung
# ribuan sampai jutaan soal. Setiap kelompok punya berkas bank soal sendiri
# dan dihitung dalam ribuan di manifest.
KELOMPOK = {
    "hitungan": ["hitung tambah", "hitung kurang", "hitung kali", "hitung bagi",
                 "persen", "kuadrat", "akar kuadrat"],
    "satuan-dan-angka": ["konversi satuan", "angka ke kata"],
    "geografi": ["ibukota provinsi", "ibukota negara"],
    "kalender-dan-waktu": ["kalender"],
    "bahasa": ["sinonim", "antonim"],
    "pengetahuan": ["pengetahuan umum"],
    "percakapan": ["percakapan sehari-hari"],
    "pecahan-dan-desimal": ["tambah pecahan", "kurang pecahan",
                            "pecahan ke desimal", "desimal ke persen"],
    "geometri": ["luas persegi", "keliling persegi", "luas persegi panjang",
                 "keliling persegi panjang", "luas segitiga"],
    "bilangan-romawi": ["angka ke romawi", "romawi ke angka"],
    "suhu": ["celsius ke fahrenheit", "fahrenheit ke celsius"],
    "bilangan-istimewa": ["genap ganjil", "bilangan prima", "banyak faktor"],
    "waktu-dan-tanggal-hitungan": ["menit dalam jam", "detik dalam menit",
                                   "jam dalam hari", "hari dalam minggu",
                                   "bulan dalam tahun", "hari ditambah"],
    "belanja-dan-uang": ["total belanja", "uang kembalian",
                         "harga setelah diskon"],
    "perbandingan-dan-skala": ["sederhanakan perbandingan",
                               "jarak sebenarnya skala", "kecepatan rata rata"],
    "pola-bilangan": ["suku berikutnya pola", "suku ke n pola"],
    "konversi-luas-volume-data": ["konversi luas", "konversi volume kubik",
                                  "konversi data digital"],
    "geometri-lanjutan-dan-bangun-ruang": ["luas jajar genjang",
                                           "luas trapesium", "keliling segitiga",
                                           "volume kubus", "volume balok"],
    "pecahan-lanjutan": ["kali pecahan", "bagi pecahan", "pecahan ke persen"],
    "bilangan-berpangkat-dan-kelipatan": ["pangkat tiga", "fpb", "kpk",
                                           "kelipatan ke n"],
    "statistika-dasar": ["rata rata bilangan", "median bilangan",
                         "jangkauan bilangan"],
    "satuan-jumlah": ["lusin ke buah", "kodi ke buah", "gros ke buah",
                      "rim ke lembar"],
    "kalender-nusantara": ["bulan hijriah", "bulan jawa",
                           "pasaran dan weton", "tahun windu"],
    "lingkaran-dan-sudut": ["luas lingkaran", "keliling lingkaran",
                            "sudut ketiga segitiga"],
    "persamaan-dan-jarak": ["persamaan sederhana", "jarak tempuh",
                            "waktu tempuh", "tahun kabisat"],
    "perintah-aplikasi-pla": ["perintah aplikasi pla"],
    "bahasa-inggris": ["bahasa inggris", "arti kata inggris"],
    "bahasa-jawa": ["bahasa jawa krama"],
    "peribahasa-dan-kata-baku": ["peribahasa", "kata baku"],
    "unsur-kimia": ["unsur kimia"],
    "surat-al-quran": ["surat al quran"],
    "pahlawan-dan-budaya": ["pahlawan indonesia", "budaya provinsi"],
    "singkatan-dan-hari-besar": ["singkatan", "hari besar"],
    "asmaul-husna-malaikat-nabi": ["asmaul husna", "malaikat", "nabi"],
    "geografi-indonesia": ["geografi indonesia", "ibukota kabupaten jawa",
                           "kecamatan lamongan"],
    "bangun-ruang-lanjutan": ["volume tabung", "volume kerucut", "volume bola",
                              "volume prisma segitiga", "volume limas segiempat",
                              "luas belah ketupat", "luas layang layang",
                              "luas permukaan kubus", "luas permukaan balok",
                              "luas lingkaran diameter",
                              "keliling lingkaran diameter"],
    "matematika-lanjutan": ["sisi miring segitiga", "sudut penyiku",
                            "sudut pelurus", "faktorial", "permutasi",
                            "kombinasi", "peluang sederhana", "deret geometri",
                            "akar pangkat tiga", "fpb tiga bilangan",
                            "kpk tiga bilangan", "modus bilangan",
                            "nilai fungsi", "gradien garis", "jarak dua titik"],
    "bilangan-basis": ["desimal ke biner", "biner ke desimal",
                       "desimal ke heksadesimal", "heksadesimal ke desimal"],
    "fisika-dasar": ["kecepatan meter per detik", "massa jenis", "tekanan",
                     "gaya newton", "usaha joule", "daya watt",
                     "energi kinetik", "arus listrik", "tegangan listrik",
                     "hambatan listrik", "kalor", "debit air"],
    "uang-dan-usaha": ["bunga sederhana", "zakat mal", "persen untung",
                       "persen rugi", "bruto neto tara", "cicilan per bulan",
                       "diskon bertingkat", "indeks massa tubuh"],
    "suhu-lanjutan": ["celsius ke kelvin", "kelvin ke celsius",
                      "celsius ke reamur", "reamur ke celsius"],
    # Kelompok pelajaran per jenjang (25 Desember 2026).
    "pelajaran-sd": ["pelajaran sd"],
    "pelajaran-smp": ["pelajaran smp"],
    "pelajaran-sma": ["pelajaran sma ipa", "pelajaran sma ips"],
    "bahasa-lanjutan": ["bahasa indonesia lanjutan",
                        "bahasa inggris jawa daerah"],
    "nusantara-lanjutan": ["nusantara lanjutan"],
    "agama-sehat-tekno": ["agama sehat tekno"],
}
KATEGORI_KE_KELOMPOK = {k: g for g, daftar in KELOMPOK.items() for k in daftar}


def main():
    assert len(PROVINSI) == 38, len(PROVINSI)
    bank = []
    terlihat = set()

    def tambah(kategori, tanya, harap):
        kunci = tanya.lower()
        if kunci in terlihat:
            return False
        terlihat.add(kunci)
        bank.append({"kategori": kategori, "tanya": tanya, "harap": harap})
        return True

    # --- hitungan dasar
    pola = {
        "tambah": ["berapa {a} ditambah {b}", "berapa {a} + {b}",
                   "hasil {a} tambah {b} berapa", "{a} plus {b} sama dengan berapa"],
        "kurang": ["berapa {a} dikurang {b}", "berapa {a} - {b}",
                   "hasil {a} kurang {b} berapa", "{a} minus {b} sama dengan berapa"],
        "kali": ["berapa {a} dikali {b}", "berapa {a} x {b}",
                 "hasil {a} kali {b} berapa", "{a} kali {b} sama dengan berapa"],
        "bagi": ["berapa {a} dibagi {b}", "berapa {a} : {b}",
                 "hasil {a} bagi {b} berapa", "{a} dibagi {b} sama dengan berapa"],
    }
    target = {"tambah": 16, "kurang": 16, "kali": 16, "bagi": 16}  # contoh per pola secukupnya (diganti pengetahuan sungguhan 24 Des 2026)
    for op, jumlah in target.items():
        dibuat, i = 0, 0
        while dibuat < jumlah:
            i += 1
            if op == "tambah":
                a, b = rng.randint(2, 99999), rng.randint(2, 99999); hasil = a + b
            elif op == "kurang":
                a, b = rng.randint(50, 99999), rng.randint(2, 9999)
                if b >= a: continue
                hasil = a - b
            elif op == "kali":
                a, b = rng.randint(2, 9999), rng.randint(2, 999); hasil = a * b
            else:
                b, hasil = rng.randint(2, 999), rng.randint(2, 9999); a = b * hasil
            tanya = pola[op][i % len(pola[op])].format(a=a, b=b)
            if tambah(f"hitung {op}", tanya, f"= {format_id(hasil)}."):
                dibuat += 1

    # --- persen, kuadrat, akar
    dibuat = 0
    while dibuat < 16:
        p = rng.choice([5, 10, 15, 20, 25, 30, 40, 50, 60, 75, 80, 90, 12, 35, 45])
        dasar = rng.randint(2, 2000) * 10
        hasil = p * dasar / 100
        if tambah("persen", f"berapa {p} persen dari {dasar}", f"= {format_id(hasil)}."):
            dibuat += 1
    for n in rng.sample(range(11, 2000), 16):
        tambah("kuadrat", f"berapa {n} kuadrat", f"= {format_id(n * n)}.")
    for n in rng.sample(range(11, 2000), 16):
        tambah("akar kuadrat", f"berapa akar kuadrat dari {n * n}", f"= {format_id(n)}.")

    # --- konversi satuan
    dibuat = 0
    nama_satuan = list(SATUAN)
    while dibuat < 16:
        dari, ke = rng.sample(nama_satuan, 2)
        if SATUAN[dari][0] != SATUAN[ke][0]:
            continue
        nilai = rng.choice(list(range(1, 101)) + [120, 125, 150, 180, 200, 240, 250, 300, 360, 400, 500, 600, 750, 800, 900, 1000, 1500, 2000, 5000, 10000])
        hasil = nilai * SATUAN[dari][1] / SATUAN[ke][1]
        if hasil < 0.001 or hasil > 10_000_000:
            continue
        if tambah("konversi satuan", f"{nilai} {dari} berapa {ke}",
                  f"= {format_id(hasil)} {ke}."):
            dibuat += 1

    # --- angka ke kata
    for n in rng.sample(range(0, 1_000_000), 16):
        tambah("angka ke kata", f"tulis angka {n} dengan huruf", angka_ke_kata(n))

    # --- kalender
    for i, bulan in enumerate(BULAN):
        tambah("kalender", f"bulan ke {i + 1} namanya apa", bulan)
        tambah("kalender", f"bulan {bulan.lower()} bulan ke berapa", f"ke-{i + 1}")
        tambah("kalender", f"berapa hari dalam bulan {bulan.lower()}",
               f"{HARI_BULAN[i]} hari")
        tambah("kalender", f"setelah bulan {bulan.lower()} bulan apa",
               BULAN[(i + 1) % 12])
        tambah("kalender", f"sebelum bulan {bulan.lower()} bulan apa",
               BULAN[(i - 1) % 12])
    for i, hari in enumerate(HARI):
        tambah("kalender", f"hari ke {i + 1} dalam seminggu apa", hari)
        tambah("kalender", f"setelah hari {hari.lower()} hari apa", HARI[(i + 1) % 7])
        tambah("kalender", f"sebelum hari {hari.lower()} hari apa", HARI[(i - 1) % 7])
        tambah("kalender", f"dua hari setelah hari {hari.lower()} hari apa", HARI[(i + 2) % 7])
        tambah("kalender", f"tiga hari sebelum hari {hari.lower()} hari apa", HARI[(i - 3) % 7])

    # --- geografi
    for provinsi, ibukota in PROVINSI.items():
        tambah("ibukota provinsi", f"apa ibukota provinsi {provinsi.lower()}", ibukota)
    for negara, ibukota in NEGARA.items():
        tambah("ibukota negara", f"apa ibukota negara {negara.lower()}", ibukota)

    # --- fakta, sinonim, antonim
    for tanya, jawab, kunci in FAKTA:
        tambah("pengetahuan umum", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN:
        tambah("percakapan sehari-hari", tanya, kunci)
    for kata, sama in SINONIM.items():
        tambah("sinonim", f"apa sinonim kata {kata}", sama)
    for kata, lawan in ANTONIM.items():
        tambah("antonim", f"apa antonim kata {kata}", lawan)

    # --- kelompok pecahan-dan-desimal (16 Desember 2026)
    def sederhanakan(pembilang, penyebut):
        bagi = math.gcd(pembilang, penyebut)
        p, q = pembilang // bagi, penyebut // bagi
        return str(p) if q == 1 else f"{p}/{q}"

    dibuat = 0
    while dibuat < 40:
        a, b, c, d = (rng.randint(1, 20), rng.randint(2, 20),
                      rng.randint(1, 20), rng.randint(2, 20))
        hasil = sederhanakan(a * d + c * b, b * d)
        if tambah("tambah pecahan", f"berapa {a}/{b} ditambah {c}/{d}", f"= {hasil}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        a, b, c, d = (rng.randint(1, 30), rng.randint(2, 20),
                      rng.randint(1, 20), rng.randint(2, 20))
        if a * d <= c * b:
            continue
        hasil = sederhanakan(a * d - c * b, b * d)
        if tambah("kurang pecahan", f"berapa {a}/{b} dikurang {c}/{d}", f"= {hasil}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        b = rng.choice([2, 4, 5, 8, 10, 20, 25, 40, 50, 100, 125, 200, 250, 500, 1000])
        a = rng.randint(1, 999)
        if tambah("pecahan ke desimal", f"pecahan {a}/{b} dalam desimal berapa",
                  f"= {format_id(a / b)}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        permil = rng.randint(1, 9999)
        desimal = format_id(permil / 1000)
        if tambah("desimal ke persen", f"{desimal} berapa persen",
                  f"= {format_id(permil / 10)} persen."):
            dibuat += 1

    # --- kelompok geometri (16 Desember 2026)
    for n in rng.sample(range(2, 2000), 40):
        tambah("luas persegi", f"berapa luas persegi dengan sisi {n} cm",
               f"= {format_id(n * n)} cm persegi.")
    for n in rng.sample(range(2, 5000), 40):
        tambah("keliling persegi", f"berapa keliling persegi dengan sisi {n} cm",
               f"= {format_id(4 * n)} cm.")
    dibuat = 0
    while dibuat < 40:
        p, l = rng.randint(2, 500), rng.randint(2, 500)
        if tambah("luas persegi panjang",
                  f"berapa luas persegi panjang panjang {p} cm lebar {l} cm",
                  f"= {format_id(p * l)} cm persegi."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        p, l = rng.randint(2, 900), rng.randint(2, 900)
        if tambah("keliling persegi panjang",
                  f"berapa keliling persegi panjang panjang {p} cm lebar {l} cm",
                  f"= {format_id(2 * (p + l))} cm."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        alas, tinggi = rng.randint(2, 500), rng.randint(2, 500)
        if tambah("luas segitiga",
                  f"berapa luas segitiga alas {alas} cm tinggi {tinggi} cm",
                  f"= {format_id(alas * tinggi / 2)} cm persegi."):
            dibuat += 1

    # --- kelompok bilangan-romawi (16 Desember 2026)
    def ke_romawi(n):
        tabel = [(1000, "M"), (900, "CM"), (500, "D"), (400, "CD"),
                 (100, "C"), (90, "XC"), (50, "L"), (40, "XL"),
                 (10, "X"), (9, "IX"), (5, "V"), (4, "IV"), (1, "I")]
        hasil = ""
        for nilai, huruf in tabel:
            while n >= nilai:
                hasil += huruf
                n -= nilai
        return hasil

    for n in rng.sample(range(1, 4000), 40):
        tambah("angka ke romawi", f"angka {n} dalam bilangan romawi apa",
               f"adalah {ke_romawi(n)}.")
    for n in rng.sample(range(1, 4000), 40):
        tambah("romawi ke angka",
               f"bilangan romawi {ke_romawi(n).lower()} berapa angkanya",
               f"= {format_id(n)}.")

    # --- kelompok suhu (16 Desember 2026)
    pola_celsius = ["{c} derajat celsius berapa fahrenheit",
                    "berapa {c} derajat celsius dalam fahrenheit",
                    "suhu {c} derajat celsius berapa fahrenheit",
                    "ubah {c} derajat celsius ke fahrenheit berapa"]
    dibuat = 0
    while dibuat < 40:
        c = rng.randint(-100, 500)
        tanya = pola_celsius[dibuat % len(pola_celsius)].format(c=c)
        if tambah("celsius ke fahrenheit", tanya,
                  f"= {format_id(c * 9 / 5 + 32)} derajat Fahrenheit."):
            dibuat += 1
    pola_fahrenheit = ["{f} derajat fahrenheit berapa celsius",
                       "berapa {f} derajat fahrenheit dalam celsius",
                       "suhu {f} derajat fahrenheit berapa celsius",
                       "ubah {f} derajat fahrenheit ke celsius berapa",
                       "{f} derajat fahrenheit sama dengan berapa celsius",
                       "kalau {f} derajat fahrenheit berapa celsius"]
    dibuat = 0
    while dibuat < 40:
        k = rng.randint(-30, 150)
        f = 32 + 9 * k
        tanya = pola_fahrenheit[dibuat % len(pola_fahrenheit)].format(f=f)
        if tambah("fahrenheit ke celsius", tanya,
                  f"= {format_id(k * 5)} derajat Celsius."):
            dibuat += 1

    # --- kelompok bilangan-istimewa (16 Desember 2026)
    for n in rng.sample(range(2, 200000), 40):
        jenis = "genap" if n % 2 == 0 else "ganjil"
        tambah("genap ganjil", f"apakah {n} bilangan genap atau ganjil",
               f"adalah bilangan {jenis}.")
    def prima(n):
        if n < 2:
            return False
        for pembagi in range(2, int(n ** 0.5) + 1):
            if n % pembagi == 0:
                return False
        return True

    for n in rng.sample(range(2, 20000), 40):
        harap = "adalah bilangan prima." if prima(n) else "bukan bilangan prima."
        tambah("bilangan prima", f"apakah {n} bilangan prima", harap)
    for n in rng.sample(range(2, 20000), 40):
        banyak = sum(1 for pembagi in range(1, n + 1) if n % pembagi == 0)
        tambah("banyak faktor", f"berapa banyak faktor dari {n}",
               f"mempunyai {banyak} faktor.")

    # --- kelompok waktu-dan-tanggal-hitungan (17 Desember 2026, pengumpulan)
    for n in rng.sample(range(2, 3000), 40):
        tambah("menit dalam jam", f"berapa menit dalam {n} jam",
               f"= {format_id(n * 60)} menit.")
    for n in rng.sample(range(2, 4000), 40):
        tambah("detik dalam menit", f"berapa detik dalam {n} menit",
               f"= {format_id(n * 60)} detik.")
    for n in rng.sample(range(2, 2000), 40):
        tambah("jam dalam hari", f"berapa jam dalam {n} hari",
               f"= {format_id(n * 24)} jam.")
    for n in rng.sample(range(2, 2000), 40):
        tambah("hari dalam minggu", f"berapa hari dalam {n} minggu",
               f"= {format_id(n * 7)} hari.")
    for n in rng.sample(range(2, 1000), 40):
        tambah("bulan dalam tahun", f"berapa bulan dalam {n} tahun",
               f"= {format_id(n * 12)} bulan.")
    for i, hari in enumerate(HARI):
        for n in rng.sample(range(1, 366), 10):
            tambah("hari ditambah",
                   f"hari {hari.lower()} ditambah {n} hari jadi hari apa",
                   f"adalah hari {HARI[(i + n) % 7]}.")

    # --- kelompok belanja-dan-uang (17 Desember 2026, pengumpulan)
    barang = ["buku tulis", "pensil", "pulpen", "penghapus", "penggaris",
              "roti", "susu kotak", "telur", "mie instan", "sabun mandi",
              "sampo", "pasta gigi", "beras sekilo", "gula sekilo",
              "minyak goreng", "kopi sachet", "teh celup", "biskuit",
              "kerupuk", "tempe"]
    dibuat = 0
    while dibuat < 40:
        nama = rng.choice(barang)
        harga = rng.randint(2, 200) * 500
        banyak = rng.randint(2, 50)
        if tambah("total belanja",
                  f"harga satu {nama} rp{harga} beli {banyak} berapa totalnya",
                  f"= Rp{format_id(harga * banyak)}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        uang = rng.choice([10000, 20000, 50000, 100000, 150000, 200000])
        harga = rng.randint(2, uang // 500 - 1) * 500
        if tambah("uang kembalian",
                  f"uang rp{uang} harga barang rp{harga} kembali berapa",
                  f"= Rp{format_id(uang - harga)}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        harga = rng.randint(10, 2000) * 1000
        diskon = rng.choice([5, 10, 15, 20, 25, 30, 40, 50, 60, 70, 75, 80, 90])
        bayar = harga * (100 - diskon) // 100
        if tambah("harga setelah diskon",
                  f"harga rp{harga} diskon {diskon} persen jadi berapa",
                  f"= Rp{format_id(bayar)}."):
            dibuat += 1

    # --- kelompok perbandingan-dan-skala (17 Desember 2026, pengumpulan)
    dibuat = 0
    while dibuat < 40:
        a, b = rng.randint(2, 900), rng.randint(2, 900)
        bagi = math.gcd(a, b)
        if tambah("sederhanakan perbandingan",
                  f"sederhanakan perbandingan {a} : {b}",
                  f"= {a // bagi}:{b // bagi}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        skala = rng.choice([1000, 2000, 5000, 10000, 20000, 25000, 50000,
                            100000, 200000, 250000, 500000, 1000000])
        jarak_peta = rng.randint(1, 60)
        km = jarak_peta * skala / 100000
        if tambah("jarak sebenarnya skala",
                  f"skala peta 1:{skala} jarak di peta {jarak_peta} cm "
                  f"jarak sebenarnya berapa km",
                  f"= {format_id(km)} km."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        kecepatan = rng.randint(5, 150)
        waktu = rng.randint(1, 15)
        jarak = kecepatan * waktu
        if tambah("kecepatan rata rata",
                  f"jarak {jarak} km ditempuh {waktu} jam "
                  f"kecepatan rata rata berapa km per jam",
                  f"= {format_id(kecepatan)} km per jam."):
            dibuat += 1

    # --- kelompok pola-bilangan (17 Desember 2026, pengumpulan)
    dibuat = 0
    while dibuat < 40:
        awal, beda = rng.randint(1, 900), rng.randint(2, 90)
        suku = [awal + beda * i for i in range(4)]
        tanya = ("pola bilangan " + " ".join(str(s) for s in suku) +
                 " suku berikutnya apa")
        if tambah("suku berikutnya pola", tanya,
                  f"= {format_id(awal + beda * 4)}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        awal, beda = rng.randint(1, 500), rng.randint(2, 60)
        ke = rng.randint(5, 120)
        suku = [awal + beda * i for i in range(3)]
        tanya = ("pola bilangan " + " ".join(str(s) for s in suku) +
                 f" suku ke {ke} berapa")
        if tambah("suku ke n pola", tanya,
                  f"= {format_id(awal + beda * (ke - 1))}."):
            dibuat += 1

    # --- kelompok konversi-luas-volume-data (17 Desember 2026, pengumpulan)
    luas = [("meter persegi", "sentimeter persegi", 10000.0),
            ("kilometer persegi", "hektare", 100.0),
            ("hektare", "meter persegi", 10000.0),
            ("meter persegi", "hektare", 0.0001),
            ("sentimeter persegi", "meter persegi", 0.0001),
            ("kilometer persegi", "meter persegi", 1000000.0)]
    dibuat = 0
    while dibuat < 40:
        dari, ke, faktor = rng.choice(luas)
        nilai = rng.randint(1, 900)
        if tambah("konversi luas", f"{nilai} {dari} berapa {ke}",
                  f"= {format_id(nilai * faktor)} {ke}."):
            dibuat += 1
    volume = [("meter kubik", "liter", 1000.0),
              ("sentimeter kubik", "mililiter", 1.0),
              ("liter", "sentimeter kubik", 1000.0),
              ("meter kubik", "sentimeter kubik", 1000000.0),
              ("liter", "meter kubik", 0.001)]
    dibuat = 0
    while dibuat < 40:
        dari, ke, faktor = rng.choice(volume)
        nilai = rng.randint(1, 900)
        if tambah("konversi volume kubik", f"{nilai} {dari} berapa {ke}",
                  f"= {format_id(nilai * faktor)} {ke}."):
            dibuat += 1
    # Data digital memakai hitungan biner yang lazim di buku pelajaran:
    # 1 kilobyte = 1024 byte, dan seterusnya.
    data = [("kilobyte", "byte", 1024), ("megabyte", "kilobyte", 1024),
            ("gigabyte", "megabyte", 1024), ("terabyte", "gigabyte", 1024),
            ("megabyte", "byte", 1024 * 1024)]
    dibuat = 0
    while dibuat < 40:
        dari, ke, faktor = rng.choice(data)
        nilai = rng.randint(1, 900)
        if tambah("konversi data digital", f"{nilai} {dari} berapa {ke}",
                  f"= {format_id(nilai * faktor)} {ke}."):
            dibuat += 1

    # --- kelompok geometri-lanjutan-dan-bangun-ruang (18 Desember 2026, pengumpulan)
    dibuat = 0
    while dibuat < 40:
        alas, tinggi = rng.randint(2, 600), rng.randint(2, 600)
        if tambah("luas jajar genjang",
                  f"berapa luas jajar genjang alas {alas} cm tinggi {tinggi} cm",
                  f"= {format_id(alas * tinggi)} cm persegi."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        a, b, tinggi = rng.randint(2, 500), rng.randint(2, 500), rng.randint(2, 500)
        if tambah("luas trapesium",
                  f"berapa luas trapesium sisi sejajar {a} cm dan {b} cm tinggi {tinggi} cm",
                  f"= {format_id((a + b) * tinggi / 2)} cm persegi."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        a, b = rng.randint(3, 500), rng.randint(3, 500)
        c = rng.randint(abs(a - b) + 1, a + b - 1)
        if tambah("keliling segitiga",
                  f"berapa keliling segitiga sisi {a} cm {b} cm dan {c} cm",
                  f"= {format_id(a + b + c)} cm."):
            dibuat += 1
    for n in rng.sample(range(2, 2000), 40):
        tambah("volume kubus", f"berapa volume kubus rusuk {n} cm",
               f"= {format_id(n ** 3)} cm kubik.")
    dibuat = 0
    while dibuat < 40:
        p, l, t = rng.randint(2, 300), rng.randint(2, 300), rng.randint(2, 300)
        if tambah("volume balok",
                  f"berapa volume balok panjang {p} cm lebar {l} cm tinggi {t} cm",
                  f"= {format_id(p * l * t)} cm kubik."):
            dibuat += 1

    # --- kelompok pecahan-lanjutan (18 Desember 2026, pengumpulan)
    dibuat = 0
    while dibuat < 40:
        a, b, c, d = (rng.randint(1, 30), rng.randint(2, 30),
                      rng.randint(1, 30), rng.randint(2, 30))
        hasil = sederhanakan(a * c, b * d)
        if tambah("kali pecahan", f"berapa {a}/{b} dikali {c}/{d}", f"= {hasil}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        a, b, c, d = (rng.randint(1, 30), rng.randint(2, 30),
                      rng.randint(1, 30), rng.randint(2, 30))
        hasil = sederhanakan(a * d, b * c)
        if tambah("bagi pecahan", f"berapa {a}/{b} dibagi {c}/{d}", f"= {hasil}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        b = rng.choice([2, 4, 5, 10, 20, 25, 50, 100])
        a = rng.randint(1, 300)
        if tambah("pecahan ke persen", f"pecahan {a}/{b} dalam persen berapa",
                  f"= {format_id(a * 100 / b)} persen."):
            dibuat += 1

    # --- kelompok bilangan-berpangkat-dan-kelipatan (18 Desember 2026)
    for n in rng.sample(range(2, 3000), 40):
        tambah("pangkat tiga", f"berapa {n} pangkat tiga",
               f"= {format_id(n ** 3)}.")
    dibuat = 0
    while dibuat < 40:
        a, b = rng.randint(2, 2000), rng.randint(2, 2000)
        if tambah("fpb", f"berapa fpb dari {a} dan {b}",
                   f"= {format_id(math.gcd(a, b))}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        a, b = rng.randint(2, 300), rng.randint(2, 300)
        if tambah("kpk", f"berapa kpk dari {a} dan {b}",
                   f"= {format_id(a * b // math.gcd(a, b))}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        n, ke = rng.randint(2, 900), rng.randint(2, 200)
        if tambah("kelipatan ke n", f"kelipatan ke {ke} dari {n} berapa",
                  f"= {format_id(n * ke)}."):
            dibuat += 1

    # --- kelompok statistika-dasar (18 Desember 2026, pengumpulan)
    dibuat = 0
    while dibuat < 40:
        rata = rng.randint(10, 500)
        empat = [rng.randint(1, 900) for _ in range(4)]
        kelima = 5 * rata - sum(empat)
        if kelima < 1 or kelima > 2000:
            continue
        data = empat + [kelima]
        rng.shuffle(data)
        tanya = "rata rata bilangan " + " ".join(str(x) for x in data) + " berapa"
        if tambah("rata rata bilangan", tanya, f"= {format_id(rata)}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        data = rng.sample(range(1, 1000), 5)
        tanya = "median bilangan " + " ".join(str(x) for x in data) + " berapa"
        if tambah("median bilangan", tanya, f"= {format_id(sorted(data)[2])}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 40:
        data = rng.sample(range(1, 2000), 5)
        tanya = "jangkauan bilangan " + " ".join(str(x) for x in data) + " berapa"
        if tambah("jangkauan bilangan", tanya,
                  f"= {format_id(max(data) - min(data))}."):
            dibuat += 1

    # --- kelompok satuan-jumlah (18 Desember 2026, pengumpulan)
    # 1 lusin = 12 buah, 1 kodi = 20 buah, 1 gros = 144 buah,
    # 1 rim = 500 lembar.
    for kategori, satuan, tujuan, faktor, jumlah in [
            ("lusin ke buah", "lusin", "buah", 12, 30),
            ("kodi ke buah", "kodi", "buah", 20, 30),
            ("gros ke buah", "gros", "buah", 144, 30),
            ("rim ke lembar", "rim", "lembar", 500, 30)]:
        for n in rng.sample(range(2, 5000), jumlah):
            tambah(kategori, f"{n} {satuan} berapa {tujuan}",
                   f"= {format_id(n * faktor)} {tujuan}.")


    # --- kelompok kalender-nusantara (19 Desember 2026)
    # Pengetahuan urutan kalender Hijriah, Jawa, pasaran/weton/neptu, dan
    # windu. Tanggal hari ini tetap dihitung alat KalenderNusantara.
    bulan_hijriah = ["Muharam", "Safar", "Rabiulawal", "Rabiulakhir",
                     "Jumadilawal", "Jumadilakhir", "Rajab", "Syaban",
                     "Ramadan", "Syawal", "Zulkaidah", "Zulhijah"]
    for i, nama in enumerate(bulan_hijriah):
        tambah("bulan hijriah", f"bulan hijriah ke {i + 1} namanya apa", nama)
        tambah("bulan hijriah", f"bulan hijriah {nama.lower()} bulan ke berapa",
               f"ke-{i + 1}")
        tambah("bulan hijriah", f"setelah bulan hijriah {nama.lower()} bulan apa",
               bulan_hijriah[(i + 1) % 12])
        tambah("bulan hijriah", f"sebelum bulan hijriah {nama.lower()} bulan apa",
               bulan_hijriah[(i - 1) % 12])
    bulan_jawa = ["Suro", "Sapar", "Mulud", "Bakda Mulud", "Jumadilawal",
                  "Jumadilakir", "Rejeb", "Ruwah", "Poso", "Sawal", "Sela",
                  "Besar"]
    for i, nama in enumerate(bulan_jawa):
        tambah("bulan jawa", f"bulan jawa ke {i + 1} namanya apa", nama)
        tambah("bulan jawa", f"bulan jawa {nama.lower()} bulan ke berapa",
               f"ke-{i + 1}")
        tambah("bulan jawa", f"setelah bulan jawa {nama.lower()} bulan apa",
               bulan_jawa[(i + 1) % 12])
        tambah("bulan jawa", f"sebelum bulan jawa {nama.lower()} bulan apa",
               bulan_jawa[(i - 1) % 12])
    pasaran = ["Legi", "Pahing", "Pon", "Wage", "Kliwon"]
    neptu_pasaran = {"Legi": 5, "Pahing": 9, "Pon": 7, "Wage": 4, "Kliwon": 8}
    neptu_hari = {"Senin": 4, "Selasa": 3, "Rabu": 7, "Kamis": 8,
                  "Jumat": 6, "Sabtu": 9, "Minggu": 5}
    for i, nama in enumerate(pasaran):
        tambah("pasaran dan weton", f"pasaran setelah {nama.lower()} apa",
               pasaran[(i + 1) % 5])
        tambah("pasaran dan weton", f"pasaran sebelum {nama.lower()} apa",
               pasaran[(i - 1) % 5])
        tambah("pasaran dan weton", f"neptu pasaran {nama.lower()} berapa",
               f"= {neptu_pasaran[nama]}.")
    for nama, nilai in neptu_hari.items():
        tambah("pasaran dan weton", f"neptu hari {nama.lower()} berapa",
               f"= {nilai}.")
    for hari_nama, nilai_hari in neptu_hari.items():
        for nama in pasaran:
            tambah("pasaran dan weton",
                   f"neptu weton {hari_nama.lower()} {nama.lower()} berapa",
                   f"= {nilai_hari + neptu_pasaran[nama]}.")
    windu = ["Alip", "Ehe", "Jimawal", "Je", "Dal", "Be", "Wawu", "Jimakir"]
    for i, nama in enumerate(windu):
        tambah("tahun windu", f"tahun windu ke {i + 1} namanya apa", nama)
        tambah("tahun windu", f"tahun windu setelah {nama.lower()} apa",
               windu[(i + 1) % 8])
        tambah("tahun windu", f"tahun windu sebelum {nama.lower()} apa",
               windu[(i - 1) % 8])

    # --- kelompok lingkaran-dan-sudut (19 Desember 2026, menengah)
    # Pi memakai 3,14 seperti pelajaran sekolah; contoh secukupnya saja,
    # polanya di alat hitung MesinJawab berlaku untuk jari-jari berapa pun.
    for r in rng.sample(range(2, 300), 30):
        tambah("luas lingkaran",
               f"berapa luas lingkaran jari jari {r} cm",
               f"= {format_id(3.14 * r * r)} cm persegi.")
    for r in rng.sample(range(2, 300), 30):
        tambah("keliling lingkaran",
               f"berapa keliling lingkaran jari jari {r} cm",
               f"= {format_id(2 * 3.14 * r)} cm.")
    dibuat = 0
    while dibuat < 40:
        a, b = rng.randint(10, 150), rng.randint(10, 150)
        if a + b >= 175:
            continue
        if tambah("sudut ketiga segitiga",
                  f"segitiga sudutnya {a} derajat dan {b} derajat "
                  f"sudut ketiga berapa derajat",
                  f"= {180 - a - b} derajat."):
            dibuat += 1

    # --- kelompok persamaan-dan-jarak (19 Desember 2026, menengah-rumit)
    dibuat = 0
    while dibuat < 40:
        x, a = rng.randint(2, 500), rng.randint(2, 500)
        bentuk = dibuat % 3
        if bentuk == 0:
            tanya = f"x ditambah {a} sama dengan {x + a} x berapa"
        elif bentuk == 1:
            tanya = f"x dikurang {a} sama dengan {x} x berapa"
            x = x + a
        else:
            a = rng.randint(2, 60)
            tanya = f"{a} dikali x sama dengan {a * x} x berapa"
        if tambah("persamaan sederhana", tanya, f"x = {format_id(x)}."):
            dibuat += 1
    dibuat = 0
    while dibuat < 30:
        v, t = rng.randint(5, 120), rng.randint(2, 15)
        if tambah("jarak tempuh",
                  f"kecepatan {v} km per jam selama {t} jam "
                  f"jaraknya berapa km",
                  f"= {format_id(v * t)} km."):
            dibuat += 1
    dibuat = 0
    while dibuat < 30:
        v, t = rng.randint(5, 120), rng.randint(2, 15)
        if tambah("waktu tempuh",
                  f"jarak {v * t} km kecepatan {v} km per jam berapa jam",
                  f"= {format_id(t)} jam."):
            dibuat += 1
    for tahun in rng.sample(range(1600, 2601), 40):
        kabisat = tahun % 4 == 0 and (tahun % 100 != 0 or tahun % 400 == 0)
        tambah("tahun kabisat", f"apakah tahun {tahun} tahun kabisat",
               "adalah tahun kabisat." if kabisat else "bukan tahun kabisat.")

    # --- kelompok perintah-aplikasi-pla (19 Desember 2026)
    for tanya, jawab, kunci in PERINTAH_PLA:
        tambah("perintah aplikasi pla", tanya, kunci)


    # --- kelompok baru 23 Desember 2026: pengetahuan sungguhan menggantikan
    # soal variasi berulang lama. Setiap entri adalah pengetahuan berbeda,
    # bukan variasi angka/rumusan dari pola yang sama.
    for kata, inggris in sorted(BAHASA_INGGRIS.items()):
        tambah("bahasa inggris", f"bahasa inggrisnya {kata} apa", inggris)
        tambah("arti kata inggris", f"arti kata inggris {inggris.lower()} apa", kata)
    for kata, krama in sorted(BAHASA_JAWA.items()):
        tambah("bahasa jawa krama", f"bahasa kramanya {kata} apa", krama)
    for peribahasa, arti in PERIBAHASA:
        tambah("peribahasa", f"arti peribahasa {peribahasa.lower()} apa", arti)
    for tidak_baku, baku in sorted(KATA_BAKU.items()):
        tambah("kata baku", f"kata baku dari {tidak_baku} apa", baku)
    for nomor, lambang, nama in UNSUR_KIMIA:
        tambah("unsur kimia", f"lambang unsur {nama.lower()} apa", lambang)
        tambah("unsur kimia", f"unsur berlambang {lambang.lower()} apa", nama)
    for i, nama in enumerate(SURAT_QURAN, start=1):
        tambah("surat al quran", f"surat ke {i} dalam al quran apa", nama)
        tambah("surat al quran", f"surat {nama.lower().replace('-', ' ')} surat ke berapa",
               f"ke-{i}")
    for nama, asal in PAHLAWAN:
        tambah("pahlawan indonesia", f"pahlawan {nama.lower()} berasal dari mana", asal)
    jenis_budaya = [("lagu_daerah", "lagu daerah"), ("rumah_adat", "rumah adat"),
                    ("tarian", "tarian daerah"), ("makanan_khas", "makanan khas")]
    for provinsi, isi in BUDAYA_PROVINSI.items():
        for kunci, label in jenis_budaya:
            nilai = isi.get(kunci)
            if nilai:
                tambah("budaya provinsi",
                       f"{label} {provinsi.lower()} apa", nilai)
    for singkatan, kepanjangan in sorted(SINGKATAN.items()):
        tambah("singkatan", f"kepanjangan {singkatan.lower()} apa", kepanjangan)
    for nama, arti in ASMAUL_HUSNA:
        tambah("asmaul husna", f"arti asmaul husna {nama.lower()} apa", arti)
    for nama, tugas in MALAIKAT:
        tambah("malaikat", f"tugas malaikat {nama.lower()} apa", tugas)
    for i, nama in enumerate(NABI, start=1):
        tambah("nabi", f"nabi ke {i} siapa", nama)
    for nama, tanggal in HARI_BESAR:
        tambah("hari besar", f"kapan {nama.lower()}", tanggal)
    for jenis, peta in GEOGRAFI_INDONESIA.items():
        for nama, letak in peta.items():
            label = nama if nama.lower().startswith(jenis) else f"{jenis} {nama}"
            tambah("geografi indonesia", f"di mana {label.lower()}", letak)
    for daerah, ibukota in sorted({**KABUPATEN_JAWA,
                                   **KABUPATEN_LUAR_JAWA}.items()):
        tambah("ibukota kabupaten jawa",
               f"ibukota {daerah.lower()} apa", ibukota)
    tambah("kecamatan lamongan", "sebutkan kecamatan di lamongan",
           KECAMATAN_LAMONGAN[0])
    for kecamatan in KECAMATAN_LAMONGAN:
        tambah("kecamatan lamongan",
               f"apakah {kecamatan.lower()} kecamatan di lamongan", "Ya,")
    for tanya, jawab, kunci in FAKTA_PELAJARAN:
        tambah("pengetahuan umum", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_BARU:
        tambah("percakapan sehari-hari", tanya, kunci)
    for tanya, jawab, kunci in PERINTAH_PLA_BARU:
        tambah("perintah aplikasi pla", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_PELAJARAN2:
        tambah("pengetahuan umum", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_BARU2:
        tambah("percakapan sehari-hari", tanya, kunci)

    # --- pengumpulan 24 Desember 2026 (hari biasa, cabang mingguan):
    # 1.400 pengetahuan/percakapan/perintah sungguhan baru menggantikan
    # 296 soal variasi angka berulang lama (hitungan dasar, persen,
    # kuadrat, akar, konversi satuan, angka ke kata: contoh per pola
    # dipangkas ke 16, polanya tetap berlaku untuk angka berapa pun).
    for tanya, jawab, kunci in FAKTA_NUSANTARA_24:
        tambah("pengetahuan umum", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_PELAJARAN_24:
        tambah("pengetahuan umum", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_24:
        tambah("percakapan sehari-hari", tanya, kunci)
    for tanya, jawab, kunci in PERINTAH_PLA_24:
        tambah("perintah aplikasi pla", tanya, kunci)

    # --- pengumpulan 25 Desember 2026 (sasaran 10.000 kemampuan
    # sungguhan per putaran, Bos 24 Desember 2026 09.11 WIB):
    # pelajaran sekolah porsi terbesar per jenjang/mata pelajaran/bab,
    # bukan variasi berulang. Hari biasa: cabang pengumpulan-mingguan
    # saja, paket mingguan berikutnya 30 Desember 2026.
    for tanya, jawab, kunci in FAKTA_SD_25:
        tambah("pelajaran sd", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMP_25:
        tambah("pelajaran smp", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPA_25:
        tambah("pelajaran sma ipa", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPS_25:
        tambah("pelajaran sma ips", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_25:
        tambah("bahasa indonesia lanjutan", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_LAIN_25:
        tambah("bahasa inggris jawa daerah", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_NUSANTARA_25:
        tambah("nusantara lanjutan", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_25:
        tambah("percakapan sehari-hari", tanya, kunci)
    for tanya, jawab, kunci in PERINTAH_PLA_25:
        tambah("perintah aplikasi pla", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_AGAMA_SEHAT_TEKNO_25:
        tambah("agama sehat tekno", tanya, kunci)

    # --- pengumpulan 26 Desember 2026 (sasaran 10.000 kemampuan
    # sungguhan per putaran): bab lanjutan per jenjang/mata
    # pelajaran, bukan variasi berulang. Hari biasa: cabang
    # pengumpulan-mingguan saja, paket mingguan 30 Desember 2026.
    for tanya, jawab, kunci in FAKTA_SD_26:
        tambah("pelajaran sd", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMP_26:
        tambah("pelajaran smp", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPA_26:
        tambah("pelajaran sma ipa", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPS_26:
        tambah("pelajaran sma ips", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_26:
        tambah("bahasa indonesia lanjutan", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_LAIN_26:
        tambah("bahasa inggris jawa daerah", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_NUSANTARA_26:
        tambah("nusantara lanjutan", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_26:
        tambah("percakapan sehari-hari", tanya, kunci)
    for tanya, jawab, kunci in PERINTAH_PLA_26:
        tambah("perintah aplikasi pla", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_AGAMA_SEHAT_TEKNO_26:
        tambah("agama sehat tekno", tanya, kunci)

    # --- pengumpulan 27 Desember 2026 (sasaran 10.000 kemampuan
    # sungguhan per putaran): bab lanjutan per jenjang/mata
    # pelajaran, bukan variasi berulang. Hari biasa: cabang
    # pengumpulan-mingguan saja, paket mingguan 30 Desember 2026.
    for tanya, jawab, kunci in FAKTA_SD_27:
        tambah("pelajaran sd", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMP_27:
        tambah("pelajaran smp", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPA_27:
        tambah("pelajaran sma ipa", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPS_27:
        tambah("pelajaran sma ips", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_27:
        tambah("bahasa indonesia lanjutan", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_LAIN_27:
        tambah("bahasa inggris jawa daerah", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_NUSANTARA_27:
        tambah("nusantara lanjutan", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_27:
        tambah("percakapan sehari-hari", tanya, kunci)
    for tanya, jawab, kunci in PERINTAH_PLA_27:
        tambah("perintah aplikasi pla", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_AGAMA_SEHAT_TEKNO_27:
        tambah("agama sehat tekno", tanya, kunci)

    # --- pengumpulan 28 Desember 2026 (sasaran 10.000 kemampuan
    # sungguhan per putaran): bab lanjutan per jenjang/mata
    # pelajaran, bukan variasi berulang. Hari biasa: cabang
    # pengumpulan-mingguan saja, paket mingguan 30 Desember 2026.
    for tanya, jawab, kunci in FAKTA_SD_28:
        tambah("pelajaran sd", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMP_28:
        tambah("pelajaran smp", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPA_28:
        tambah("pelajaran sma ipa", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_SMA_IPS_28:
        tambah("pelajaran sma ips", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_28:
        tambah("bahasa indonesia lanjutan", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_BAHASA_LAIN_28:
        tambah("bahasa inggris jawa daerah", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_NUSANTARA_28:
        tambah("nusantara lanjutan", tanya, kunci)
    for tanya, jawab, kunci in PERCAKAPAN_28:
        tambah("percakapan sehari-hari", tanya, kunci)
    for tanya, jawab, kunci in PERINTAH_PLA_28:
        tambah("perintah aplikasi pla", tanya, kunci)
    for tanya, jawab, kunci in FAKTA_AGAMA_SEHAT_TEKNO_28:
        tambah("agama sehat tekno", tanya, kunci)

    # --- contoh pola soal cerita berlangkah baru (28 Desember 2026):
    # bunga tunggal, luas segitiga, jarak tempuh, total upah di
    # MesinJawab.jawabSoalPelajaran; contoh secukupnya untuk
    # membuktikan polanya, bukan dihitung kemampuan berulang.
    for modal, persen, tahun in [(2000000, 5, 3), (1000000, 10, 2),
                                 (5000000, 4, 5), (4000000, 6, 2)]:
        tambah("pelajaran smp",
               f"modal {modal} bunga tunggal {persen} persen per "
               f"tahun selama {tahun} tahun berapa bunganya",
               f"Jadi bunganya {modal * persen * tahun // 100}.")
    for alas, tinggi in [(12, 8), (15, 6), (20, 9), (14, 10)]:
        tambah("pelajaran sd",
               f"luas segitiga alas {alas} cm tinggi {tinggi} cm "
               "berapa",
               f"Jadi luasnya {alas * tinggi // 2} satuan luas.")
    for kecepatan, jam in [(40, 3), (60, 2), (50, 4), (30, 5)]:
        tambah("pelajaran smp",
               f"kecepatan {kecepatan} km per jam selama {jam} jam "
               "berapa jarak tempuhnya",
               f"Jadi jarak tempuhnya {kecepatan * jam} km.")
    for upah, hari in [(100000, 6), (75000, 8), (120000, 5),
                       (90000, 10)]:
        tambah("pelajaran smp",
               f"upah per hari {upah} bekerja {hari} hari berapa "
               "total upahnya",
               f"Jadi total upahnya {upah * hari}.")

    # --- contoh pola soal cerita berlangkah baru (27 Desember 2026):
    # persen dari jumlah, skala peta, waktu tempuh, luas dan keliling
    # persegi panjang di MesinJawab.jawabSoalPelajaran; contoh
    # secukupnya untuk membuktikan polanya, bukan dihitung kemampuan
    # berulang.
    for persen, jumlah in [(25, 80), (10, 250), (50, 96), (20, 450)]:
        tambah("pelajaran smp",
               f"berapa {persen} persen dari {jumlah}",
               f"Jadi hasilnya {persen * jumlah // 100}.")
    for skala, peta in [(50000, 4), (25000, 8), (100000, 3), (20000, 5)]:
        tambah("pelajaran smp",
               f"skala peta 1 : {skala} jarak pada peta {peta} cm "
               "jarak sebenarnya berapa km",
               f"Jadi jarak sebenarnya {skala * peta // 100000} km.")
    for jarak, kecepatan in [(120, 40), (90, 30), (200, 50), (75, 25)]:
        tambah("pelajaran smp",
               f"jarak {jarak} km kecepatan {kecepatan} km per jam "
               "berapa jam waktu tempuhnya",
               f"Jadi waktu tempuhnya {jarak // kecepatan} jam.")
    for panjang, lebar in [(12, 8), (15, 6), (20, 9), (14, 7)]:
        tambah("pelajaran sd",
               f"panjang {panjang} cm lebar {lebar} cm berapa luas "
               "persegi panjang itu",
               f"Jadi luasnya {panjang * lebar} satuan luas.")
        tambah("pelajaran sd",
               f"panjang {panjang} cm lebar {lebar} cm berapa "
               "keliling persegi panjang itu",
               f"Jadi kelilingnya {2 * (panjang + lebar)} satuan panjang.")

    # --- alat hitung pola baru (23 Desember 2026): contoh 12 per pola,
    # polanya di MesinJawab berlaku untuk angka berapa pun.
    def contoh12():
        return range(12)
    for i in contoh12():
        r, t = rng.randint(2, 60), rng.randint(2, 60)
        tambah("volume tabung", f"berapa volume tabung jari jari {r} cm tinggi {t} cm",
               f"= {format_id(3.14 * r * r * t)} cm kubik.")
        r, t = rng.randint(2, 60), rng.randint(3, 60)
        tambah("volume kerucut", f"berapa volume kerucut jari jari {r} cm tinggi {t} cm",
               f"= {format_id(3.14 * r * r * t / 3)} cm kubik.")
        r = rng.randint(2, 40)
        tambah("volume bola", f"berapa volume bola jari jari {r} cm",
               f"= {format_id(4 / 3 * 3.14 * r ** 3)} cm kubik.")
        a, ts, pp = rng.randint(2, 50), rng.randint(2, 50), rng.randint(2, 50)
        tambah("volume prisma segitiga",
               f"berapa volume prisma segitiga alas segitiga {a} cm tinggi segitiga {ts} cm panjang prisma {pp} cm",
               f"= {format_id(a * ts / 2 * pp)} cm kubik.")
        s, t = rng.randint(2, 50), rng.randint(3, 50)
        tambah("volume limas segiempat",
               f"berapa volume limas segiempat sisi alas {s} cm tinggi {t} cm",
               f"= {format_id(s * s * t / 3)} cm kubik.")
        d1, d2 = rng.randint(2, 80), rng.randint(2, 80)
        tambah("luas belah ketupat",
               f"berapa luas belah ketupat diagonal {d1} cm dan {d2} cm",
               f"= {format_id(d1 * d2 / 2)} cm persegi.")
        d1, d2 = rng.randint(2, 80), rng.randint(2, 80)
        tambah("luas layang layang",
               f"berapa luas layang layang diagonal {d1} cm dan {d2} cm",
               f"= {format_id(d1 * d2 / 2)} cm persegi.")
        r = rng.randint(2, 80)
        tambah("luas permukaan kubus", f"berapa luas permukaan kubus rusuk {r} cm",
               f"= {format_id(6 * r * r)} cm persegi.")
        pp, ll, tt = rng.randint(2, 60), rng.randint(2, 60), rng.randint(2, 60)
        tambah("luas permukaan balok",
               f"berapa luas permukaan balok panjang {pp} cm lebar {ll} cm tinggi {tt} cm",
               f"= {format_id(2 * (pp * ll + pp * tt + ll * tt))} cm persegi.")
        d = rng.choice([10, 14, 20, 28, 40, 50, 60, 70, 80, 100, 140, 200])
        tambah("luas lingkaran diameter", f"berapa luas lingkaran diameter {d} cm",
               f"= {format_id(3.14 * (d / 2) ** 2)} cm persegi.")
        tambah("keliling lingkaran diameter",
               f"berapa keliling lingkaran diameter {d + 2} cm",
               f"= {format_id(3.14 * (d + 2))} cm.")
        a, b = rng.choice([(3, 4), (6, 8), (5, 12), (9, 12), (8, 15), (12, 16),
                           (7, 24), (10, 24), (20, 21), (9, 40), (12, 35), (15, 20)])
        tambah("sisi miring segitiga",
               f"berapa sisi miring segitiga siku siku sisi {a} cm dan {b} cm",
               f"= {format_id(math.hypot(a, b))} cm.")
        sudut = rng.randint(5, 85)
        tambah("sudut penyiku", f"berapa sudut penyiku dari {sudut} derajat",
               f"= {90 - sudut} derajat.")
        sudut = rng.randint(5, 175)
        tambah("sudut pelurus", f"berapa sudut pelurus dari {sudut} derajat",
               f"= {180 - sudut} derajat.")
        n = rng.randint(3, 12)
        tambah("faktorial", f"berapa faktorial {n}", f"= {format_id(math.factorial(n))}.")
        n, r = rng.randint(5, 12), rng.randint(2, 4)
        tambah("permutasi", f"permutasi {n} diambil {r} berapa",
               f"= {format_id(math.perm(n, r))}.")
        n, r = rng.randint(5, 15), rng.randint(2, 5)
        tambah("kombinasi", f"kombinasi {n} diambil {r} berapa",
               f"= {format_id(math.comb(n, r))}.")
        merah, putih = rng.randint(1, 20), rng.randint(1, 20)
        bagi = math.gcd(merah, merah + putih)
        tambah("peluang sederhana",
               f"dalam kantong ada {merah} bola merah dan {putih} bola putih "
               f"peluang mengambil bola merah berapa",
               f"= {merah // bagi}/{(merah + putih) // bagi}.")
        ke, awal, rasio = rng.randint(3, 8), rng.randint(2, 20), rng.randint(2, 5)
        tambah("deret geometri",
               f"suku ke {ke} deret geometri awal {awal} rasio {rasio} berapa",
               f"= {format_id(awal * rasio ** (ke - 1))}.")
        n = rng.randint(2, 30)
        tambah("akar pangkat tiga", f"berapa akar pangkat tiga dari {n ** 3}",
               f"= {format_id(n)}.")
        a, b, c = rng.randint(6, 120), rng.randint(6, 120), rng.randint(6, 120)
        tambah("fpb tiga bilangan", f"berapa fpb dari {a} {b} dan {c}",
               f"= {math.gcd(math.gcd(a, b), c)}.")
        a, b, c = rng.randint(2, 30), rng.randint(2, 30), rng.randint(2, 30)
        tambah("kpk tiga bilangan", f"berapa kpk dari {a} {b} dan {c}",
               f"= {format_id(math.lcm(a, b, c))}.")
        modus = rng.randint(2, 50)
        data = [modus, modus, modus, rng.randint(51, 90), rng.randint(51, 90)]
        rng.shuffle(data)
        tambah("modus bilangan",
               "modus bilangan " + " ".join(str(x) for x in data) + " berapa",
               f"= {modus}.")
        a, b, x = rng.randint(2, 20), rng.randint(1, 50), rng.randint(2, 30)
        tambah("nilai fungsi",
               f"fungsi f x sama dengan {a} dikali x ditambah {b} nilai f {x} berapa",
               f"= {format_id(a * x + b)}.")
        x1, y1 = rng.randint(0, 20), rng.randint(0, 20)
        dx = rng.choice([1, 2, 4, 5, 10])
        gradien = rng.randint(1, 9)
        tambah("gradien garis",
               f"gradien garis melalui titik {x1} {y1} dan titik {x1 + dx} {y1 + gradien * dx} berapa",
               f"= {format_id(gradien)}.")
        a, b = rng.choice([(3, 4), (6, 8), (5, 12), (8, 15), (9, 12), (7, 24),
                           (20, 21), (10, 24), (12, 16), (9, 40), (15, 20), (12, 35)])
        tambah("jarak dua titik",
               f"jarak titik 0 0 dan titik {a} {b} berapa",
               f"= {format_id(math.hypot(a, b))}.")
        n = rng.randint(3, 5000)
        tambah("desimal ke biner", f"angka desimal {n} dalam biner apa", bin(n)[2:])
        n = rng.randint(3, 5000)
        tambah("biner ke desimal", f"bilangan biner {bin(n)[2:]} berapa desimalnya",
               f"= {format_id(n)} dalam desimal.")
        n = rng.randint(16, 5000)
        tambah("desimal ke heksadesimal",
               f"angka desimal {n} dalam heksadesimal apa", format(n, "X"))
        n = rng.randint(16, 5000)
        tambah("heksadesimal ke desimal",
               f"bilangan heksadesimal {format(n, 'x')} berapa desimalnya",
               f"= {format_id(n)} dalam desimal.")
        v = rng.choice([18, 36, 54, 72, 90, 108, 126, 144, 162, 180, 216, 252])
        tambah("kecepatan meter per detik",
               f"kecepatan {v} km per jam berapa meter per detik",
               f"= {format_id(v * 1000 / 3600)} meter per detik.")
        m, vol = rng.randint(2, 200), rng.choice([1, 2, 4, 5, 10, 20, 25, 50])
        tambah("massa jenis",
               f"massa jenis benda massa {m * vol} kg volume {vol} meter kubik berapa",
               f"= {format_id(m)} kg per meter kubik.")
        gaya, luas = rng.randint(10, 500), rng.choice([1, 2, 4, 5, 10, 20, 25, 50])
        tambah("tekanan", f"tekanan gaya {gaya * luas} newton luas {luas} meter persegi berapa",
               f"= {format_id(gaya)} pascal.")
        m, a = rng.randint(2, 100), rng.randint(2, 30)
        tambah("gaya newton",
               f"gaya massa {m} kg percepatan {a} meter per detik kuadrat berapa",
               f"= {format_id(m * a)} newton.")
        gaya, jarak = rng.randint(2, 200), rng.randint(2, 100)
        tambah("usaha joule", f"usaha gaya {gaya} newton jarak {jarak} meter berapa",
               f"= {format_id(gaya * jarak)} joule.")
        daya, waktu = rng.randint(10, 500), rng.choice([2, 4, 5, 10, 20, 25, 50])
        tambah("daya watt", f"daya usaha {daya * waktu} joule waktu {waktu} detik berapa",
               f"= {format_id(daya)} watt.")
        m, v = rng.randint(2, 100), rng.randint(2, 40)
        tambah("energi kinetik",
               f"energi kinetik massa {m} kg kecepatan {v} meter per detik berapa",
               f"= {format_id(0.5 * m * v * v)} joule.")
        arus, hambatan = rng.randint(2, 30), rng.randint(2, 50)
        tambah("arus listrik",
               f"arus listrik tegangan {arus * hambatan} volt hambatan {hambatan} ohm berapa",
               f"= {format_id(arus)} ampere.")
        arus, hambatan = rng.randint(2, 30), rng.randint(2, 50)
        tambah("tegangan listrik",
               f"tegangan listrik arus {arus} ampere hambatan {hambatan} ohm berapa",
               f"= {format_id(arus * hambatan)} volt.")
        arus, hambatan = rng.randint(2, 30), rng.randint(2, 50)
        tambah("hambatan listrik",
               f"hambatan listrik tegangan {arus * hambatan} volt arus {arus} ampere berapa",
               f"= {format_id(hambatan)} ohm.")
        m, c, dt = rng.randint(1, 20), rng.choice([100, 200, 400, 500, 1000, 4200]), rng.randint(5, 80)
        tambah("kalor",
               f"kalor massa {m} kg kalor jenis {c} joule per kg derajat celsius "
               f"kenaikan suhu {dt} derajat celsius berapa",
               f"= {format_id(m * c * dt)} joule.")
        debit, waktu = rng.randint(2, 100), rng.choice([2, 4, 5, 10, 20, 25, 50])
        tambah("debit air", f"debit air volume {debit * waktu} liter waktu {waktu} detik berapa",
               f"= {format_id(debit)} liter per detik.")
        modal = rng.randint(10, 500) * 100000
        bunga, tahun = rng.choice([2, 3, 4, 5, 6, 8, 10, 12]), rng.randint(1, 10)
        tambah("bunga sederhana",
               f"bunga sederhana modal rp{modal} bunga {bunga} persen per tahun "
               f"selama {tahun} tahun berapa bunganya",
               f"= Rp{format_id(modal * bunga / 100 * tahun)}.")
        harta = rng.randint(10, 1000) * 1000000
        tambah("zakat mal", f"zakat mal harta rp{harta} berapa",
               f"= Rp{format_id(harta * 2.5 / 100)}.")
        beli = rng.randint(10, 500) * 1000
        persen = rng.choice([5, 10, 15, 20, 25, 30, 40, 50])
        tambah("persen untung",
               f"beli rp{beli} jual rp{beli * (100 + persen) // 100} berapa persen untungnya",
               f"= {format_id(persen)} persen.")
        beli = rng.randint(10, 500) * 1000
        persen = rng.choice([5, 10, 15, 20, 25, 30, 40, 50])
        tambah("persen rugi",
               f"beli rp{beli} jual rp{beli * (100 - persen) // 100} berapa persen ruginya",
               f"= {format_id(persen)} persen.")
        bruto = rng.randint(20, 500)
        tara = rng.choice([2, 4, 5, 10, 20, 25])
        tambah("bruto neto tara",
               f"bruto {bruto} kg tara {tara} persen berapa netonya",
               f"= {format_id(bruto * (100 - tara) / 100)} kg.")
        per_bulan = rng.randint(10, 500) * 10000
        bulan = rng.choice([2, 3, 4, 5, 6, 10, 12, 24])
        tambah("cicilan per bulan",
               f"cicilan harga rp{per_bulan * bulan} dibayar {bulan} bulan tanpa bunga berapa per bulan",
               f"= Rp{format_id(per_bulan)}.")
        harga = rng.randint(10, 1000) * 10000
        d_a, d_b = rng.choice([(10, 10), (20, 10), (50, 20), (30, 10), (40, 25),
                               (25, 20), (50, 10), (20, 20), (60, 25), (30, 20),
                               (40, 10), (25, 10)])
        tambah("diskon bertingkat",
               f"diskon bertingkat harga rp{harga} diskon {d_a} persen lalu {d_b} persen jadi berapa",
               f"= Rp{format_id(harga * (100 - d_a) / 100 * (100 - d_b) / 100)}.")
        tinggi = rng.choice([140, 150, 160, 170, 180, 200])
        berat = rng.randint(40, 100)
        tambah("indeks massa tubuh",
               f"indeks massa tubuh berat {berat} kg tinggi {tinggi} cm berapa",
               f"= {format_id(berat / (tinggi / 100) ** 2)}.")
        c = rng.choice([0, 10, 20, 25, 30, 37, 40, 50, 60, 80, 100, -10, -20])
        tambah("celsius ke kelvin", f"{c} derajat celsius berapa kelvin",
               f"= {format_id(c + 273.15)} kelvin.")
        k = rng.choice([273, 283, 293, 300, 310, 313, 323, 333, 353, 373, 263, 253])
        tambah("kelvin ke celsius", f"{k} kelvin berapa derajat celsius",
               f"= {format_id(k - 273.15)} derajat Celsius.")
        c = rng.choice([0, 10, 20, 25, 30, 40, 50, 60, 80, 100, 5, 15])
        tambah("celsius ke reamur", f"{c} derajat celsius berapa reamur",
               f"= {format_id(c * 4 / 5)} derajat Reamur.")
        r = rng.choice([0, 8, 16, 20, 24, 32, 40, 48, 64, 80, 4, 12])
        tambah("reamur ke celsius", f"{r} derajat reamur berapa derajat celsius",
               f"= {format_id(r * 5 / 4)} derajat Celsius.")


    rng.shuffle(bank)
    inggris_balik = {}
    for kata_id, kata_en in sorted(BAHASA_INGGRIS.items()):
        inggris_balik.setdefault(kata_en.lower(), kata_id)
    # Fakta untuk aplikasi didedup per pertanyaan (yang pertama menang)
    # supaya pertanyaan dobel antarberkas data tidak membengkakkan model.
    _fakta_terlihat = set()
    _fakta_unik = []
    for _t, _j, _k in (FAKTA + PERCAKAPAN + PERINTAH_PLA + FAKTA_PELAJARAN
                       + PERCAKAPAN_BARU + PERINTAH_PLA_BARU
                       + FAKTA_PELAJARAN2 + PERCAKAPAN_BARU2
                       + FAKTA_NUSANTARA_24 + FAKTA_PELAJARAN_24
                       + PERCAKAPAN_24 + PERINTAH_PLA_24
                       + FAKTA_SD_25 + FAKTA_SMP_25 + FAKTA_SMA_IPA_25
                       + FAKTA_SMA_IPS_25 + FAKTA_BAHASA_25
                       + FAKTA_BAHASA_LAIN_25 + FAKTA_NUSANTARA_25
                       + PERCAKAPAN_25 + PERINTAH_PLA_25
                       + FAKTA_AGAMA_SEHAT_TEKNO_25
                       + FAKTA_SD_26 + FAKTA_SMP_26 + FAKTA_SMA_IPA_26
                       + FAKTA_SMA_IPS_26 + FAKTA_BAHASA_26
                       + FAKTA_BAHASA_LAIN_26 + FAKTA_NUSANTARA_26
                       + PERCAKAPAN_26 + PERINTAH_PLA_26
                       + FAKTA_AGAMA_SEHAT_TEKNO_26
                       + FAKTA_SD_27 + FAKTA_SMP_27 + FAKTA_SMA_IPA_27
                       + FAKTA_SMA_IPS_27 + FAKTA_BAHASA_27
                       + FAKTA_BAHASA_LAIN_27 + FAKTA_NUSANTARA_27
                       + PERCAKAPAN_27 + PERINTAH_PLA_27
                       + FAKTA_AGAMA_SEHAT_TEKNO_27
                       + FAKTA_SD_28 + FAKTA_SMP_28 + FAKTA_SMA_IPA_28
                       + FAKTA_SMA_IPS_28 + FAKTA_BAHASA_28
                       + FAKTA_BAHASA_LAIN_28 + FAKTA_NUSANTARA_28
                       + PERCAKAPAN_28 + PERINTAH_PLA_28
                       + FAKTA_AGAMA_SEHAT_TEKNO_28):
        if _t.lower() in _fakta_terlihat:
            continue
        _fakta_terlihat.add(_t.lower())
        _fakta_unik.append((_t, _j, _k))
    pengetahuan = {
        "nama_model": "PLA v1",
        "provinsi": {k.lower(): v for k, v in PROVINSI.items()},
        "negara": {k.lower(): v for k, v in NEGARA.items()},
        "fakta": [{"tanya": t, "jawab": j} for t, j, _ in _fakta_unik],
        "sinonim": SINONIM,
        "antonim": ANTONIM,
        "inggris": {k.lower(): v for k, v in BAHASA_INGGRIS.items()},
        "inggris_ke_indonesia": inggris_balik,
        "jawa_krama": {k.lower(): v for k, v in BAHASA_JAWA.items()},
        "peribahasa": {k.lower(): v for k, v in PERIBAHASA},
        "kata_baku": {k.lower(): v for k, v in KATA_BAKU.items()},
        "unsur_lambang": {nama.lower(): lambang for _, lambang, nama in UNSUR_KIMIA},
        "unsur_nama": {lambang.lower(): nama for _, lambang, nama in UNSUR_KIMIA},
        "surat_quran": {str(i): nama for i, nama in enumerate(SURAT_QURAN, 1)},
        "pahlawan_asal": {" ".join(nama.lower().replace(".", " ").split()): asal
                          for nama, asal in PAHLAWAN},
        "budaya": {f"{provinsi.lower()}|{kunci}": nilai
                   for provinsi, isi in BUDAYA_PROVINSI.items()
                   for kunci, nilai in isi.items() if nilai},
        "singkatan": {k.lower(): v for k, v in SINGKATAN.items()},
        "asmaul_husna": {k.lower(): v for k, v in ASMAUL_HUSNA},
        "malaikat": {k.lower(): v for k, v in MALAIKAT},
        "hari_besar": {k.lower(): v for k, v in HARI_BESAR},
        "geografi_indonesia": {
            (nama if nama.lower().startswith(jenis)
             else f"{jenis} {nama}").lower(): letak
            for jenis, peta in GEOGRAFI_INDONESIA.items()
            for nama, letak in peta.items()},
        "kabupaten_jawa": {k.lower(): v for k, v in
                           {**KABUPATEN_JAWA, **KABUPATEN_LUAR_JAWA}.items()},
        "nabi": {str(i): nama for i, nama in enumerate(NABI, 1)},
        "kecamatan_lamongan": {"daftar": ", ".join(KECAMATAN_LAMONGAN)},
    }
    (AKAR / "app/src/main/assets/pengetahuan.json").write_text(
        json.dumps(pengetahuan, ensure_ascii=False), encoding="utf-8")
    # Bank soal ditulis terkelompok: satu berkas per kelompok bahasa,
    # plus manifest berisi total dan jumlah per kelompok (hitungan ribuan).
    folder_bank = AKAR / "app/src/test/resources/bank-soal"
    folder_bank.mkdir(parents=True, exist_ok=True)
    for lama in folder_bank.glob("*.json"):
        lama.unlink()
    per_kelompok = {}
    for soal in bank:
        kelompok = KATEGORI_KE_KELOMPOK[soal["kategori"]]
        per_kelompok.setdefault(kelompok, []).append(soal)
    manifest = {"nama_model": "PLA v1", "total": len(bank),
                "total_ribuan": round(len(bank) / 1000, 3), "kelompok": {}}
    for kelompok in sorted(per_kelompok):
        soal_kelompok = per_kelompok[kelompok]
        nama_berkas = f"{kelompok}.json"
        (folder_bank / nama_berkas).write_text(
            json.dumps(soal_kelompok, ensure_ascii=False), encoding="utf-8")
        manifest["kelompok"][kelompok] = {
            "berkas": nama_berkas, "jumlah": len(soal_kelompok),
            "jumlah_ribuan": round(len(soal_kelompok) / 1000, 3)}
    (folder_bank / "manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=1), encoding="utf-8")
    berkas_lama = AKAR / "app/src/test/resources/bank-soal.json"
    if berkas_lama.exists():
        berkas_lama.unlink()

    per_kategori = {}
    for soal in bank:
        per_kategori[soal["kategori"]] = per_kategori.get(soal["kategori"], 0) + 1
    baris = ["# Laporan Bank Soal PLA v1", "",
             f"Total pertanyaan berbeda yang wajib dijawab benar: **{len(bank):,}**"
             .replace(",", "."),
             "", "| Kategori | Jumlah soal |", "|---|---|"]
    for kategori in sorted(per_kategori):
        baris.append(f"| {kategori} | {per_kategori[kategori]:,} |".replace(",", "."))
    baris += ["", "## Per kelompok bahasa", "",
              "| Kelompok | Jumlah soal | Dalam ribuan |", "|---|---|---|"]
    for kelompok in sorted(per_kelompok):
        jumlah = len(per_kelompok[kelompok])
        baris.append(f"| {kelompok} | {jumlah:,} | {jumlah / 1000:.3f} ribu |"
                     .replace(",", "."))
    baris += ["",
              "Bank soal ini dijalankan seluruhnya oleh uji unit Android di "
              "GitHub Actions ke mesin jawab aplikasi. Build gagal bila ada "
              "satu soal saja yang salah, jadi angka di atas terverifikasi, "
              "bukan klaim. Kemampuan sungguhan tidak boleh turun; sejak 18 Desember 2026 soal variasi angka berulang digantikan bertahap kemampuan dan pengetahuan sungguhan, jadi total soal boleh turun karena penggantian itu; contoh per pola disimpan secukupnya untuk membuktikan alat hitung benar.",
              "",
              "Catatan jujur: sebagian besar soal adalah hitungan, konversi "
              "satuan, angka ke kata, pecahan, geometri, bilangan romawi, "
              "suhu, bilangan istimewa, waktu dan tanggal hitungan, belanja "
              "dan uang, perbandingan dan skala, pola bilangan, serta "
              "konversi luas/volume/data digital, geometri lanjutan dan bangun ruang, pecahan lanjutan, bilangan berpangkat dan kelipatan, statistika dasar, serta satuan jumlah, kalender Nusantara (Hijriah, Jawa, pasaran, weton, neptu, windu), lingkaran dan sudut, persamaan sederhana, jarak dan waktu tempuh, tahun kabisat, serta perintah aplikasi PLA, yang memang bisa dijawab PLA v1 "
              "tanpa batas jumlah. Soal pengetahuan (geografi, kalender, "
              "fakta umum, sinonim/antonim, percakapan) jumlahnya lebih "
              "kecil dan ditambah bertahap setiap hari. Kemampuan umum di "
              "luar yang diuji bank soal ini tidak diklaim."]
    (AKAR / "model/laporan-bank-soal.md").write_text("\n".join(baris) + "\n", encoding="utf-8")
    print(f"total bank soal: {len(bank)}")
    for kategori in sorted(per_kategori):
        print(f"  {kategori}: {per_kategori[kategori]}")


if __name__ == "__main__":
    main()
