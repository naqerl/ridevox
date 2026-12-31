package app.ridevox.assistant.voice

/**
 * Official TinyASR language packs from Hugging Face TelegramMessenger/TinyASR.
 * Gzip sizes and SHA-256 values are the published LFS hashes at revision
 * 0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239. Packs are downloaded on demand.
 */
data class TinyAsrPack(
    val id: String,
    val label: String,
    val languages: List<String>,
    val gzipBytes: Long,
    val gzipSha256: String,
) {
    val fileName: String get() = "$id.tzf.gz"
    val sizeSummary: String get() = "%.1f MB".format(gzipBytes / 1_000_000.0)
    val defaultLanguage: String get() = languages.first()
}

object TinyAsrPacks {
    const val HF_REVISION = "0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239"
    const val BASE = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/$HF_REVISION/models"
    const val DEFAULT_PACK_ID = "en-ru-uk"
    const val DEFAULT_LANG = "en"
    const val VAD_FILE = "silero_vad.onnx.gz"
    const val VAD_BYTES = 1_936_861L
    const val VAD_SHA256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13"

    val all: List<TinyAsrPack> = listOf(
        TinyAsrPack("am", "Amharic", listOf("am"), 36730123L, "51a75b6df8bdc1b1d220015c5a9849499dfe63b8e1c59b7e9d4fa5777f6bb827"),
        TinyAsrPack("ar", "Arabic", listOf("ar"), 31288180L, "ab77dcb6a17fd2b4b0d0ecf1534f6b1147ab28dbabcd6e5a4c4340bdd5eeb4e3"),
        TinyAsrPack("be", "Belarusian", listOf("be"), 36771925L, "550c75a2e67f7d9a8f9a294a30d174ea3d4e6823035ce7905581f034c406f744"),
        TinyAsrPack("bg-sr-hr-bs-sl-mk", "Bulgarian, Serbian, Croatian, Bosnian, Slovenian, Macedonian", listOf("bg", "sr", "hr", "bs", "sl", "mk"), 36792910L, "5a0818f88129b4ca15a6e5684901329a056661d9b8b8025d69ac8bb242d9d189"),
        TinyAsrPack("bn", "Bengali", listOf("bn"), 35834382L, "acf676cdf33b97072f83224a5af7af105f1a4d86d7e448b6a4afc5d387cba791"),
        TinyAsrPack("el", "Greek", listOf("el"), 35845004L, "d3f8672c1908d2bcc34c92ee33b32ea89deea0c0e94559b923d5b4a7f3cc2361"),
        TinyAsrPack("en-es-it-pt", "English, Spanish, Italian, Portuguese", listOf("en", "es", "it", "pt"), 32201841L, "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20"),
        TinyAsrPack("en-fa", "English, Persian", listOf("en", "fa"), 30111631L, "026ec5da9f9eede7619f2c18e1fe2766a389dd6368f998572d2edc7cb9e36411"),
        TinyAsrPack("en-km", "English, Khmer", listOf("en", "km"), 30127841L, "3c967ecf85208ef859f8610084df306b844f01a82f072aeda1413f960774d590"),
        TinyAsrPack("en-ru-uk", "English, Russian, Ukrainian", listOf("en", "ru", "uk"), 33400935L, "5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53"),
        TinyAsrPack("fa", "Persian", listOf("fa"), 35815690L, "88dce8f9af55e337f325834222808017fe5764a35e5a8ac52375b4779808e71f"),
        TinyAsrPack("fr-de", "French, German", listOf("fr", "de"), 32274593L, "bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226"),
        TinyAsrPack("gu-bn-pa-si-or-as", "Gujarati, Bengali, Punjabi, Sinhala, Odia, Assamese", listOf("gu", "bn", "pa", "si", "or", "as"), 38290793L, "5199fb8981ed019731d7baa1b078043607814b9c10ee76f0ef741a4583d9c83d"),
        TinyAsrPack("he", "Hebrew", listOf("he"), 37799563L, "dcda824d137c690816796803af6dfccaab82beb3a1d9387e446803b12aa2d365"),
        TinyAsrPack("hi-mr-ur", "Hindi, Marathi, Urdu", listOf("hi", "mr", "ur"), 31845582L, "e3e961db0dfb0fc7508b70015280a1e7aae97d5a458840ca08b7d475e59a94ed"),
        TinyAsrPack("hu-fi-et", "Hungarian, Finnish, Estonian", listOf("hu", "fi", "et"), 37774766L, "1a9748a89206e1dd0d34111d36e9c26e6ce81118da9258287601adcaaebca353"),
        TinyAsrPack("id-ms", "Indonesian, Malay", listOf("id", "ms"), 31307736L, "5f4dc3a9a59b4ffbac3dfcef3cbd487c1859cb3967f38c1400e7a85230ae7eac"),
        TinyAsrPack("ja", "Japanese", listOf("ja"), 38764152L, "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7"),
        TinyAsrPack("ka-hy", "Georgian, Armenian", listOf("ka", "hy"), 36813389L, "28977ea8f4dae34968e1bc8f717dc8c34773fdbad97e5991c4fa369e22e5d73b"),
        TinyAsrPack("kk-ky", "Kazakh, Kyrgyz", listOf("kk", "ky"), 37766858L, "9af0bc3bb49824d7c5e02a9f81118b19d5d8984af75479a8ab18e8e0ccc7bd12"),
        TinyAsrPack("ko", "Korean", listOf("ko"), 37771646L, "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0"),
        TinyAsrPack("ku", "Kurdish", listOf("ku-Kurmanji", "ku-Sorani"), 36787158L, "142e1985f19571e75761fecd7d40d27d67f6c21090e4245cdebbb28205b08ae8"),
        TinyAsrPack("lt-lv", "Lithuanian, Latvian", listOf("lt", "lv"), 36807639L, "908d833e27a77289c20ff114b9567e45836d33eb7b79af037df649906b7d6991"),
        TinyAsrPack("mn", "Mongolian", listOf("mn"), 36715471L, "4ad0c074a4996f2e7de27a96504b5967fb53dc218b1c701c7c7b34d87f50f295"),
        TinyAsrPack("my", "Burmese", listOf("my"), 35838550L, "d0deec7b8c745e5f66424c3b98e745d300b0c5f881372a040216dfcbdffda7ce"),
        TinyAsrPack("nl-sv-no-da-is-af", "Dutch, Swedish, Norwegian, Danish, Icelandic, Afrikaans", listOf("nl", "sv", "no", "da", "is", "af"), 38278216L, "f3953e13b986071c11fc333ae6d9ca973fc0a67e9364fb5203e4ac7082e8d234"),
        TinyAsrPack("pl-cs-sk", "Polish, Czech, Slovak", listOf("pl", "cs", "sk"), 31813763L, "66ecf9a7b787e9dc77e8b1eb56357e38f309101ea8c531825b34961f8da891fd"),
        TinyAsrPack("ro-sq", "Romanian, Albanian", listOf("ro", "sq"), 36809390L, "3ded1e7a2330cf38ebabbf1521d90f91ab6f3c32fbf01be009910fc190546d91"),
        TinyAsrPack("ta-te-kn-ml", "Tamil, Telugu, Kannada, Malayalam", listOf("ta", "te", "kn", "ml"), 38749394L, "650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853"),
        TinyAsrPack("tg", "Tajik", listOf("tg"), 36742394L, "362f72d70df36b7c7dfeb78b440165d2c3035468dcb39eed0997aa371ebe2f69"),
        TinyAsrPack("th-lo", "Thai, Lao", listOf("th", "lo"), 36804870L, "0293cfe94a3a344c308365e348570427d6436f7bcc737da961d69eedc4c2b7d8"),
        TinyAsrPack("tk", "Turkmen", listOf("tk"), 36778359L, "17c8a03f92f6a80f3d20536fea81b685b8fe801f7b2226c767cf0f27fb27c967"),
        TinyAsrPack("tr-az", "Turkish, Azerbaijani", listOf("tr", "az"), 31313496L, "8c24de3262e4615cb0734a32be7ebf9e48eaddf60d9a9bfd4f95d16bb0691a78"),
        TinyAsrPack("tt-ba", "Tatar, Bashkir", listOf("tt", "ba"), 37754681L, "3417ec872ce7cd9fff0935534a01d788d05b66d5c3e1b6c84f2b46d020442052"),
        TinyAsrPack("uz", "Uzbek", listOf("uz-Latn", "uz", "uz-Cyrl"), 34192838L, "28593eb4d94907077162a508c3953913e25ee1ae7e1c49888812e86e4a955546"),
        TinyAsrPack("vi", "Vietnamese", listOf("vi"), 36794068L, "57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe"),
        TinyAsrPack("yue", "Cantonese", listOf("yue"), 39728127L, "8e7cce5aed5c546930259bb7f0eb5073b72194c2a403775b5b30e00c32fec29e"),
        TinyAsrPack("zh", "Chinese", listOf("zh"), 37248428L, "533cd1ccf30fc6f4e0308dfa81f80f0323bacc51a927c1850a24e7a8e176bb59"),
    )

    fun byId(id: String): TinyAsrPack = all.firstOrNull { it.id == id } ?: all.first { it.id == DEFAULT_PACK_ID }

    fun url(fileName: String): String = "$BASE/$fileName"
}
