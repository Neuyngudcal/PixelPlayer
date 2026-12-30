package com.theveloper.pixelplay.data.genre

/**
 * The genre groups shown as cards, with the spellings and subgenres that belong to each one.
 *
 * Every spelling is compared through [genreKey], so case, accents, spaces and hyphens do not
 * matter: "Hip-Hop", "hip hop" and "HIPHOP" are the same entry. A name listed in two groups
 * belongs to both.
 *
 * The subgenre lists are adapted from the genre tree of beets
 * (https://github.com/beetbox/beets, beetsplug/lastgenre/genres-tree.yaml).
 * Copyright (c) 2010-2016 Adrian Sampson. Used under the MIT License:
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software
 * and associated documentation files (the "Software"), to deal in the Software without
 * restriction, including without limitation the rights to use, copy, modify, merge, publish,
 * distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the
 * Software is furnished to do so, subject to the following conditions: The above copyright notice
 * and this permission notice shall be included in all copies or substantial portions of the
 * Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED.
 */
internal object GenreCatalog {

    const val POP = "pop"
    const val ROCK = "rock"
    const val FOLK = "folk"
    const val WORLD = "world"
    const val COUNTRY = "country"

    /**
     * @param core other names of the group itself. They never become a subgenre filter.
     * @param weak broad labels (a country, a region). They count only when the tag says nothing
     * more precise, so "Asian Music, K-Pop" is K-Pop and not also World.
     * @param subgenres one per line, as `Name` or `Name = other spelling, other spelling`.
     */
    class Group(
        val id: String,
        val name: String,
        val core: String,
        val weak: String = "",
        val subgenres: String = ""
    )

    val groups: List<Group> = listOf(
        Group(
            id = POP,
            name = "Pop",
            core = "pop, pop music, musica pop, top 40, ポップ, ポップス, 팝, 流行, 流行音乐, 流行音樂, nhac pop",
            subgenres = """
                Adult Contemporary
                Art Pop
                Baroque Pop = chamber pop
                Bedroom Pop
                Britpop = brit pop
                Bubblegum Pop
                Chanson = chanson francaise, variete francaise, variete
                Dance Pop
                Dream Pop
                Electropop = electro pop
                Europop = euro pop
                Hyperpop
                Indie Pop
                Latin Pop = pop latino, latin/pop, pop/latin
                OPM = pinoy pop
                Pop Punk
                Pop Rap
                Pop Rock
                Power Pop
                Schlager
                Soft Rock
                Synth-Pop = synth pop
                T-Pop = thai pop
                Teen Pop
            """
        ),
        Group(
            id = "kpop",
            name = "K-Pop",
            core = "k-pop, korean pop, k팝, 케이팝, nhac han",
            weak = "korean, korean music, korea, han quoc, nhac han quoc, 한국음악",
            subgenres = """
                K-Hip Hop = korean hip hop, k-rap
                K-Indie = korean indie
                K-R&B = korean r&b
                Trot = 트로트
            """
        ),
        Group(
            id = "jpop",
            name = "J-Pop",
            core = "j-pop, japanese pop, jポップ, 邦楽, nhac nhat",
            weak = "japanese, japanese music, japan, nhat ban, nhac nhat ban",
            subgenres = """
                City Pop = シティポップ
                Enka = 演歌
                J-Rock = japanese rock
                Kayokyoku
                Shibuya-Kei
                Visual Kei
                Vocaloid = ボーカロイド
            """
        ),
        Group(
            id = "cpop",
            name = "C-Pop",
            core = "c-pop, chinese pop, 华语流行, 華語流行, nhac hoa",
            weak = "chinese, chinese music, china, hoa ngu, nhac hoa ngu, trung quoc, nhac trung quoc, 华语, 華語, 国语, 國語",
            subgenres = """
                Cantopop = canto-pop, 粤语, 粤語, 粤语流行
                Mandopop = mando-pop
                Taiwanese Pop = 台语
            """
        ),
        Group(
            id = "vpop",
            name = "V-Pop",
            core = "v-pop, viet pop, vietnamese pop, vietpop, nhac tre, nhac tre viet nam, pop viet, pop viet nam",
            weak = "viet nam, vietnam, vietnamese, vietnamese music, nhac viet, nhac viet nam",
            subgenres = """
                Ballad Việt = ballad viet nam
                Indie Việt = viet indie, vietnamese indie, indie viet nam
            """
        ),
        Group(
            id = "trutinh",
            name = "Trữ tình & Bolero",
            core = "tru tinh, nhac tru tinh, nhac vang, nhac bolero, bolero viet, bolero viet nam, nhac que huong, nhac tien chien",
            subgenres = ""
        ),
        Group(
            id = "danca",
            name = "Dân ca & Cải lương",
            core = "dan ca, nhac dan ca, cai luong, dan ca viet nam, vong co",
            subgenres = """
                Ca trù
                Chèo = hat cheo
                Hát xẩm = xam
                Quan họ = dan ca quan ho
            """
        ),
        Group(
            id = "nhacdo",
            name = "Nhạc đỏ",
            core = "nhac do, nhac cach mang, cach mang"
        ),
        Group(
            id = ROCK,
            name = "Rock",
            core = "rock, rock music, ロック, 록, 摇滚, 搖滾, 摇滚乐, 搖滾樂",
            subgenres = """
                Acid Rock
                Alternative Rock = alt rock, alt-rock
                Art Rock
                Blues Rock
                Christian Rock
                Classic Rock
                Country Rock
                Electronic Rock = electro rock
                Experimental Rock
                Folk Rock
                Garage Rock
                Glam Rock
                Gothic Rock = goth rock, goth, gothic
                Grunge = post-grunge
                Hard Rock
                Indie Rock
                Jazz Rock
                Krautrock
                Latin Rock
                Math Rock
                New Wave = neue deutsche welle, ndw
                Noise Rock
                Pop Rock
                Post-Rock
                Progressive Rock = prog rock, prog, progressive
                Psychedelic Rock = psychedelic, neo-psychedelia, psych rock
                Rock and Roll = rock & roll, rock n roll, rock 'n' roll, rock n' roll
                Rockabilly = psychobilly
                Shoegaze = shoegazing
                Soft Rock
                Southern Rock
                Space Rock
                Stoner Rock
                Surf Rock = surf
            """
        ),
        Group(
            id = "metal",
            name = "Metal",
            core = "metal, heavy metal, metal music, メタル, ヘヴィメタル, 메탈, 헤비메탈, 金属, 金屬, 重金属, 重金屬",
            subgenres = """
                Alternative Metal
                Black Metal = viking metal, blackgaze
                Death Metal = melodic death metal, technical death metal, brutal death metal, progressive death metal
                Deathcore
                Djent
                Doom Metal = funeral doom
                Folk Metal = celtic metal, pagan metal
                Glam Metal = hair metal
                Gothic Metal
                Grindcore = goregrind
                Groove Metal
                Industrial Metal
                Mathcore
                Metalcore
                Neoclassical Metal
                Nu Metal
                Post-Metal
                Power Metal
                Progressive Metal
                Rap Metal
                Sludge Metal = sludge
                Speed Metal
                Stoner Metal
                Symphonic Metal
                Thrash Metal = thrash
            """
        ),
        Group(
            id = "punk",
            name = "Punk",
            core = "punk, punk rock, punk music, パンク, パンクロック, 펑크 록, 朋克",
            subgenres = """
                Anarcho-Punk
                Celtic Punk
                Crust Punk
                Emo = emo pop, emocore
                Folk Punk
                Garage Punk
                Hardcore Punk = melodic hardcore
                Oi!
                Pop Punk
                Post-Hardcore
                Post-Punk = post-punk revival
                Screamo
                Skate Punk
                Ska Punk = ska-core
                Street Punk
            """
        ),
        Group(
            id = "alternative",
            name = "Alternative & Indie",
            core = "alternative, alternative & indie, indie, indie music, alternative music, alternativo, alternativa, alternatif, alternativ, インディーズ, インディー, 인디, 独立音乐, 獨立音樂, 另类, 另類",
            subgenres = """
                Alternative Dance
                Alternative Rock = alt rock, alt-rock
                Dream Pop
                Indie Folk
                Indie Pop
                Indie Rock
                Noise Pop
                Shoegaze = shoegazing
                Slowcore = sadcore
                Twee Pop
            """
        ),
        Group(
            id = "electronic",
            name = "Dance & Electronic",
            core = "electronic, electronica, electronic music, electronic dance music, electro, dance, dance music, dance & electronic, edm, club, club dance, " +
                "electronique, musique electronique, elektronisch, elektronische musik, elektro, eletronica, musica eletronica, musica electronica, elettronica, " +
                "エレクトロニック, エレクトロ, 電子音楽, 일렉트로닉, 전자음악, 电子, 电子音乐, 電子音樂, 电音, nhac dien tu, nhac edm, nhac san",
            subgenres = """
                Acid House = acid
                Alternative Dance
                Bass Music = bass
                Bassline
                Big Beat
                Bounce
                Breakbeat = breaks, big breaks, breakcore
                Chillwave
                Chiptune = bitpop, 8-bit, 8bit
                Complextro
                Dance Pop
                Dance-Punk
                Deep House
                Downtempo = chillout, chill out
                Drum and Bass = drum & bass, drum n bass, drum 'n' bass, d&b, dnb, d'n'b, liquid funk, neurofunk
                Dubstep = brostep, riddim
                Electro House
                Electroclash
                Electronic Rock = electro rock
                Electropop = electro pop
                Eurodance = euro dance, euro house, eurobeat
                Folktronica
                French House
                Future Bass
                Future House
                Gabber = speedcore, terrorcore
                Glitch
                Glitch Hop
                Happy Hardcore
                Hardcore
                Hardstyle = jumpstyle
                Hi-NRG
                House = house music
                IDM = intelligent dance music
                Indietronica = indie electronic
                Industrial = ebm, electro-industrial, aggrotech
                Juke = footwork
                Jungle
                Kawaii Future Bass = kawaii bass
                Melbourne Bounce
                Midtempo Bass
                Minimal Techno = minimal
                Moombahton
                Nightcore
                Nu Jazz
                Progressive House
                Psytrance = psy-trance, goa trance, goa
                Slap House
                Synthwave = retrowave, outrun
                Tech House
                Techno
                Trance = vocal trance, uplifting trance
                Trap EDM
                Trip Hop
                Tropical House
                UK Garage = garage, 2-step, speed garage
                UK Hardcore
                Vaporwave
                Vinahouse = nhac vinahouse
                Witch House
            """
        ),
        Group(
            id = "hiphop",
            name = "Hip Hop",
            core = "hip hop, rap, rap/hip hop, hip-hop/rap, hip hop & rap, hip hop music, rap music, urban, ヒップホップ, ラップ, 힙합, 랩, 랩/힙합, 嘻哈, 说唱, 說唱, nhac rap",
            subgenres = """
                Alternative Hip Hop = alternative rap
                Boom Bap
                Chillhop = lo-fi hip hop
                Christian Hip Hop = christian rap
                Cloud Rap
                Conscious Hip Hop
                Crunk
                Drill = uk drill
                East Coast Hip Hop
                Emo Rap
                G-Funk
                Gangsta Rap = gangsta
                Grime
                Hardcore Hip Hop
                Horrorcore
                Instrumental Hip Hop
                Jazz Rap
                Mumble Rap
                Old School Hip Hop
                Phonk = drift phonk
                Pop Rap
                Rap Rock = rapcore
                Rap Việt = rap viet nam, viet rap, vietnamese hip hop, vietnamese rap, hip hop viet, hip hop viet nam
                Southern Hip Hop
                Trap
                Trap Latino = latin trap
                Underground Hip Hop
                West Coast Hip Hop
            """
        ),
        Group(
            id = "rnb",
            name = "R&B/Soul",
            core = "r&b, rnb, r'n'b, r n b, soul, r&b/soul, rhythm and blues, rhythm & blues, contemporary r&b, r&b contemporary, soul music, ソウル, 소울, r&b/소울, 灵魂乐, 靈魂樂, 節奏藍調, 节奏布鲁斯",
            subgenres = """
                Alternative R&B = pbr&b
                Blue-Eyed Soul
                Motown
                Neo Soul
                New Jack Swing
                Northern Soul
                Quiet Storm = slow jam
                Southern Soul
            """
        ),
        Group(
            id = "funk",
            name = "Funk & Disco",
            core = "funk, disco, funk & disco, disco/funk, funk music, disco music, ファンク, ディスコ, 디스코, 放克, 迪斯科, nhac disco",
            subgenres = """
                Boogie
                Euro Disco = eurodisco
                Go-Go
                Italo Disco = italo
                Jazz-Funk
                Nu Disco
                P-Funk
                Post-Disco
                Space Disco = cosmic disco
            """
        ),
        Group(
            id = "jazz",
            name = "Jazz",
            core = "jazz, jazz music, ジャズ, 재즈, 爵士, 爵士乐, 爵士樂, nhac jazz",
            subgenres = """
                Acid Jazz
                Avant-Garde Jazz
                Bebop = hard bop, post-bop, bop
                Big Band
                Bossa Nova = bossa, bossanova, ボサノバ
                Cool Jazz
                Dixieland
                Free Jazz
                Gypsy Jazz
                Jazz Fusion = fusion
                Jazz Rock
                Jazz-Funk
                Latin Jazz
                Nu Jazz
                Ragtime
                Smooth Jazz
                Soul Jazz
                Swing = electro swing
                Vocal Jazz
            """
        ),
        Group(
            id = "blues",
            name = "Blues",
            core = "blues, blues music, ブルース, 블루스, 蓝调, 藍調",
            subgenres = """
                Acoustic Blues
                Blues Rock
                Chicago Blues
                Country Blues
                Delta Blues
                Electric Blues
                Jump Blues
                Soul Blues
                Texas Blues
            """
        ),
        Group(
            id = "classical",
            name = "Classical",
            core = "classical, classical music, clasica, musica clasica, classica, musica classica, classique, musique classique, klassik, klassische musik, " +
                "クラシック, 클래식, 古典, 古典音乐, 古典音樂, nhac co dien, co dien, giao huong, nhac giao huong",
            subgenres = """
                Baroque = baroque music
                Chamber Music = string quartet
                Choral = choir, chorus
                Contemporary Classical
                Medieval
                Minimalism
                Neoclassical = neo-classical, modern classical
                Opera
                Orchestral = orchestra, symphony, symphonic
                Piano = solo piano
                Renaissance
                Romantic Classical
            """
        ),
        Group(
            id = COUNTRY,
            name = "Country",
            core = "country, country music, カントリー, 컨트리, 乡村, 乡村音乐, 鄉村音樂",
            subgenres = """
                Alternative Country = alt-country
                Americana
                Bluegrass
                Contemporary Country
                Country Pop
                Country Rap
                Country Rock
                Honky Tonk
                Outlaw Country
                Traditional Country
                Western Swing
                Zydeco = cajun
            """
        ),
        Group(
            id = FOLK,
            name = "Folk & Acoustic",
            core = "folk, folk & acoustic, folk/acoustic, folk music, acoustic, acoustic music, フォーク, 포크, 民谣, 民謠, volksmusik, folclore, folklore, nhac acoustic",
            subgenres = """
                Celtic = irish, celtic music
                Contemporary Folk
                Folk Pop
                Folk Punk
                Folk Rock
                Freak Folk
                Indie Folk
                Neofolk = dark folk
                Singer-Songwriter = singer/songwriter, singer & songwriter, cantautori, cantautore, cantautor
            """
        ),
        Group(
            id = "reggae",
            name = "Reggae",
            core = "reggae, reggae music, reggae/dancehall, レゲエ, 레게",
            subgenres = """
                Dancehall = ragga
                Dub
                Lovers Rock
                Rocksteady
                Roots Reggae
                Ska
                Ska Punk = ska-core
            """
        ),
        Group(
            id = "latin",
            name = "Latin",
            core = "latin, latino, latina, latin music, musica latina, urbano latino, latin urban",
            subgenres = """
                Bachata
                Balada = balada romantica
                Banda
                Bossa Nova = bossa, bossanova, ボサノバ
                Brazilian = musica brasileira, brasil, brazil
                Corridos = corrido, corridos tumbados
                Cumbia
                Flamenco
                Forró = piseiro
                Funk Carioca = baile funk, funk brasileiro, brega funk
                Latin Jazz
                Latin Pop = pop latino, latin/pop, pop/latin
                Latin Rock = rock en espanol
                Mambo
                Mariachi
                Merengue
                MPB = musica popular brasileira
                Norteño
                Pagode
                Ranchera
                Reggaeton = dembow
                Regional Mexicano = regional mexican, musica mexicana
                Rumba
                Salsa
                Samba
                Sertanejo = sertanejo universitario
                Son Cubano
                Tango
                Trap Latino = latin trap
                Música Tropical = tropical
                Vallenato
            """
        ),
        Group(
            id = "african",
            name = "Afrobeats & African",
            core = "african, african music, afro, afrobeats, afrobeat, afrobeats & african, afropop, afro-pop, musique africaine",
            subgenres = """
                Afro House
                Alté
                Amapiano
                Bongo Flava
                Gqom
                Highlife
                Kizomba
                Kuduro
                Kwaito
                Soukous
            """
        ),
        Group(
            id = WORLD,
            name = "World",
            core = "",
            weak = "world, world music, worldwide, world fusion, worldbeat, international, ethnic, traditional, global, regional, " +
                "asia, asian, asian music, european music, musica del mundo, musique du monde, weltmusik, musica do mundo, musica del mondo, 民族, 民族音乐",
            subgenres = """
                Arabic = arabic music, arabic pop, arab pop, middle eastern
                Bhangra
                Bollywood = filmi, indian pop, hindi
                Indian Classical = carnatic, hindustani
                Klezmer
                Polka
                Qawwali = ghazal
                Rai
                Turkish = turkish pop
            """
        ),
        Group(
            id = "usuk",
            name = "US-UK",
            core = "",
            weak = "us-uk, us uk, usuk, au my, nhac au my, us/uk, nhac us-uk, nhac us uk, nhac anh"
        ),
        Group(
            id = "soundtrack",
            name = "Soundtrack",
            core = "soundtrack, soundtracks, original soundtrack, ost, film soundtrack, film soundtracks, movie soundtrack, films/games, film, films, " +
                "movie, movies, movie tunes, stage & screen, tv & film, tv & movies, film/tv, サウンドトラック, サントラ, 사운드트랙, 影视原声, 原声, 原聲, " +
                "bande originale, colonna sonora, banda sonora, trilha sonora, filmmusik, nhac phim, nhac phim hoat hinh",
            subgenres = """
                Anime = anison, anime music, アニメ, アニソン, 애니메이션, 动漫, 動漫
                Film Score = film scores, score, scores, movie score, original score
                Game Music = video game music, vgm, game, games, video game, video games, game soundtrack, game soundtracks, ゲーム音楽, ゲーム, 游戏, 遊戲
                Musical = musicals, broadway, show tunes, showtunes, theatre music
                Trailer = trailer music, epic, epic music
                TV = television, tv soundtrack, tv soundtracks
            """
        ),
        Group(
            id = "ambient",
            name = "Ambient & New Age",
            core = "ambient, ambient music, new age, new age music, ambient & new age, ambient/new age, relaxation, meditation, meditation music, 新世纪, 瞑想, 명상, nhac thien, thien",
            subgenres = """
                Dark Ambient
                Drone
                Nature Sounds = nature
                Psybient
            """
        ),
        Group(
            id = "lofi",
            name = "Lo-fi",
            core = "lo-fi, lo fi, lofi beats, lo-fi beats, lofi music, nhac lofi"
        ),
        Group(
            id = "easylistening",
            name = "Easy Listening",
            core = "easy listening, lounge, lounge music, background music, elevator music, middle of the road"
        ),
        Group(
            id = "gospel",
            name = "Gospel & Christian",
            core = "gospel, christian, christian & gospel, gospel/christian, gospel & christian, christian music, ccm, contemporary christian, worship, praise, " +
                "praise & worship, religious, musica cristiana, thanh ca, nhac thanh ca, 福音",
            subgenres = """
                Christian Hip Hop = christian rap
                Christian Rock
            """
        ),
        Group(
            id = "children",
            name = "Children's",
            core = "children's, children, children's music, childrens, kids, kids music, nursery rhymes, lullaby, lullabies, infantil, musica infantil, enfants, " +
                "kindermusik, kinder, 童謡, こども, 동요, 儿歌, 兒歌, 儿童, thieu nhi, nhac thieu nhi"
        ),
        Group(
            id = "holiday",
            name = "Holiday",
            core = "holiday, holiday music, christmas, christmas music, xmas, navidad, natal, noel, natale, weihnachten, weihnachtsmusik, giang sinh, nhac giang sinh, nhac noel",
            subgenres = """
                Nhạc Tết = tet, nhac xuan
            """
        ),
        Group(
            id = "spokenword",
            name = "Spoken Word",
            core = "spoken word, spoken, speech, audiobook, audiobooks, audio book, podcast, podcasts, poetry, non-music, 有声书, sach noi, doc truyen, truyen audio"
        ),
        Group(
            id = "comedy",
            name = "Comedy",
            core = "comedy, humor, humour, comedy/spoken, stand-up comedy, stand-up, parody, comedia, comedie, hai, hai kich"
        )
    )

    /** Tags that say nothing about the music. Songs carrying only these count as having no genre. */
    const val PLACEHOLDERS =
        "unknown, unknown genre, <unknown>, undefined, undefined genre, other, others, none, null, nil, n/a, genre, no genre, not set, unset, untitled, " +
            "misc, miscellaneous, various, music, musica, musique, musik, audio, default, general, blank, empty, unclassified, uncategorized, uncategorised, " +
            "khac, the loai khac, chua ro, khong ro, khong xac dinh, chua xac dinh, chua phan loai, nhac, am nhac, その他, 기타, 其他, 未知, " +
            // Sounds that phones ship with.
            "ringtone, ringtones, alert tone, alert tones, alarm tone, notification, notification sound, nhac chuong"

    /**
     * Labels that name several genres at once. They count for each one, unless another label of
     * the same tag already settles it: "Pop/Rock; Pop" is Pop only.
     */
    val looseLabels: Map<String, List<String>> = mapOf(
        "Pop/Rock" to listOf(POP, ROCK),
        "Rock/Pop" to listOf(POP, ROCK),
        "Pop & Rock" to listOf(POP, ROCK),
        "Rock & Pop" to listOf(POP, ROCK),
        "Folk, World, & Country" to listOf(FOLK, WORLD, COUNTRY),
        "Folk, World & Country" to listOf(FOLK, WORLD, COUNTRY),
        "Folk World & Country" to listOf(FOLK, WORLD, COUNTRY)
    )

    /** ID3v1 genre numbers. Old MP3 files store the number instead of the name. */
    val id3v1: List<String> = (
        "Blues|Classic Rock|Country|Dance|Disco|Funk|Grunge|Hip-Hop|Jazz|Metal|New Age|Oldies|Other|Pop|R&B|Rap|Reggae|Rock|Techno|Industrial|" +
            "Alternative|Ska|Death Metal|Pranks|Soundtrack|Euro-Techno|Ambient|Trip-Hop|Vocal|Jazz-Funk|Fusion|Trance|Classical|Instrumental|Acid|" +
            "House|Game|Sound Clip|Gospel|Noise|Alternative Rock|Bass|Soul|Punk|Space|Meditative|Instrumental Pop|Instrumental Rock|Ethnic|Gothic|" +
            "Darkwave|Techno-Industrial|Electronic|Pop-Folk|Eurodance|Dream|Southern Rock|Comedy|Cult|Gangsta|Top 40|Christian Rap|Pop/Funk|Jungle|" +
            "Native American|Cabaret|New Wave|Psychedelic|Rave|Showtunes|Trailer|Lo-Fi|Tribal|Acid Punk|Acid Jazz|Polka|Retro|Musical|Rock & Roll|" +
            "Hard Rock|Folk|Folk-Rock|National Folk|Swing|Fast Fusion|Bebop|Latin|Revival|Celtic|Bluegrass|Avantgarde|Gothic Rock|Progressive Rock|" +
            "Psychedelic Rock|Symphonic Rock|Slow Rock|Big Band|Chorus|Easy Listening|Acoustic|Humour|Speech|Chanson|Opera|Chamber Music|Sonata|" +
            "Symphony|Booty Bass|Primus|Porn Groove|Satire|Slow Jam|Club|Tango|Samba|Folklore|Ballad|Power Ballad|Rhythmic Soul|Freestyle|Duet|" +
            "Punk Rock|Drum Solo|A Cappella|Euro-House|Dance Hall|Goa|Drum & Bass|Club-House|Hardcore|Terror|Indie|BritPop|Afro-Punk|Polsk Punk|Beat|" +
            "Christian Gangsta Rap|Heavy Metal|Black Metal|Crossover|Contemporary Christian|Christian Rock|Merengue|Salsa|Thrash Metal|Anime|JPop|" +
            "Synthpop|Abstract|Art Rock|Baroque|Bhangra|Big Beat|Breakbeat|Chillout|Downtempo|Dub|EBM|Eclectic|Electro|Electroclash|Emo|Experimental|" +
            "Garage|Global|IDM|Illbient|Industro-Goth|Jam Band|Krautrock|Leftfield|Lounge|Math Rock|New Romantic|Nu-Breakz|Post-Punk|Post-Rock|" +
            "Psytrance|Shoegaze|Space Rock|Trop Rock|World Music|Neoclassical|Audiobook|Audio Theatre|Neue Deutsche Welle|Podcast|Indie Rock|G-Funk|" +
            "Dubstep|Garage Rock|Psybient"
        ).split("|")

    /**
     * Words that decide the group of a tag nobody listed, when they are its last word
     * ("Swedish Death Metal") or its first one ("Rap Việt", "Rock argentino").
     */
    val headWords: Map<String, String> = mapOf(
        "metal" to "metal",
        "rock" to ROCK,
        "punk" to "punk",
        "pop" to POP,
        "house" to "electronic",
        "techno" to "electronic",
        "trance" to "electronic",
        "dubstep" to "electronic",
        "edm" to "electronic",
        "hardcore" to "electronic",
        "rap" to "hiphop",
        "hiphop" to "hiphop",
        "trap" to "hiphop",
        "drill" to "hiphop",
        "phonk" to "hiphop",
        "jazz" to "jazz",
        "blues" to "blues",
        "folk" to FOLK,
        "country" to COUNTRY,
        "reggae" to "reggae",
        "soul" to "rnb",
        "rnb" to "rnb",
        "randb" to "rnb",
        "funk" to "funk",
        "disco" to "funk",
        "soundtrack" to "soundtrack",
        "lofi" to "lofi"
    )
}
