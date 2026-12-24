package com.example.data.db

import com.example.data.model.TrackCategory

/**
 * Katalog awal metadata sholawat, qasidah, hadroh, dan lagu Islami lintas 9 kategori.
 * Catatan: tidak ada file MP3 palsu yang dibundel. Setiap item katalog memiliki audioUri = null
 * hingga pengguna menautkan atau mengimpor file MP3 asli dari penyimpanan perangkat via SAF.
 */
object InitialCatalog {
    const val TARGET_CATALOG_SIZE = 180

    fun createSeedTracks(): List<TrackEntity> {
        val now = System.currentTimeMillis()
        var offset = 0L
        fun track(
            title: String,
            artist: String,
            album: String,
            category: TrackCategory,
            durationSec: Int,
            fileName: String,
            coverKey: String = category.defaultCoverKey,
            isPopular: Boolean = false,
            lyrics: String? = null
        ): TrackEntity {
            offset += 1000L
            return TrackEntity(
                title = title,
                artist = artist,
                album = album,
                category = category.name,
                durationMs = durationSec * 1000L,
                fileName = fileName,
                audioUri = null,
                coverUri = coverKey,
                lyrics = lyrics,
                isFavorite = false,
                isPopular = isPopular,
                dateAdded = now - offset
            )
        }

        return listOf(
            // Sholawat Nabi
            track(
                title = "Sholawat Badar",
                artist = "Majelis Shalawat Nusantara",
                album = "Untaian Rindu Nabawi",
                category = TrackCategory.SHOLAWAT_NABI,
                durationSec = 264,
                fileName = "sholawat_badar.mp3",
                isPopular = true,
                lyrics = """
                    Sholaatullaah salaamullaah
                    'Alaa Thooha rosuulillaah
                    Sholaatullaah salaamullaah
                    'Alaa Yaasiin habiibillaah

                    Tawassalnaa bibismillaah
                    Wabil haadi rosuulillaah
                    Wakulli mujaahidin lillaah
                    Bi ahlil badri yaa Allaah

                    Ilaahii sallimil ummah
                    Minal aafaati wanniqmah
                    Wamin hammin wamin ghummah
                    Bi ahlil badri yaa Allaah
                """.trimIndent()
            ),
            track(
                title = "Thola'al Badru 'Alaina",
                artist = "Ensemble Al-Madinah",
                album = "Untaian Rindu Nabawi",
                category = TrackCategory.SHOLAWAT_NABI,
                durationSec = 248,
                fileName = "tholaal_badru_alaina.mp3",
                isPopular = true,
                lyrics = """
                    Thola'al badru 'alainaa
                    Min tsaniyyaatil wadaa'
                    Wajabasy syukru 'alainaa
                    Maa da'aa lillaahi daa'

                    Ayyuhal mab'uutsu fiinaa
                    Ji'ta bil amril muthoo'
                    Ji'ta syarroftal madiinah
                    Marhaban yaa khoiro daa'
                """.trimIndent()
            ),
            track(
                title = "Ya Nabi Salam 'Alaika",
                artist = "Majelis Shalawat Nusantara",
                album = "Mahallul Qiyam",
                category = TrackCategory.SHOLAWAT_NABI,
                durationSec = 312,
                fileName = "ya_nabi_salam_alaika.mp3",
                isPopular = true,
                lyrics = """
                    Yaa nabii salaam 'alaika
                    Yaa rosuul salaam 'alaika
                    Yaa habiib salaam 'alaika
                    Sholawaatullaah 'alaika

                    Asyroqol badru 'alainaa
                    Fakhtafat minhul buduuru
                    Mitsla husnika maa ro-ainaa
                    Qotthu yaa wajhas suruuri
                """.trimIndent()
            ),
            track(
                title = "Sholawat Nariyah",
                artist = "Grup Munajat Hati",
                album = "Mahallul Qiyam",
                category = TrackCategory.SHOLAWAT_NABI,
                durationSec = 285,
                fileName = "sholawat_nariyah.mp3",
                lyrics = """
                    Allaahumma sholli sholaatan kaamilatan
                    Wasallim salaaman taamman
                    'Alaa sayyidinaa Muhammadinilladzii
                    Tanhallu bihil 'uqodu
                    Watanfariju bihil kurobu
                    Watuqdhoo bihil hawaa-iju
                    Watunaalu bihir roghoo-ibu
                    Wahusnul khowaatimi
                    Wayustasqol ghomaamu biwajhihil kariim
                """.trimIndent()
            ),

            // Sholawat Merdu
            track(
                title = "Assalamu'alaik (Zainal Anbiya)",
                artist = "Qori & Vokal Syahdu",
                album = "Syahdu Malam Ramadhan",
                category = TrackCategory.SHOLAWAT_MERDU,
                durationSec = 276,
                fileName = "assalamualaik_zainal_anbiya.mp3",
                isPopular = true,
                lyrics = """
                    Assalaamu 'alaik zainal anbiyaa'
                    Assalaamu 'alaik atqol atqiyaa'
                    Assalaamu 'alaik ashfal ashfiyaa'
                    Assalaamu 'alaik azkal azkiyaa'
                """.trimIndent()
            ),
            track(
                title = "Rohman Ya Rohman",
                artist = "Suara Qolbu",
                album = "Syahdu Malam Ramadhan",
                category = TrackCategory.SHOLAWAT_MERDU,
                durationSec = 259,
                fileName = "rohman_ya_rohman.mp3",
                isPopular = true,
                lyrics = """
                    Rohmaan yaa rohmaan
                    Saa'idnii yaa rohmaan
                    Isyroh shodrii qur-aan
                    Imla' qolbii qur-aan
                    Washlih hayaatii qur-aan
                """.trimIndent()
            ),
            track(
                title = "Sholawat Jibril (Sallallahu Ala Muhammad)",
                artist = "Qori & Vokal Syahdu",
                album = "Dzikir & Penenang Jiwa",
                category = TrackCategory.SHOLAWAT_MERDU,
                durationSec = 215,
                fileName = "sholawat_jibril.mp3",
                isPopular = true,
                lyrics = """
                    Shollallaahu 'alaa Muhammad
                    Shollallaahu 'alaihi wasallam
                    (Ulangi dengan penuh kekhusyukan)
                """.trimIndent()
            ),

            // Qasidah
            track(
                title = "Qasidah Burdah (Mawla Ya Sholli)",
                artist = "Jami'iyah Al-Burdah",
                album = "Mutiara Qasidah Klasik",
                category = TrackCategory.QASIDAH,
                durationSec = 342,
                fileName = "qasidah_burdah.mp3",
                isPopular = true,
                lyrics = """
                    Mawlaa ya sholli wasallim daa-iman abadaa
                    'Alaa habiibika khoiril kholqi kullihimi

                    Muhammadun sayyidul kawnaini wats-tsaqolaini
                    Wal fariiqoini min 'urbin wamin 'ajami
                """.trimIndent()
            ),
            track(
                title = "Ya Imamarrusli",
                artist = "Jami'iyah Al-Burdah",
                album = "Mutiara Qasidah Klasik",
                category = TrackCategory.QASIDAH,
                durationSec = 294,
                fileName = "ya_imamarrusli.mp3",
                lyrics = """
                    Yaa imaamarrusli yaa sanadii
                    Anta baabullaahi mu'tamadii
                    Fabidunyaaya wa aakhirotii
                    Yaa rosuulallaahi khudz biyadii
                """.trimIndent()
            ),
            track(
                title = "Qomarun Sidnan Nabi",
                artist = "Majelis Nurul Musthofa",
                album = "Cahaya Purnama Madinah",
                category = TrackCategory.QASIDAH,
                durationSec = 238,
                fileName = "qomarun.mp3",
                isPopular = true,
                lyrics = """
                    Qomarun, qomarun, qomarun sindan nabii qomarun
                    Wajamiil, wajamiil, wajamiil sidnan nabii wajamiil
                """.trimIndent()
            ),

            // Hadroh
            track(
                title = "Ya Asyiqol Musthofa",
                artist = "Hadroh Al-Banjari",
                album = "Gema Rebana Pesantren",
                category = TrackCategory.HADROH,
                durationSec = 290,
                fileName = "ya_asyiqol_musthofa.mp3",
                isPopular = true,
                lyrics = """
                    Yaa 'aasyiqol musthofaa absyir binailil munaa
                    Qod rooqo ka'sush shofaa wathooba wafdul hanaa
                """.trimIndent()
            ),
            track(
                title = "Sholatullahima Lahat Kawakib",
                artist = "Hadroh Al-Banjari",
                album = "Gema Rebana Pesantren",
                category = TrackCategory.HADROH,
                durationSec = 318,
                fileName = "sholatullahima_lahat.mp3",
                lyrics = """
                    Sholaatullaahi maa laahat kawaakib
                    'Alaa ahmad khoiri man rokiban najaa-ib
                """.trimIndent()
            ),
            track(
                title = "Busyro Lana",
                artist = "Majelis Rebana Az-Zahra",
                album = "Gema Rebana Pesantren",
                category = TrackCategory.HADROH,
                durationSec = 245,
                fileName = "busyro_lana.mp3",
                lyrics = """
                    Busyro lanaa nilnal munaa
                    Zaalal 'anaa wafal hanaa
                    Waddahru anjaza wa'dahu
                    Wal bisyru adh-haa mu'lanaa
                """.trimIndent()
            ),

            // Sholawat Jawa
            track(
                title = "Tombo Ati",
                artist = "Gamelan Religi Wali",
                album = "Pitutur Luhur Jawa",
                category = TrackCategory.SHOLAWAT_JAWA,
                durationSec = 282,
                fileName = "tombo_ati.mp3",
                isPopular = true,
                lyrics = """
                    Tombo ati iku limo perkarane
                    Kaping pisan moco Qur'an lan maknane
                    Kaping pindo sholat wengi lakonono
                    Kaping telu wong kang sholeh kumpulono
                    Kaping papat kudu weteng ingkang luwe
                    Kaping limo dzikir wengi ingkang suwe
                """.trimIndent()
            ),
            track(
                title = "Lir-Ilir (Sholawat Wali)",
                artist = "Gamelan Religi Wali",
                album = "Pitutur Luhur Jawa",
                category = TrackCategory.SHOLAWAT_JAWA,
                durationSec = 266,
                fileName = "lir_ilir.mp3",
                lyrics = """
                    Lir-ilir, lir-ilir tandure wong sumilir
                    Tak ijo royo-royo tak sengguh penganten anyar
                    Cah angon, cah angon penekno blimbing kuwi
                    Lunyu-lunyu penekno kanggo mbasuh dodotiro
                """.trimIndent()
            ),
            track(
                title = "Padang Bulan",
                artist = "Hadroh Langitan",
                album = "Pitutur Luhur Jawa",
                category = TrackCategory.SHOLAWAT_JAWA,
                durationSec = 274,
                fileName = "padang_bulan.mp3",
                lyrics = """
                    Allohumma sholli wa sallim 'alaa
                    Sayyidinaa wa maulaanaa Muhammadin
                    Padang bulan padange koyo rino
                    Rembulane sing ngawe-awe
                """.trimIndent()
            ),

            // Sholawat Sunda
            track(
                title = "Pepeling Pasundan",
                artist = "Seni Religi Priangan",
                album = "Harmoni Sholawat Sunda",
                category = TrackCategory.SHOLAWAT_SUNDA,
                durationSec = 268,
                fileName = "pepeling_pasundan.mp3",
                lyrics = """
                    Hayu urang ngalaksanakeun ibadah
                    Ngarah hirup pinuh ku barokah
                    Sholawat ka Kangjeng Nabi Muhammad
                    Mugi kenging syafaat dunya akherat
                """.trimIndent()
            ),
            track(
                title = "Nadhom Sunda Sholawat Nabi",
                artist = "Pesantren Priangan",
                album = "Harmoni Sholawat Sunda",
                category = TrackCategory.SHOLAWAT_SUNDA,
                durationSec = 240,
                fileName = "nadhom_sunda.mp3",
                lyrics = """
                    Abdi ngawitan macakeun sholawat
                    Ka Nabi pilihan nu mawa rahmat
                    Mugi Gusti maparinan hidayah
                    Tiasa taat sarta istiqomah
                """.trimIndent()
            ),
            track(
                title = "Eling-Eling Umat (Sunda)",
                artist = "Seni Religi Priangan",
                album = "Harmoni Sholawat Sunda",
                category = TrackCategory.SHOLAWAT_SUNDA,
                durationSec = 252,
                fileName = "eling_eling_umat.mp3"
            ),

            // Sholawat Modern
            track(
                title = "Hasbi Rabbi (Acoustic)",
                artist = "Nusantara Acoustic Ensemble",
                album = "Refleksi Modern",
                category = TrackCategory.SHOLAWAT_MODERN,
                durationSec = 244,
                fileName = "hasbi_rabbi_acoustic.mp3",
                lyrics = """
                    Hasbi robbi jallallaah
                    Maa fii qolbii ghairullaah
                    Nuur Muhammad shollallaah
                    Laa ilaaha illallaah
                """.trimIndent()
            ),
            track(
                title = "Man Ana (Modern Arrangement)",
                artist = "Vokal Harmoni",
                album = "Refleksi Modern",
                category = TrackCategory.SHOLAWAT_MODERN,
                durationSec = 232,
                fileName = "man_ana_modern.mp3",
                lyrics = """
                    Man ana man ana man ana laulaakum
                    Kaifa maa hubbukum kaifa maa ahwaakum
                """.trimIndent()
            ),
            track(
                title = "Deen Assalam (Strings)",
                artist = "Nusantara Acoustic Ensemble",
                album = "Refleksi Modern",
                category = TrackCategory.SHOLAWAT_MODERN,
                durationSec = 228,
                fileName = "deen_assalam.mp3"
            ),

            // Sholawat Tradisional
            track(
                title = "Sholawat Tibbil Qulub",
                artist = "Grup Klasik Pesantren",
                album = "Khazanah Tradisional",
                category = TrackCategory.SHOLAWAT_TRADISIONAL,
                durationSec = 258,
                fileName = "tibbil_qulub.mp3",
                lyrics = """
                    Allaahumma sholli 'alaa sayyidinaa Muhammadin
                    Thibbil quluubi wadawaa-ihaa
                    Wa 'aafiyatil abdaani wasyifaa-ihaa
                    Wa nuuril abshoori wadhiyaa-ihaa
                    Wa 'alaa aalihi washohbihi wasallim
                """.trimIndent()
            ),
            track(
                title = "Sholawat Munjiyat",
                artist = "Grup Klasik Pesantren",
                album = "Khazanah Tradisional",
                category = TrackCategory.SHOLAWAT_TRADISIONAL,
                durationSec = 270,
                fileName = "sholawat_munjiyat.mp3"
            ),
            track(
                title = "Marhaban Ya Nurul Aini",
                artist = "Majelis Maulid Klasik",
                album = "Khazanah Tradisional",
                category = TrackCategory.SHOLAWAT_TRADISIONAL,
                durationSec = 296,
                fileName = "marhaban_ya_nurul_aini.mp3"
            ),

            // Lagu Islami
            track(
                title = "Syukur & Dzikir Pagi",
                artist = "Harmoni Iman",
                album = "Cahaya Kehidupan",
                category = TrackCategory.LAGU_ISLAMI,
                durationSec = 236,
                fileName = "syukur_dzikir_pagi.mp3",
                lyrics = """
                    Subhaanallaah walhamdulillaah
                    Wa laa ilaaha illallaah
                    Allaahu Akbar, wa laa haula
                    Wa laa quwwata illaa billaah
                """.trimIndent()
            ),
            track(
                title = "Doa Untuk Negeri",
                artist = "Harmoni Iman",
                album = "Cahaya Kehidupan",
                category = TrackCategory.LAGU_ISLAMI,
                durationSec = 254,
                fileName = "doa_untuk_negeri.mp3"
            )
        )
    }

    fun createSeedPlaylists(): List<Pair<PlaylistEntity, List<String>>> {
        return listOf(
            PlaylistEntity(
                name = "Sholawat Pengantar Tidur",
                description = "Alunan sholawat merdu untuk ketenangan malam",
                coverKey = "cover_qasidah",
                isFeatured = true
            ) to listOf("Assalamu'alaik (Zainal Anbiya)", "Rohman Ya Rohman", "Sholawat Jibril (Sallallahu Ala Muhammad)", "Sholawat Tibbil Qulub"),
            PlaylistEntity(
                name = "Gema Hadroh Majelis",
                description = "Kompilasi rebana dan qasidah penuh semangat",
                coverKey = "cover_hadroh",
                isFeatured = true
            ) to listOf("Ya Asyiqol Musthofa", "Sholatullahima Lahat Kawakib", "Busyro Lana", "Qomarun Sidnan Nabi"),
            PlaylistEntity(
                name = "Sholawat Nusantara",
                description = "Nuansa Jawa, Sunda, dan tradisi pesantren",
                coverKey = "cover_nabi",
                isFeatured = true
            ) to listOf("Tombo Ati", "Lir-Ilir (Sholawat Wali)", "Padang Bulan", "Pepeling Pasundan")
        )
    }
}
