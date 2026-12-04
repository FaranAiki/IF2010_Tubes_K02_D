# Nangor Blast

Tugas Besar IF2010 Pemrograman Berorientasi Objek, K02 Kelompok D.

Nangor Blast adalah permainan bergaya Bomberman yang ditulis dalam Java. Pemain mengendalikan Deeper di peta **White Glacier**, menghancurkan blok, mengalahkan musuh dan boss **Mantis**, lalu keluar lewat pintu exit.

Program ditampilkan dengan GUI (JavaFX).

## Anggota

| Nama | NIM |
| --- | --- |
| Muhammad Faran Aiki | 18225122 |
| Karen Evangeline Wahyudi | 18225066 |
| Bima Aditama Wibowo Putro | 18225040 |

## Fitur

- Peta White Glacier dibaca dari `config/map.conf`.
- Blok hancur dan blok es, serta power-up.
- Beberapa jenis bom: normal, remote, dan lainnya; ganti jenis dengan `Q`.
- Musuh biasa dengan perilaku patrol/chase, ditambah boss Mantis.
- Skor: musuh, boss, dan bonus menang (sisa nyawa + sisa waktu).
- **Bonus:** GUI (B01), Bomb Kick (B02), Map Maker (B03), pilihan outfit karakter.

## Kontrol

| Tombol | Aksi |
| --- | --- |
| `W A S D` / panah | Bergerak |
| `Space` | Taruh bom |
| `Q` | Ganti jenis bom |
| `E` | Ledakkan bom remote |
| `Esc` | Pause / kembali |
| Jalan menabrak bom | Tendang bom (petak di belakang bom harus kosong) |

## Menjalankan versi portable (Windows, tanpa install)

1. Unduh `Nangor-Blast-Windows-Portable-Boss.zip` dari halaman **Releases**.
2. Ekstrak zip-nya.
3. Jalankan `PLAY-NANGOR-BLAST.bat`.

Java dan JavaFX sudah ikut di dalam zip.

## Kompilasi dan menjalankan dari source

### Kebutuhan

- JDK 21 atau lebih baru (diuji dengan JDK 25)
- JavaFX SDK yang versinya sesuai dengan JDK: unduh dari https://openjfx.io lalu ekstrak

Jalankan semua perintah dari folder root repo, karena aset dibaca dari `asset/` dan `config/`.

### Windows (PowerShell)

```powershell
$FX = "C:\path\ke\javafx-sdk\lib"
javac --module-path $FX --add-modules javafx.controls,javafx.media -d bin (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
java --module-path $FX --add-modules javafx.controls,javafx.media -cp bin nabla.Main javafx
```

### Linux / macOS

```bash
FX=/path/ke/javafx-sdk/lib
javac --module-path "$FX" --add-modules javafx.controls,javafx.media -d bin $(find src -name "*.java")
java --module-path "$FX" --add-modules javafx.controls,javafx.media -cp bin nabla.Main javafx
```

Kalau hasil compile lama masih ada, hapus folder `bin` dulu sebelum compile ulang.

## Struktur folder

```
src/nabla/    source code (game, model, controller, ui)
asset/        gambar dan suara
config/       konfigurasi peta (map.conf)
```
