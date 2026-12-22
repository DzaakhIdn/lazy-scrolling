# GeserAja

**Scroll layar HP tanpa menyentuh layar, cukup kibas tangan di depan kamera depan.**
Praktis saat tangan sedang kotor karena makan, masak, atau pegang sesuatu.

---

## ✨ Fitur

- 🖐️ **Scroll bebas sentuh** di aplikasi apa pun (feed, Reels, TikTok, artikel) lewat kibasan tangan.
- 🔒 **100% lokal di perangkat.** Aplikasi tidak meminta izin internet, tidak merekam video, dan tidak membaca isi layar.
- 🍜 **Filter anti-makan** yang meredam gerakan kecil di area tengah bawah kamera (mulut yang mengunyah, sendok).
- ↩️ **Cegah balik arah**, supaya tangan yang turun kembali ke posisi semula tidak memicu scroll ke arah sebaliknya.
- 🎛️ **Bisa diatur**: arah gestur, sensitivitas, jeda antar-scroll, jarak scroll, dan balik arah.
- ⚡ **Preset cepat**: Mode Makan, Reels & TikTok, dan Baca Artikel.
- 🧪 **Halaman Uji Coba** dengan pratinjau kamera dan radar gerakan, untuk latihan tanpa perlu izin Aksesibilitas.
- 🔔 **Berjalan di latar belakang** dengan notifikasi berisi tombol Jeda, Lanjut, dan Hentikan.
- 📳 Umpan balik getar halus dan bunyi klik (opsional).

---

## 📲 Cara Install (untuk pengguna)

1. Buka halaman [**Releases**](https://github.com/DzaakhIdn/lazy-scrolling/releases) dan unduh file `GeserAja-vX.X.X.apk` di bagian **Assets**.
2. Buka file `.apk` tersebut. Jika diminta, izinkan **Instal dari sumber tidak dikenal**.
3. Buka aplikasi **GeserAja**, lalu di menu **Beranda** aktifkan tiga izin berikut:

   | Izin | Untuk apa |
   | --- | --- |
   | 📷 **Kamera depan** | Membaca gerakan tangan secara lokal |
   | ♿ **Aksesibilitas** | Menjalankan scroll di aplikasi lain |
   | 🔔 **Notifikasi** | Tombol jeda dan hentikan cepat |

4. Tekan **Mulai**. Selesai, sekarang buka aplikasi lain dan kibas tangan di depan kamera.

### ⚠️ Muncul "App was denied access"?

Karena GeserAja dipasang dari file APK (bukan Play Store), Android 13+ dan HP Samsung mengunci izin Aksesibilitas secara otomatis. Cara membukanya:

1. Buka **Aksesibilitas**, lalu ketuk **GeserAja** sekali. Jika muncul *"App was denied access"*, tutup saja.
2. Buka **Info Aplikasi** GeserAja, ketuk ikon **⋮** (kanan atas), lalu pilih **"Izinkan pengaturan terbatas"** / **"Allow restricted settings"**.
3. Kembali ke **Aksesibilitas** dan aktifkan **GeserAja**.

Di dalam aplikasi sudah ada tombol pintas **Info Aplikasi** dan **Aksesibilitas** untuk langkah ini.

---

## 🖐️ Cara Pakai

| Gestur di depan kamera | Hasil scroll |
| --- | --- |
| Kibas ke **atas** ↑ atau ke **kiri** ← | Scroll ke bawah (konten berikutnya) |
| Kibas ke **bawah** ↓ atau ke **kanan** → | Scroll ke atas (konten sebelumnya) |

Aktifkan **Balik arah scroll** di menu **Atur** kalau ingin arahnya dibalik.

**Tips supaya gestur terbaca:**

- Kibas dengan cepat dan jelas, bukan gerakan pelan. Gerakan yang lambat sengaja diabaikan.
- Gerakkan tangan lurus ke satu arah.
- Setelah scroll, ada jeda singkat sebelum gestur berikutnya bisa terbaca (atur di **Jeda anti-double**).
- Kalau belum yakin, latihan dulu di menu **Uji Coba**.

### Preset cepat

| Preset | Arah gestur | Sensitivitas | Jarak scroll | Jeda |
| --- | --- | --- | --- | --- |
| 🍜 **Mode Makan** (bawaan) | Kiri / Kanan | 6 | Standar | 950 ms |
| 🎬 **Reels & TikTok** | Semua Arah | 8 | Penuh | 650 ms |
| 📖 **Baca Artikel** | Atas / Bawah | 5 | Pendek | 1100 ms |

Mengubah pengaturan gestur secara manual (arah, sensitivitas, jeda, jarak, filter anti-makan, balik arah) akan mengganti preset menjadi **Kustom**.

### Pengaturan (menu Atur)

| Pengaturan | Pilihan | Bawaan |
| --- | --- | --- |
| Pola gestur | Atas / Bawah, Kiri / Kanan, Semua Arah | Kiri / Kanan |
| Balik arah scroll | Nyala / Mati | Mati |
| Sensitivitas | 1 sampai 10 | 6 |
| Jeda anti-double | 400 sampai 1800 ms | 900 ms |
| Jarak scroll | Pendek (34% layar), Standar (56%), Penuh (78%) | Standar |
| Filter anti-makan | Nyala / Mati | Nyala |
| Cegah balik arah | Nyala / Mati | Nyala |
| Getar halus | Nyala / Mati | Nyala |
| Bunyi klik lembut | Nyala / Mati | Mati |
| Statistik scroll | Lihat jumlah dan reset | 0 |

---

## ⚙️ Cara Kerjanya

```
Kamera depan ──► HandMotionAnalyzer ──► GestureRuntimeBus ──► GestureScrollAccessibilityService
 (CameraX)      (deteksi gerakan)      (state aplikasi)       (menjalankan swipe di layar)
```

1. **Kamera** (CameraX) mengirim frame ke `HandMotionAnalyzer`. Hanya kanal kecerahan (Y) yang dibaca, lalu diringkas menjadi grid 16 × 20.
2. **Deteksi gerakan**: perubahan kecerahan antar-frame dihitung per sel. Titik pusat gerakan dilacak selama sekitar 480 ms.
3. **Validasi gestur**: gerakan baru dianggap kibasan kalau cukup jauh, cukup cepat, dan cukup lurus. Filter anti-makan menurunkan bobot area tengah bawah kamera, dan pelindung balik arah mengabaikan gerakan berlawanan yang pelan setelah scroll.
4. **Scroll**: `GestureScrollAccessibilityService` mengirim satu gerakan swipe vertikal ke layar sesuai jarak scroll yang dipilih. Layanan ini tidak membaca isi jendela (`canRetrieveWindowContent="false"`).
5. **Latar belakang**: `GestureCameraForegroundService` menjaga kamera tetap aktif saat kamu membuka aplikasi lain, lengkap dengan notifikasi. Kalau HP tidak punya kamera depan, kamera belakang yang dipakai.

---

## 🛠️ Build Sendiri (untuk developer)

### Kebutuhan

- **Android Studio** versi terbaru, atau JDK 21 untuk build lewat terminal (sama seperti di GitHub Actions)
- **Android SDK Platform 37** dan **Build-Tools 37.0.0**
- HP Android **7.0 (API 24)** ke atas yang punya kamera

Gradle Wrapper (Gradle 9.3.1) sudah ada di repo, jadi tidak perlu install Gradle terpisah.

### Langkah

```bash
# 1. Clone repo
git clone https://github.com/DzaakhIdn/lazy-scrolling.git
cd lazy-scrolling

# 2. Buat debug.keystore (file ini tidak ikut di repo, tapi dibutuhkan build debug)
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

Hasil APK ada di `app/build/outputs/apk/debug/app-debug.apk`. Pasang ke HP yang tersambung dengan:

```bash
./gradlew :app:installDebug
```

> 💡 File `.env` tidak wajib. Build otomatis memakai `.env.example` sebagai cadangan, dan aplikasi ini tidak memakai API key apa pun.

### Menjalankan test

```bash
./gradlew test                  # unit test (termasuk Robolectric)
./gradlew connectedAndroidTest  # instrumented test, butuh HP/emulator tersambung
```

### Build release

Build `release` ditandatangani dengan keystore milikmu sendiri. Siapkan file `my-upload-key.jks` di root proyek (atau isi `KEYSTORE_PATH`) beserta variabel lingkungan berikut, lalu jalankan `./gradlew :app:assembleRelease`.

| Variabel | Keterangan |
| --- | --- |
| `KEYSTORE_PATH` | Lokasi keystore (opsional, bawaan `my-upload-key.jks` di root) |
| `STORE_PASSWORD` | Password keystore |
| `KEY_PASSWORD` | Password key dengan alias `upload` |

---

## 🚀 Rilis Otomatis (GitHub Actions)

Workflow [`.github/workflows/android-release.yml`](.github/workflows/android-release.yml) membuat APK dan GitHub Release secara otomatis.

- **Lewat tag**: push tag yang diawali `v`.

  ```bash
  git tag v1.0.4
  git push origin v1.0.4
  ```

- **Manual**: buka tab **Actions**, pilih **Build & Release APK GeserAja**, klik **Run workflow**, lalu isi nomor versi (contoh `v1.0.4`).

Workflow akan membuat APK debug bernama `GeserAja-<versi>.apk` dan melampirkannya ke halaman Release.

---

## 📁 Struktur Proyek

```
app/src/main/java/com/example/
├── MainActivity.kt                      # Navigasi: Beranda, Uji Coba, Atur
├── data/
│   ├── GestureModels.kt                 # Model pengaturan, arah gestur, preset
│   ├── GestureSettingsRepository.kt     # Simpan pengaturan (DataStore)
│   └── DemoFeedData.kt                  # Isi feed latihan di halaman Uji Coba
├── service/
│   ├── GestureCameraForegroundService.kt   # Kamera di latar belakang + notifikasi
│   ├── GestureScrollAccessibilityService.kt # Menjalankan swipe scroll
│   └── GestureRuntimeBus.kt                 # State bersama antar komponen
├── vision/
│   └── HandMotionAnalyzer.kt            # Algoritma deteksi kibasan tangan
└── ui/
    ├── GestureViewModel.kt
    ├── components/MotionRadarOverlay.kt # Pratinjau kamera + radar gerakan
    ├── screens/                         # HomeScreen, LabScreen, SettingsScreen
    └── theme/
```

---

## 🧰 Teknologi

- [Kotlin](https://kotlinlang.org) + [Jetpack Compose](https://developer.android.com/jetpack/compose) (Material 3)
- [CameraX](https://developer.android.com/training/camerax) untuk analisis frame kamera
- [DataStore Preferences](https://developer.android.com/topic/libraries/architecture/datastore) untuk menyimpan pengaturan
- Navigation Compose, Lifecycle ViewModel, Kotlin Coroutines
- Android `AccessibilityService` untuk menjalankan gerakan scroll

---

Dibuat oleh [@DzaakhIdn](https://github.com/DzaakhIdn) 🖐️
