package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

data class DiningFeedItem(
    val id: Int,
    val title: String,
    val category: String,
    val readTime: String,
    val summary: String,
    val steps: List<String>,
    @DrawableRes val imageRes: Int
)

object DemoFeedData {
    val items: List<DiningFeedItem> = listOf(
        DiningFeedItem(
            id = 1,
            title = "Ramen Kaldu Gurih 15 Menit",
            category = "Makan Malam",
            readTime = "3 mnt baca",
            summary = "Kuah miso-wijen hangat dengan telur setengah matang lembut, pas buat nemenin waktu santai sambil tetap scroll tanpa tangan kotor.",
            steps = listOf(
                "Tumis bawang putih & jahe parut dengan minyak wijen.",
                "Tuang kaldu ayam hangat, pasta miso, dan sedikit kecap asin.",
                "Masukkan mie segar dan sajikan bersama telur ajitama."
            ),
            imageRes = R.drawable.img_feed_ramen_1797905779593
        ),
        DiningFeedItem(
            id = 2,
            title = "Nasi Goreng Kampung Asap",
            category = "Favorit Lokal",
            readTime = "4 mnt baca",
            summary = "Aroma bawang merah goreng dan terasi panggang dipadu telur ceplok setengah matang plus kerupuk udang renyah.",
            steps = listOf(
                "Gunakan nasi dingin semalaman agar butiran tidak menggumpal.",
                "Tumis bumbu halus di api besar sampai harum berasap.",
                "Aduk cepat bersama kecap manis di pinggir wajan panas."
            ),
            imageRes = R.drawable.img_feed_nasigoreng_1797905782156
        ),
        DiningFeedItem(
            id = 3,
            title = "Es Kopi Susu Gula Aren",
            category = "Teman Santai",
            readTime = "2 mnt baca",
            summary = "Racikan espresso bold dengan susu creamy dan sirup aren karamel wangi ala kedai kopi favorit tanpa perlu antre.",
            steps = listOf(
                "Tuang 20 ml gula aren cair ke dasar gelas berisi es batu.",
                "Tambahkan 120 ml susu full cream dingin secara perlahan.",
                "Tutup dengan double shot espresso agar muncul motif marmer."
            ),
            imageRes = R.drawable.img_feed_kopi_1797905780677
        ),
        DiningFeedItem(
            id = 4,
            title = "Tips Posisi HP Saat Makan",
            category = "Panduan Gestur",
            readTime = "2 mnt baca",
            summary = "Sandarkan HP sedikit miring 15–25° di sebelah mangkuk agar kamera depan menangkap kibasan tangan dari samping dengan akurat.",
            steps = listOf(
                "Aktifkan pola Kiri / Kanan supaya gerak sendok tidak memicu scroll.",
                "Jaga jarak tangan sekitar 25–45 cm dari lensa kamera depan.",
                "Atur jeda anti-double sekitar 0,9 detik agar terasa natural."
            ),
            imageRes = R.drawable.img_hero_dining_1797905779666
        ),
        DiningFeedItem(
            id = 5,
            title = "Ramen Pedas Minyak Bawang",
            category = "Variasi Cepat",
            readTime = "3 mnt baca",
            summary = "Tambahkan chili oil rumahan dan daun bawang iris tipis untuk sensasi hangat pedas yang nagih di malam hujan.",
            steps = listOf(
                "Panaskan minyak netral bersama irisan bawang putih sampai keemasan.",
                "Siramkan ke bubuk cabai kasar dan sejumput garam.",
                "Teteskan sesuai selera di atas mangkuk ramen hangatmu."
            ),
            imageRes = R.drawable.img_feed_ramen_1797905779593
        ),
        DiningFeedItem(
            id = 6,
            title = "Nasi Goreng Sambal Matah",
            category = "Fusion Bali",
            readTime = "4 mnt baca",
            summary = "Perpaduan gurih nasi goreng minimalis dengan segarnya serai, daun jeruk, cabai rawit, dan perasan jeruk nipis.",
            steps = listOf(
                "Iris tipis bawang merah, serai bagian putih, dan daun jeruk.",
                "Siram dengan sedikit minyak kelapa panas dan peras jeruk nipis.",
                "Sajikan segar di samping nasi goreng hangat."
            ),
            imageRes = R.drawable.img_feed_nasigoreng_1797905782156
        )
    )
}
