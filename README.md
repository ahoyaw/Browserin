# Browserin

Browser Android berbasis WebView yang berfokus pada privasi, dengan pemblokir iklan, DNS, dan kontrol media.

## Pemblokiran iklan
- Daftar filter dari URL dalam format filter umum dan hosts.
- Aturan host, path, pengecualian, dan opsi `third-party`.
- Filter kosmetik umum dan khusus domain.
- Pemilih elemen untuk memblokir bagian halaman, dengan pratinjau.
- Aturan buatan pengguna dalam bentuk `selektor` atau `situs##selektor`.
- Pilihan Mati atau Nyala, bisa diatur per situs.
- Pemblokiran pop-up tanpa interaksi.

## Privasi
- User Agent generik tanpa model perangkat.
- Penyamaran canvas, WebGL, core CPU, memori, bahasa, platform, baterai, koneksi, dan client hints.
- Header `DNT`, `Sec-GPC`, dan sinyal Do Not Track lewat JavaScript.
- Penghapusan header `X-Requested-With` dan pilihan kebijakan Referer.
- Pemblokiran cookie pihak ketiga, parameter pelacak, dan WebRTC.
- Penolakan izin kamera, mikrofon, dan lokasi secara bawaan.
- Hanya HTTPS dengan penolakan sertifikat bermasalah.
- Pilihan zona waktu UTC, perlindungan layar, dan mematikan JavaScript.

## Tab dan penelusuran
- Tab biasa dan samaran dalam daftar berisi ikon, judul, dan alamat.
- Hapus semua tab pada mode yang sedang tampil.
- Situs dari hasil pencarian dibuka di tab baru, bisa dimatikan di Pengaturan.
- Pemulihan tab terakhir saat aplikasi dibuka lagi.
- Pemulihan posisi scroll dan video saat kembali atau maju.

## Markah
- Folder dipilih atau dibuat lewat Ubah pada markah.
- Markah terbaru berada di urutan terbawah.
- Urutan diubah dengan menahan lalu menggeser.
- Konfirmasi sebelum menghapus markah halaman aktif.

## Data
- Data situs dikelompokkan per situs.
- Pilihan data yang dihapus saat keluar atau sekarang.
- Data situs di markah dipertahankan kecuali dipilih untuk dihapus.
- Situs aktif dikecualikan dari hapus data lewat menu utama.
- Pengecualian hapus data mempertahankan cookie dan penyimpanan per domain atau beserta subdomainnya.

## Lainnya
- Pengaturan kamera, mikrofon, lokasi, putar otomatis, mode desktop, JavaScript, pop-up, dan blokir iklan per situs.
- Pembukaan tautan di aplikasi lain dengan konfirmasi.
- Media latar belakang dengan notifikasi pemutar.
- Pembukaan berkas HTML, XHTML, SVG, dan XML dari aplikasi lain.
- Pengunduh paralel dengan jeda dan lanjut.
- Unduhan `blob:`, `data:`, dan `filesystem:` dari halaman ditulis per potongan ke folder Unduhan.
