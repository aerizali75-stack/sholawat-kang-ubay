package com.example.data.model

import com.example.R

enum class TrackCategory(
    val displayName: String,
    val shortLabel: String,
    val defaultCoverKey: String
) {
    SHOLAWAT_NABI("Sholawat Nabi", "Nabi", "cover_nabi"),
    SHOLAWAT_MERDU("Sholawat Merdu", "Merdu", "cover_qasidah"),
    QASIDAH("Qasidah", "Qasidah", "cover_qasidah"),
    HADROH("Hadroh", "Hadroh", "cover_hadroh"),
    SHOLAWAT_JAWA("Sholawat Jawa", "Jawa", "cover_hadroh"),
    SHOLAWAT_SUNDA("Sholawat Sunda", "Sunda", "cover_nabi"),
    SHOLAWAT_MODERN("Sholawat Modern", "Modern", "cover_qasidah"),
    SHOLAWAT_TRADISIONAL("Sholawat Tradisional", "Tradisional", "cover_hadroh"),
    LAGU_ISLAMI("Lagu Islami", "Islami", "cover_nabi");

    companion object {
        fun fromKey(value: String): TrackCategory {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.displayName.equals(value, ignoreCase = true)
            } ?: SHOLAWAT_NABI
        }

        fun detectFromText(rawText: String): TrackCategory {
            val lower = rawText.lowercase()
            return when {
                lower.contains("hadroh") || lower.contains("rebana") || lower.contains("banjari") -> HADROH
                lower.contains("qasidah") || lower.contains("kasidah") || lower.contains("burdah") -> QASIDAH
                lower.contains("jawa") || lower.contains("wali") || lower.contains("pejah") ||
                    lower.contains("tombo") || lower.contains("padang bulan") || lower.contains("sluku") ||
                    lower.contains("lir ilir") -> SHOLAWAT_JAWA
                lower.contains("sunda") || lower.contains("tawassul") || lower.contains("pasundan") -> SHOLAWAT_SUNDA
                lower.contains("modern") || lower.contains("acoustic") || lower.contains("akustik") ||
                    lower.contains("remix") -> SHOLAWAT_MODERN
                lower.contains("merdu") || lower.contains("syahdu") || lower.contains("pengantar tidur") -> SHOLAWAT_MERDU
                lower.contains("tradisional") || lower.contains("klasik") || lower.contains("pesantren") ||
                    lower.contains("marhaban") -> SHOLAWAT_TRADISIONAL
                lower.contains("islami") || lower.contains("nasyid") || lower.contains("religi") ||
                    lower.contains("ramadhan") || lower.contains("eid") -> LAGU_ISLAMI
                else -> SHOLAWAT_NABI
            }
        }

        fun drawableResForCoverKey(key: String?): Int {
            return when (key) {
                "cover_hadroh" -> R.drawable.img_cover_hadroh
                "cover_qasidah" -> R.drawable.img_cover_qasidah
                "hero_sholawat" -> R.drawable.img_hero_sholawat
                else -> R.drawable.img_cover_nabi
            }
        }
    }
}

enum class SortOrder(val label: String) {
    TITLE_ASC("Judul A - Z"),
    TITLE_DESC("Judul Z - A"),
    ARTIST_ASC("Artis / Grup"),
    DURATION_DESC("Durasi Terpanjang"),
    RECENT_ADDED("Terbaru Ditambahkan")
}

enum class PlaybackRepeatMode(val label: String) {
    OFF("Tidak Ulang"),
    ALL("Ulang Semua"),
    ONE("Ulang Satu")
}

enum class MainTab(val label: String) {
    BERANDA("Beranda"),
    KOLEKSI("Koleksi"),
    PLAYLIST("Playlist"),
    FAVORIT("Favorit"),
    PENGATURAN("Pengaturan")
}

data class AlbumSummary(
    val name: String,
    val artist: String,
    val category: String,
    val coverUri: String?,
    val trackCount: Int,
    val playableCount: Int
)
