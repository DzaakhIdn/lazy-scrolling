<div align="center">
  <img src="app/src/main/res/drawable/ic_geseraja_icon.png" alt="Logo GeserAja" width="112" />

  # GeserAja

  **Scroll layar HP atau tablet tanpa sentuh layar — cukup kibas tangan di depan kamera depan.**  
  Praktis saat tangan sedang kotor karena makan, masak, atau memegang sesuatu.

  ![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
  ![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20M3-7F52FF?logo=kotlin&logoColor=white)
  ![Privacy](https://img.shields.io/badge/Privasi-100%25%20Lokal-006399)
  ![Language](https://img.shields.io/badge/Bahasa-ID%20%7C%20EN-6848F5)
</div>

---

## 📱 Pratinjau Aplikasi

> *Gambar di bawah adalah pratinjau antarmuka (UI preview) Material Design 3. Kamu bisa mengganti file di `docs/screenshots/` dengan screenshot asli dari perangkatmu kapan saja.*

| Beranda | Uji Coba | Atur |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.jpg" alt="Pratinjau Beranda GeserAja" width="230" /> | <img src="docs/screenshots/lab.jpg" alt="Pratinjau Uji Coba GeserAja" width="230" /> | <img src="docs/screenshots/settings.jpg" alt="Pratinjau Pengaturan GeserAja" width="230" /> |
| Status layanan, tombol **Mulai**, checklist izin, preset cepat, & pintasan **Info Aplikasi** | Pratinjau kamera depan + radar gerakan, zona aman wajah, mode **Artikel** & **Kartu penuh** | Pola gestur, sensitivitas, jeda anti-double, jarak scroll, **Filter anti-makan**, & **Cegah balik arah** |

---

## ✨ Fitur Utama

- 🖐️ **Scroll bebas sentuh** di aplikasi apa pun (TikTok, Instagram Reels, YouTube Shorts, browser, resep, dll.) lewat kibasan tangan.
- 🎨 **Material Design 3 & Dynamic Color** — rapi, minimalis, mengikuti tema **Terang/Gelap** dan warna wallpaper perangkat (Android 12+), serta adaptif untuk **tablet** (*Navigation Rail* otomatis).
- 🌐 **Bilingual otomatis (ID / EN)** — otomatis mengikuti bahasa perangkat (**Bahasa Indonesia** & **English**). Pada Android 13+/Samsung, bahasa juga bisa dipilih khusus per-aplikasi lewat **Info Aplikasi → Bahasa**.
- 🔒 **100% lokal di perangkat** — tanpa izin internet, tanpa merekam/mengirim video, dan tanpa membaca isi layar.
- 🍜 **Filter anti-makan** — meredam gerakan kecil di area tengah bawah kamera (mulut mengunyah / sendok).
- ↩️ **Cegah balik arah** — mengabaikan gerakan pelan saat tangan turun kembali ke posisi semula agar tidak memicu scroll balik secara tidak sengaja.
- 🎛️ **Kalibrasi fleksibel** — atur arah gestur, sensitivitas, jeda anti-double, jarak scroll, dan balik arah.
- ⚡ **Preset cepat** — **Mode makan**, **Reels & TikTok**, dan **Baca artikel**.
- 🧪 **Halaman Uji Coba** — tes kibasan tangan langsung dengan pratinjau kamera dan radar gerakan tanpa perlu izin Aksesibilitas.
- 🔔 **Berjalan di latar belakang** — notifikasi praktis berisi tombol **Jeda / Lanjut** dan **Hentikan**.
- 📳 Umpan balik **getar halus** dan **bunyi klik lembut** (opsional).

---

## 📲 Cara Install

1. Buka halaman [**Releases**](https://github.com/DzaakhIdn/lazy-scrolling/releases) dan unduh file `GeserAja-vX.X.X.apk` pada bagian **Assets**.
2. Buka file `.apk` tersebut. Jika diminta, izinkan **Instal dari sumber tidak dikenal / Unknown apps**.
3. Buka **GeserAja**, lalu di tab **Beranda** aktifkan tiga izin berikut:

   | Izin | Fungsi |
   | --- | --- |
   | 📷 **Kamera depan** | Membaca arah kibasan tangan secara lokal di HP |
   | ♿ **Aksesibilitas** | Menjalankan usapan scroll otomatis di aplikasi lain |
   | 🔔 **Notifikasi** | Menampilkan tombol cepat Jeda & Hentikan |

4. Ketuk **Mulai**, lalu buka aplikasi favoritmu dan kibaskan tangan di depan kamera.

### ⚠️ Muncul "App was denied access" di Samsung / Android 13+?

Karena GeserAja dipasang dari file **APK** (bukan Play Store/Galaxy Store), Android 13+ dan HP Samsung secara otomatis mengunci izin **Aksesibilitas** (*Restricted settings*). Cara membukanya hanya sekali:

1. Buka **Aksesibilitas**, ketuk **GeserAja Scroll Bebas Sentuh** sekali (jika muncul *"App was denied access"*, tutup).
2. Buka **Info Aplikasi** GeserAja (ada tombol pintasnya langsung di **Beranda**), ketuk ikon **⋮** (kanan atas), lalu pilih **"Izinkan pengaturan terbatas" / "Allow restricted settings"**.
3. Kembali ke **Aksesibilitas**, lalu aktifkan **GeserAja Scroll Bebas Sentuh**.

---

## 🖐️ Cara Penggunaan

### Mulai cepat (3 langkah)

1. **Siapkan posisi HP:** Sandarkan HP atau tablet sedikit miring (sekitar 15–25°) di sebelah mangkuk/piring dengan jarak tangan **25–45 cm** dari kamera depan.
2. **Pilih mode & latihan sebentar:** Gunakan preset **Mode makan** (kibas kiri/kanan agar gerak sendok di depan wajah tidak mengganggu), lalu coba di tab **Uji Coba**.
3. **Nyalakan & pakai di aplikasi lain:** Kembali ke **Beranda**, ketuk **Mulai**, lalu buka TikTok, Instagram Reels, atau browser tanpa menyentuh layar.

### Arti gestur tangan

| Gestur di depan kamera | Hasil scroll (bawaan) |
| --- | --- |
| Kibas ke **atas** ↑ atau ke **kiri** ← | **Scroll bawah** (konten berikutnya) |
| Kibas ke **bawah** ↓ atau ke **kanan** → | **Scroll atas** (konten sebelumnya) |

> Aktifkan **Balik arah scroll** di tab **Atur** jika ingin menukar arah di atas.

### Tips supaya gestur akurat

- Lakukan kibasan yang **tegas dan cukup cepat** — gerakan pelan saat menurunkan tangan kembali ke meja sengaja diabaikan oleh fitur **Cegah balik arah**.
- Gunakan arah **Samping (Kiri / Kanan)** saat makan dengan sendok/sumpit di depan wajah.
- Beri jeda singkat antar-kibasan sesuai pengaturan **Jeda anti-double**.
- Kalau tangan tetap ingin memicu arah sebaliknya secara langsung, lakukan kibasan **lebih cepat dan sedikit lebih lebar**.

### Preset cepat

| Preset | Pola gestur | Sensitivitas | Jarak scroll | Jeda |
| --- | --- | :---: | :---: | :---: |
| 🍜 **Mode makan** (bawaan) | Kiri / Kanan | 6 | Standar | 950 ms |
| 🎬 **Reels & TikTok** | Semua arah | 8 | Penuh | 650 ms |
| 📖 **Baca artikel** | Atas / Bawah | 5 | Pendek | 1100 ms |

Mengubah salah satu pengaturan gestur secara manual otomatis mengganti preset menjadi **Kustom**.

### Daftar pengaturan (tab Atur)

| Pengaturan | Pilihan | Bawaan |
| --- | --- | --- |
| Pola gestur | Vertikal, Samping, Semua | Samping |
| Balik arah scroll | Nyala / Mati | Mati |
| Sensitivitas | 1 – 10 | 6 |
| Jeda anti-double | 0,4 – 1,8 detik | 0,9 detik |
| Jarak scroll | Pendek (34%), Standar (56%), Penuh (78%) | Standar |
| Filter anti-makan | Nyala / Mati | Nyala |
| Cegah balik arah | Nyala / Mati | Nyala |
| Getar halus | Nyala / Mati | Nyala |
| Bunyi klik lembut | Nyala / Mati | Mati |
| Statistik scroll | Lihat total & reset | 0 |

### Mengganti bahasa (ID / EN)

- Secara otomatis mengikuti **bahasa perangkat** kamu.
- Pada **Android 13+ / Samsung One UI**: buka **Info Aplikasi GeserAja → Bahasa (Language)** untuk memilih **Bahasa Indonesia** atau **English** khusus aplikasi ini.

---

## ⚙️ Cara Kerja (Arsitektur Singkat)

```text
Kamera depan ──► HandMotionAnalyzer ──► GestureRuntimeBus ──► GestureScrollAccessibilityService
 (CameraX)      (deteksi gerakan)      (state aplikasi)       (menjalankan swipe di layar)
```

1. **CameraX** mengirim frame ke `HandMotionAnalyzer`. Hanya kanal kecerahan (`Y`) yang dipakai lalu diringkas menjadi grid **16 × 20** (ringan & hemat baterai).
2. **Deteksi gerakan**: perubahan kecerahan antar-frame dihitung per sel dan titik pusat gerakan dilacak selama ~480 ms.
3. **Validasi gestur**: gerakan baru dianggap kibasan jika cukup jauh, cukup cepat, dan cukup lurus. **Filter anti-makan** meredam bobot area tengah bawah kamera, sementara **Cegah balik arah** menolak gerakan balik yang pelan setelah scroll.
4. **Scroll layar**: `GestureScrollAccessibilityService` mengirim satu swipe vertikal sesuai jarak pilihan tanpa membaca isi layar (`canRetrieveWindowContent="false"`).
5. **Latar belakang**: `GestureCameraForegroundService` menjaga kamera tetap memindai saat kamu berpindah ke aplikasi lain, lengkap dengan kontrol di notifikasi. Jika perangkat tidak memiliki kamera depan, kamera belakang dipakai sebagai cadangan.

---

## 🛠️ Build Sendiri (untuk developer)

### Kebutuhan

- **Android Studio** terbaru, atau **JDK 21** untuk build lewat terminal
- **Android SDK Platform 37 (`platforms;android-37.0`)** dan **Build-Tools 37.0.0**
- Perangkat Android **7.0 (API 24)** ke atas dengan kamera

```bash
# 1. Clone repo
git clone https://github.com/DzaakhIdn/lazy-scrolling.git
cd lazy-scrolling

# 2. Siapkan debug.keystore (bila belum ada di root)
keytool -genkeypair -v \
  -keystore debug.keystore \
  -storepass android \
  -alias androiddebugkey \
  -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"

# 3. Build APK debug
chmod +x gradlew
./gradlew :app:assembleDebug
```

File APK akan tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Untuk langsung pasang ke perangkat terhubung:

```bash
./gradlew :app:installDebug
```

---

## 🚀 Rilis Otomatis (GitHub Actions)

Workflow [`.github/workflows/android-release.yml`](.github/workflows/android-release.yml) otomatis membangun APK dan memublikasikannya ke **GitHub Releases**:

- **Manual:** Tab **Actions** → **Build & Release APK GeserAja** → **Run workflow** → masukkan versi (contoh `v1.0.5`).
- **Lewat tag:**

  ```bash
  git tag v1.0.5
  git push origin v1.0.5
  ```

---

## 📁 Struktur Proyek

```text
.
├── docs/screenshots/                          # Pratinjau UI untuk README (home, lab, settings)
└── app/src/main/
    ├── res/
    │   ├── values/strings.xml                 # Bahasa Inggris (default)
    │   ├── values-in/strings.xml              # Bahasa Indonesia
    │   └── xml/locales_config.xml             # Konfigurasi bahasa per-aplikasi (Android 13+)
    └── java/com/example/
        ├── MainActivity.kt                    # Navigasi adaptif (NavigationBar / NavigationRail)
        ├── data/
        │   ├── GestureModels.kt               # Model pengaturan, arah gestur, preset (@StringRes)
        │   ├── GestureSettingsRepository.kt   # Simpan preferensi lokal (DataStore)
        │   └── DemoFeedData.kt                # Feed latihan di halaman Uji Coba
        ├── service/
        │   ├── GestureCameraForegroundService.kt   # Kamera latar belakang + notifikasi
        │   ├── GestureScrollAccessibilityService.kt # Pengirim swipe scroll otomatis
        │   └── GestureRuntimeBus.kt                # State bersama antar komponen
        ├── vision/
        │   └── HandMotionAnalyzer.kt          # Deteksi kibasan + filter anti-makan & anti-balik
        └── ui/
            ├── GestureViewModel.kt
            ├── components/MotionRadarOverlay.kt    # Pratinjau kamera + radar gerakan
            ├── screens/                            # HomeScreen, LabScreen, SettingsScreen
            └── theme/                              # Material Design 3 + Dynamic Color
```

---

## 🧰 Teknologi

- **Kotlin** + **Jetpack Compose** (**Material Design 3** & **Dynamic Color**)
- **CameraX** untuk analisis frame kamera depan secara real-time
- **DataStore Preferences** untuk menyimpan kalibrasi lokal
- **Navigation Compose**, **Lifecycle ViewModel**, **Kotlin Coroutines & Flow**
- **Android AccessibilityService** untuk menjalankan gerakan scroll lintas aplikasi

---

<details>
<summary><strong>🇬🇧 English Summary</strong></summary>

**GeserAja** lets you scroll your Android phone or tablet completely hands-free using front-camera hand waves — ideal while eating or cooking.

- **100% On-Device & Private:** No internet permission, no video recording, and `canRetrieveWindowContent="false"`.
- **Smart Filters:** Includes **Anti-dining filter** (dampens subtle lower-center mouth/utensil movement) and **Prevent bounce-back** (ignores slow motion when lowering your hand back to rest).
- **Automatic Language Support:** Follows your device language (**English** and **Bahasa Indonesia**), plus Android 13+ per-app language selection.
- **Quick Setup:** Download the latest APK from [Releases](https://github.com/DzaakhIdn/lazy-scrolling/releases), grant **Front camera** & **Accessibility** (on Android 13+/Samsung, tap **App Info → ⋮ → Allow restricted settings** once), then press **Start**.

</details>

---

Dibuat oleh [@DzaakhIdn](https://github.com/DzaakhIdn) 🖐️
