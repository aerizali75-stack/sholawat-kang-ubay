PANDUAN LAGU BAWAAN DEVELOPER (SHOLAWAT KANG UBAY)
==================================================

Aplikasi SHOLAWAT KANG UBAY HANYA memutar file MP3 (atau .m4a, .wav, .ogg,
.flac, .aac) yang dimasukkan oleh developer ke dalam folder ini:

    app/src/main/assets/mp3/

Tidak ada lagu contoh/palsu yang dimasukkan ke database dan pengguna
tidak dapat mengimpor lagu lain dari penyimpanan HP.

CARA MENAMBAHKAN LAGU:
1. Unggah / salin file MP3 Anda ke dalam folder `app/src/main/assets/mp3/`.
2. Disarankan memakai nama format "Artis - Judul Lagu.mp3" atau lengkapi
   tag ID3 (Title, Artist, Album, Genre, Cover Album).
3. Anda juga boleh membuat subfolder per kategori, contoh:
       app/src/main/assets/mp3/Sholawat Nabi/
       app/src/main/assets/mp3/Sholawat Merdu/
       app/src/main/assets/mp3/Qasidah/
       app/src/main/assets/mp3/Hadroh/
       app/src/main/assets/mp3/Sholawat Jawa/
       app/src/main/assets/mp3/Sholawat Sunda/
       app/src/main/assets/mp3/Sholawat Modern/
       app/src/main/assets/mp3/Sholawat Tradisional/
       app/src/main/assets/mp3/Lagu Islami/
4. (Opsional) Untuk menambahkan lirik otomatis, taruh file `.txt` atau
   `.lrc` dengan nama yang sama persis di sebelah file MP3-nya, contoh:
       sholawat_badar.mp3
       sholawat_badar.txt
5. Jalankan ulang / rebuild aplikasi. Seluruh file audio di folder ini
   akan otomatis disinkronkan ke database Room dan langsung siap diputar
   secara offline dengan Media3 ExoPlayer.

Jika Anda menghapus file MP3 dari folder ini lalu menjalankan ulang
aplikasi, lagu tersebut otomatis ikut dihapus dari daftar putar aplikasi.

File README.txt ini akan diabaikan otomatis oleh pemindai audio.
