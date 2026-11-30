package com.geno1024.ai.upermime.core

/**
 * Human-readable names for the IRG source identifiers that appear in Unihan
 * values. Summarized from UAX #38 (Unicode 18.0.0); kept in :core so Android
 * and a future Windows TSF can show the same explanations.
 */
object IrgSources {
    private val SOURCE_NAMES = mapOf(
        // G: Mainland China and Singapore
        "G0" to "GB/T 2312-1980（原 GB 2312-80）",
        "G1" to "GB/T 12345-1990（原 GB/T 12345-90）",
        "G3" to "GB/T 13131（未出版的 GB/T 7589-1987 繁体字）",
        "G5" to "GB/T 13132（未出版的 GB/T 7590-1987 繁体字）",
        "G7" to "现代汉语通用字表与简化字总表",
        "G8" to "GB/T 8565.2-1988（原 GB 8565.2-88）",
        "GE" to "GB/T 16500-1998",
        "GK" to "GB/T 12052-1989（原 GB 12052-89）",
        "GS" to "新加坡汉字",
        "G4K" to "四库全书",
        "GDZ" to "地质出版社用字",
        "GGH" to "古代汉语词典",
        "GGT" to "中国国家图书馆用字",
        "GRM" to "人民日报用字",
        "GWY" to "文化遗产用字",
        "GWZ" to "汉语大词典出版社用字",
        "GXC" to "现代汉语词典（第 5 版）",
        "GXH" to "新华字典",
        "GZH" to "中华字海",
        "GZHSJ" to "中华书局用字",
        "GBK" to "中国大百科全书",
        "GCH" to "辞海（1999 年版普及本）",
        "GCY" to "辞源（修订本）",
        "GHC" to "汉语大词典",
        "GKX" to "康熙字典（第 9 版及补遗）",
        "GHZ" to "汉语大字典",
        "GHZR" to "汉语大字典（第二版）",
        "GCA" to "文化艺术出版社用字",
        "GCE" to "新发现化学元素名称，值为原子序数",
        "GCESI" to "中国电子技术标准化研究院用字",
        "GFC" to "现代汉语规范词典（第二版）",
        "GIDC" to "公安人口信息专用字库补充汉字，值为原 PUA 码",
        "GIDC23" to "公安部人口信息系统（2023）",
        "GOCD" to "牛津英汉汉英词典",
        "GXHZ" to "新华大字典",
        "GH" to "GB/T 15564-1995",
        "GHF" to "汉文佛典疑难俗字汇释与研究",
        "GLGYJ" to "壮族嘹歌研究",
        "GPGLG" to "壮族民歌文化丛书·平果嘹歌",
        "GT" to "标准电码本（修订本）",
        "GCYY" to "中国测绘科学院用字",
        "GJZ" to "商务印书馆用字",
        "GKJ" to "科技用字（CNCTST）",
        "GZFY" to "汉语方言大词典",
        "GZJW" to "殷周金文集成引得",
        "GZYS" to "中国民族古文字研究",
        "GFZ" to "方正排版系统",
        "GGFZ" to "通用规范汉字字典",
        "GLK" to "龙龛手鉴（续古逸丛书）",
        "GZ" to "古壮字字典",
        "GXM" to "中国人名用字（公安部）",

        // H: Hong Kong SAR
        "H" to "香港增补字符集 HKSCS-2008",
        "HB0" to "Big-5 中文字型与字码对照表（C-26，1984）",
        "HB1" to "Big-5 一级字",
        "HB2" to "Big-5 二级字",
        "HD" to "香港增补字符集 HKSCS-2016",
        "HU" to "来源引用已迁移，值为码点",

        // J: Japan
        "J0" to "JIS X 0208-1990",
        "J1" to "JIS X 0212-1990",
        "J3" to "JIS X 0213:2004 第三水准",
        "J3A" to "JIS X 0213:2004 第三水准补遗（来自 2000 版）",
        "J4" to "JIS X 0213:2004 第四水准",
        "J13" to "JIS X 0213:2004 第三水准中替代 J1 的字",
        "J13A" to "JIS X 0213:2004 第三水准补遗，替代 J1",
        "J14" to "JIS X 0213:2004 第四水准中替代 J1 的字",
        "JA" to "日本 IT 厂商联合现代汉字（1993）",
        "JA3" to "JIS X 0213:2004 第三水准中替代 JA 的字",
        "JA4" to "JIS X 0213:2004 第四水准中替代 JA 的字",
        "JARIB" to "ARIB STD-B24 v5.1",
        "JH" to "泛用电子信息交换环境整备计划（2002–2009）",
        "JK" to "日本国字集",
        "JMJ" to "文字情报基盘整备事业",

        // KP: North Korea
        "KP0" to "KPS 9566-97",
        "KP1" to "KPS 10721-2000",
        "KPU" to "来源引用已迁移，值为码点",

        // K: South Korea
        "K0" to "KS X 1001:2004（原 KS C 5601-1987）",
        "K1" to "KS X 1002:2001（原 KS C 5657-1991）",
        "K2" to "KS X 1027-1:2011（原 PKS C 5700-1:1994）",
        "K3" to "KS X 1027-2:2011（原 PKS C 5700-2:1994）",
        "K4" to "KS X 1027-3:2011（原 PKS 5700-3:1998）",
        "K5" to "KS X 1027-4:2011（原韩国 IRG 汉字集第五版）",
        "K6" to "KS X 1027-5:2021",
        "KC" to "韩国历史在线",
        "KU" to "来源引用已迁移，值为码点",

        // M: Macao SAR
        "MA" to "HKSCS-2008 码点",
        "MB" to "Big Five 码点",
        "MC" to "MSCS 参照号",
        "MD" to "MSCS 横向扩展",
        "MDH" to "HKSCS-2016 横向扩展",

        // S / UK / U / T / V
        "S" to "SAT 大藏经文本数据库委员会",
        "UK" to "英国 IRG N2107R2 / N2232R / N2487 文档",
        "U" to "UTC U 源字表（UAX #45）",
        "UTC" to "UTC U 源字表（UAX #45）",
        "T1" to "TCA-CNS 11643-1986 第一字面",
        "T2" to "TCA-CNS 11643-1986 第二字面（含增字）",
        "T3" to "TCA-CNS 11643-1992 第三字面（含增字）",
        "T4" to "TCA-CNS 11643-1992 第四字面",
        "T5" to "TCA-CNS 11643-1992 第五字面",
        "T6" to "TCA-CNS 11643-1992 第六字面",
        "T7" to "TCA-CNS 11643-1992 第七字面",
        "T9" to "TCA-CNS 11643 第九字面（待新版本）",
        "TA" to "TCA-CNS 11643-2007 第十字面",
        "TB" to "TCA-CNS 11643-2007 第十一字面",
        "TC" to "TCA-CNS 11643-2007 第十二字面",
        "TD" to "TCA-CNS 11643-2007 第十三字面",
        "TE" to "TCA-CNS 11643-2007 第十四字面",
        "TF" to "TCA-CNS 11643-2007 第十五字面",
        "T11" to "TCA-CNS 11643 第十七字面（待新版本）",
        "T12" to "TCA-CNS 11643 第十八字面（待新版本）",
        "T13" to "TCA-CNS 11643 第十九字面（待新版本）",
        "TU" to "来源引用已迁移，值为码点",
        "V0" to "TCVN 5773:1993",
        "V1" to "TCVN 6056:1995",
        "V2" to "VHN 01:1998",
        "V3" to "VHN 02:1998",
        "V4" to "Hán Nôm 编码字符表（2007）",
        "VN" to "越南横向/纵向扩展，值为码点或原 PUA 码",

        // One-letter IRG source specifiers used by kIICore, kUnihanCore2020,
        // kAlternateTotalStrokes, and friends.
        "B" to "英国 UK 源",
        "G" to "中国大陆/新加坡 G 源",
        "J" to "日本 J 源",
        "K" to "韩国 K 源",
        "M" to "澳门 M 源",
        "P" to "朝鲜 KP 源",
        "T" to "台湾 T 源",
        "V" to "越南 V 源",
    )

    private val SOURCE_FIELDS = setOf(
        "kIRG_GSource",
        "kIRG_HSource",
        "kIRG_JSource",
        "kIRG_KPSource",
        "kIRG_KSource",
        "kIRG_MSource",
        "kIRG_TSource",
        "kIRG_VSource",
    )

    private val SPECIFIER_FIELDS = setOf(
        "kAlternateTotalStrokes",
        "kIICore",
        "kUnihanCore2020",
    )

    /** Broad IRG source groups offered by the search page, in display order. */
    private val GROUPS = linkedMapOf(
        "G" to "中国大陆/新加坡 G 源",
        "H" to "香港 H 源",
        "J" to "日本 J 源",
        "KP" to "朝鲜 KP 源",
        "K" to "韩国 K 源",
        "M" to "澳门 M 源",
        "S" to "SAT S 源",
        "UK" to "英国 UK 源",
        "U" to "UTC U 源",
        "T" to "台湾 T 源",
        "V" to "越南 V 源",
    )

    fun groups(): List<Pair<String, String>> = GROUPS.map { (id, label) -> id to label }

    /** True when a field's value carries an id from the selected source group. */
    fun matches(group: String, field: String, value: String): Boolean {
        if (group.isBlank()) return true
        val ids = ids(field, value)
        return when (group) {
            "KP" -> ids.any { it == "P" || it.startsWith("KP") }
            "K" -> ids.any { it == "K" || (it.startsWith("K") && !it.startsWith("KP")) }
            "UK" -> ids.any { it == "UK" || it == "B" }
            "U" -> ids.any { it == "U" || it == "UTC" }
            else -> ids.any { it == group || it.startsWith(group) }
        }
    }

    /** Returns `ID = explanation` lines for every known source in [value]. */
    fun describe(field: String, value: String): List<String> =
        ids(field, value).mapNotNull { id ->
            SOURCE_NAMES[id]?.let { explanation -> "$id = $explanation" }
        }.distinct()

    private fun ids(field: String, value: String): List<String> = when (field) {
        "kIRG_SSource" -> listOf("S")
        "kIRG_UKSource" -> listOf("UK")
        "kIRG_USource" -> listOf("UTC")
        in SOURCE_FIELDS -> tokens(value).map { it.substringBefore('-') }
        in SPECIFIER_FIELDS -> specifiers(value)
        else -> emptyList()
    }

    private fun tokens(value: String): List<String> =
        value.split(Regex("\\s+")).filter(String::isNotBlank)

    private fun specifiers(value: String): List<String> =
        tokens(value).flatMap { token ->
            val part = if (':' in token) token.substringAfter(':') else token
            part.map(Char::toString)
        }
}
