# Artefak 3D — Offline Image-to-3D Studio (Android / Kotlin / OpenGL ES 3.0)

Aplikasi Android **100% gratis, offline, tanpa API key, tanpa token, dan tanpa registrasi** untuk menjelajahi objek/artefak dalam 3D interaktif sekaligus mengubah gambar apa pun dari galeri menjadi model 3D yang bisa diputar 360°, dianalisa, dan diekspor ke format `.OBJ`.

## Fitur Utama

- **Upload Gambar Apa Saja ke 3D (100% Offline On-Device):**
  - Menggunakan **Android Photo Picker** tanpa izin penyimpanan (`PickVisualMedia`) — aman untuk Android modern & mematuhi kebijakan Google Play.
  - Segmentasi latar belakang otomatis (mendukung PNG transparan, foto latar studio polos dengan deteksi lubang tembus otomatis, serta mode *Frame Penuh Bas-Relief*).
  - 3 profil volume 3D (*Pahatan*, *Patung Bulat*, *Plakat Relief*) + pengatur ketebalan 3D langsung di viewport.
- **Mesin Render OpenGL ES 3.0 Real-Time:**
  - Gestur putar 360° (1 jari), pinch-to-zoom (2 jari), meja putar otomatis, 6 preset kamera, 3 preset pencahayaan galeri, dan 4 mode inspeksi (*Realistis*, *Ukiran/Relief*, *Wireframe*, *Clay Sculpt*).
  - Dilengkapi artefak default **Patung Ikan Batu Ukir Berlubang** dengan lubang mata tembus manifold dan 6 pin anotasi anatomi 3D.
- **Analisa Visual On-Device & Ekspor `.OBJ`:**
  - Ekstraksi palet warna dominan, rasio siluet, cakupan objek, dan jumlah rongga langsung di perangkat.
  - Ekspor mesh 3D kedap air (`.OBJ`) siap impor ke Blender, ZBrush, Sketchfab, atau WebGL `<model-viewer>`.

## Cara Build & Jalankan

Tidak diperlukan `.env`, `google-services.json`, token, ataupun API key apa pun:

```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```

## Lisensi

Dirilis di bawah lisensi [MIT](LICENSE) — bebas dipakai, dimodifikasi, dan dipublikasikan.
