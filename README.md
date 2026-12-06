# KampusPay

E-wallet **simulasi** (saldo virtual, bukan uang asli) untuk UAS Mobile Programming.
Kotlin, XML + Material 3, MVVM sederhana, Firebase Auth + Firestore.

## Cara menjalankan

1. **Buat project Firebase** di https://console.firebase.google.com
2. Di project itu, tambahkan **aplikasi Android** dengan package name `com.salman.dompetku`.
3. Unduh `google-services.json` dan taruh di folder `app/` (sejajar dengan `app/build.gradle.kts`).
4. Firebase Console, menu **Build, Authentication**: aktifkan provider **Email/Password**.
5. Menu **Build, Firestore Database**: buat database, lalu tab **Rules**: tempel isi `firestore.rules`.
6. Buka folder project ini di **Android Studio** (Koala atau lebih baru, JDK 17), tunggu Gradle Sync selesai.
7. Sambungkan HP (USB debugging) atau pakai emulator, lalu klik Run.

Tanpa `google-services.json` build akan gagal dengan pesan "File google-services.json is missing".

## Status per minggu

- [x] Minggu 1: setup project, login, registrasi, sesi tersimpan, logout
- [x] Minggu 2: transaksi (Top Up dan Bayar), RecyclerView, pencarian dan filter
- [x] Minggu 3: detail, BottomNavigationView, transfer, scan QR, validasi
- [ ] Minggu 4: testing, signed APK, GitHub Releases, laporan, video demo

## Struktur

app/src/main/java/com/salman/dompetku/
DompetKuApp.kt                 tema gelap dan channel notifikasi
data/AuthRepository.kt         akun dan profil (Firebase Auth, Firestore)
data/TransactionRepository.kt  transaksi, saldo, transfer
data/Transaksi.kt              model transaksi
ui/auth/                       LoginActivity, RegisterActivity, AuthViewModel
ui/main/                       MainActivity (navigasi bawah), Home, History,
Send, Profile (fragment), DetailActivity,
ViewModel dan adapter
util/                          Formatters, Validators, ThemePrefs,
ProfilePhoto, TransactionNotifier, NetworkMonitor
