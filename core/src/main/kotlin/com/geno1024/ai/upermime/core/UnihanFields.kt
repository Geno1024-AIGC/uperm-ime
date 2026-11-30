package com.geno1024.ai.upermime.core

import java.util.Locale

/**
 * A short Chinese explanation for every Unihan property in Unicode 18.0.0.
 * Summarized from UAX #38; the official annex remains the normative source.
 * Kept in :core so a future Windows TSF can show the same help text.
 */
data class UnihanFieldInfo(
    val name: String,
    val category: String,
    val introduced: String,
    val description: String,
)

object UnihanFields {
    private val INFO = listOf(
        UnihanFieldInfo("kAccountingNumeric", "数值", "3.2", "会计用大写数字值（如壹、拾），用于防止金额被篡改。"),
        UnihanFieldInfo("kAlternateTotalStrokes", "字典类数据", "15.0", "不同 IRG 来源采用的另一种总笔画数（含部首），按来源列出。"),
        UnihanFieldInfo("kBigFive", "其他字符集映射", "2.0", "Big Five（大五码）编码映射；不含常见扩展区。"),
        UnihanFieldInfo("kCangjie", "字典类数据", "3.1.1", "仓颉输入码。"),
        UnihanFieldInfo("kCantonese", "读音与释义", "2.0", "最常用的粤语粤拼读音，供 CLDR 排序与转写参考。"),
        UnihanFieldInfo("kCCCII", "其他字符集映射", "2.0", "中文资讯交换码（CCCII）的十六进制映射。"),
        UnihanFieldInfo("kCheungBauer", "字典类数据", "5.0", "张群显、包睿舜《以汉字写粤语》中的字条资料。"),
        UnihanFieldInfo("kCheungBauerIndex", "词典索引", "5.0", "张群显、包睿舜《以汉字写粤语》中的字条位置。"),
        UnihanFieldInfo("kCihaiT", "词典索引", "3.2", "《辞海》（1983 年香港中华书局单卷本）中的字条位置。"),
        UnihanFieldInfo("kCNS1986", "其他字符集映射", "2.0", "CNS 11643-1986 编码映射。"),
        UnihanFieldInfo("kCNS1992", "其他字符集映射", "2.0", "CNS 11643-1992 编码映射。"),
        UnihanFieldInfo("kCompatibilityVariant", "IRG 来源", "3.2", "兼容汉字的标准分解映射，来自 UnicodeData.txt。"),
        UnihanFieldInfo("kCowles", "词典索引", "3.1.1", "Cowles《粤语袖珍词典》中的索引。"),
        UnihanFieldInfo("kDaeJaweon", "词典索引", "2.0", "《汉韩大辞典·大字源》中的位置，四字典排序法使用。"),
        UnihanFieldInfo("kDefinition", "读音与释义", "2.0", "现代书面中文的英文释义；分号分隔主要义项，逗号分隔次要义项。"),
        UnihanFieldInfo("kEACC", "其他字符集映射", "2.0", "东亚字符码（EACC，ANSI/NISO Z39.64）十六进制编码，用于 MARC-8。"),
        UnihanFieldInfo("kFanqie", "读音与释义", "16.0", "古代反切注音：前字取声母，后字取韵母和声调。"),
        UnihanFieldInfo("kFenn", "字典类数据", "3.1.1", "Fenn《五千字典》中的字条资料。"),
        UnihanFieldInfo("kFennIndex", "词典索引", "4.1", "Fenn《五千字典》中的索引位置。"),
        UnihanFieldInfo("kFourCornerCode", "字典类数据", "5.0", "四角号码。"),
        UnihanFieldInfo("kGB0", "其他字符集映射", "2.0", "GB/T 2312-1980 区位码映射。"),
        UnihanFieldInfo("kGB1", "其他字符集映射", "2.0", "GB/T 12345-1990 区位码映射。"),
        UnihanFieldInfo("kGB3", "其他字符集映射", "2.0", "GB/T 13131（未出版的 GB/T 7589-1987 繁体字集）区位码映射。"),
        UnihanFieldInfo("kGB5", "其他字符集映射", "2.0", "GB/T 13132（未出版的 GB/T 7590-1987 繁体字集）区位码映射。"),
        UnihanFieldInfo("kGB8", "其他字符集映射", "2.0", "GB/T 8565.2-1988 区位码映射。"),
        UnihanFieldInfo("kGradeLevel", "字典类数据", "3.2", "香港小学阶段应掌握该字的年级，源自《朗文初级中文字典》。"),
        UnihanFieldInfo("kGSR", "词典索引", "4.0.1", "高本汉《汉文典》（Grammata Serica Recensa）中的编号。"),
        UnihanFieldInfo("kHangul", "读音与释义", "5.0", "现代韩语谚文读音，冒号后为来源编号。"),
        UnihanFieldInfo("kHanYu", "词典索引", "2.0", "《汉语大字典》中的位置，格式“卷.页.字位”。"),
        UnihanFieldInfo("kHanyuPinlu", "读音与释义", "4.0.1", "《现代汉语频率词典》所载普通话读音与词频。"),
        UnihanFieldInfo("kHanyuPinyin", "读音与释义", "5.2", "《汉语大字典》所载汉语拼音读音，附字典位置。"),
        UnihanFieldInfo("kHDZRadBreak", "字典类数据", "4.1", "《汉语大字典》从该字开始换部首（部首切分点）。"),
        UnihanFieldInfo("kHKGlyph", "字典类数据", "3.1.1", "香港《常用字字形表》中的字形编号。"),
        UnihanFieldInfo("kIBMJapan", "其他字符集映射", "2.0", "IBM 日文编码映射。"),
        UnihanFieldInfo("kIICore", "IRG 来源", "4.1", "是否属于 IRG 定义的东亚必备最小字集 IICore。"),
        UnihanFieldInfo("kIRGHanyuDaZidian", "词典索引", "3.0", "《汉语大字典》在四字典排序法中的位置。"),
        UnihanFieldInfo("kIRG_GSource", "IRG 来源", "3.0", "IRG G 源（中国大陆、新加坡）标准与字表来源映射。"),
        UnihanFieldInfo("kIRG_HSource", "IRG 来源", "3.1", "IRG H 源（香港）来源映射。"),
        UnihanFieldInfo("kIRG_JSource", "IRG 来源", "3.0", "IRG J 源（日本）来源映射。"),
        UnihanFieldInfo("kIRG_KPSource", "IRG 来源", "3.1.1", "IRG KP 源（朝鲜）来源映射。"),
        UnihanFieldInfo("kIRG_KSource", "IRG 来源", "3.0", "IRG K 源（韩国）来源映射。"),
        UnihanFieldInfo("kIRG_MSource", "IRG 来源", "5.2", "IRG M 源（澳门）来源映射。"),
        UnihanFieldInfo("kIRG_SSource", "IRG 来源", "13.0", "IRG S 源（《大藏经》文本数据库委员会）来源映射。"),
        UnihanFieldInfo("kIRG_TSource", "IRG 来源", "3.0", "IRG T 源（台湾）来源映射。"),
        UnihanFieldInfo("kIRG_UKSource", "IRG 来源", "13.0", "IRG UK 源（英国）来源映射。"),
        UnihanFieldInfo("kIRG_USource", "IRG 来源", "4.0.1", "IRG U 源（UTC U 源字表）来源映射。"),
        UnihanFieldInfo("kIRG_VSource", "IRG 来源", "3.0", "IRG V 源（越南）来源映射。"),
        UnihanFieldInfo("kJapanese", "读音与释义", "15.1", "日语假名读音：平假名通常为训读，片假名通常为音读。"),
        UnihanFieldInfo("kJapaneseKun", "读音与释义", "2.0", "日语训读的赫本式罗马字。"),
        UnihanFieldInfo("kJapaneseNewVariant", "异体字", "18.0", "日语新字体（新字体）对应的 Unicode 码点。"),
        UnihanFieldInfo("kJapaneseOldVariant", "异体字", "18.0", "日语旧字体（旧字体）对应的 Unicode 码点。"),
        UnihanFieldInfo("kJapaneseOn", "读音与释义", "2.0", "日语汉音/音读（Sino-Japanese）的罗马字。"),
        UnihanFieldInfo("kJinmeiyoKanji", "其他字符集映射", "11.0", "日本《人名用汉字》表年份；异体字附标准形码点。"),
        UnihanFieldInfo("kJis0", "其他字符集映射", "2.0", "JIS X 0208-1990 区位码映射。"),
        UnihanFieldInfo("kJIS0213", "其他字符集映射", "3.1.1", "JIS X 0213:2004 面-区-点映射。"),
        UnihanFieldInfo("kJis1", "其他字符集映射", "2.0", "JIS X 0212-1990 区位码映射。"),
        UnihanFieldInfo("kJoyoKanji", "其他字符集映射", "11.0", "日本《常用汉字》表年份；JIS X 0213 专有字附 JIS X 0208 兼容变体码点。"),
        UnihanFieldInfo("kKangXi", "词典索引", "2.0", "《康熙字典》中的位置，四字典排序法使用。"),
        UnihanFieldInfo("kKarlgren", "词典索引", "3.1.1", "高本汉《分析字典》中的编号；星号表示补插位置。"),
        UnihanFieldInfo("kKorean", "读音与释义", "2.0", "韩语读音，耶鲁罗马字；官方不推荐继续使用该字段。"),
        UnihanFieldInfo("kKoreanEducationHanja", "其他字符集映射", "11.0", "韩国《汉文教育用基础汉字》1800 字表年份。"),
        UnihanFieldInfo("kKoreanName", "其他字符集映射", "11.0", "韩国《人名用汉字》表首次收录年份。"),
        UnihanFieldInfo("kLau", "词典索引", "3.1.1", "Lau《实用粤英词典》中的索引。"),
        UnihanFieldInfo("kMainlandTelegraph", "其他字符集映射", "2.0", "中国大陆汉字电报码。"),
        UnihanFieldInfo("kMandarin", "读音与释义", "2.0", "最常用的普通话拼音；两个值时前者用于简体、后者用于繁体。"),
        UnihanFieldInfo("kMatthews", "词典索引", "2.0", "Mathews《汉英词典》中的索引。"),
        UnihanFieldInfo("kMeyerWempe", "词典索引", "3.1", "Meyer-Wempe《学生粤英词典》中的索引。"),
        UnihanFieldInfo("kMojiJoho", "字典类数据", "15.1", "日本文字情报基盘数据库中的编号，含 SVS/IVS 映射。"),
        UnihanFieldInfo("kMorohashi", "词典索引", "2.0", "《大汉和辞典》或《大汉和辞典补卷》中的索引。"),
        UnihanFieldInfo("kNelson", "词典索引", "2.0", "Nelson《现代读者日英汉字词典》中的索引。"),
        UnihanFieldInfo("kOtherNumeric", "数值", "3.2", "汉语及衍生数字系统中罕见、废弃或专用汉字的数值。"),
        UnihanFieldInfo("kPhonetic", "字典类数据", "3.1", "汉字声符类别，取自 Casey《万字：分析字典》。"),
        UnihanFieldInfo("kPrimaryNumeric", "数值", "3.2", "汉语及衍生数字系统中通用或标准化的数字值。"),
        UnihanFieldInfo("kPseudoGB1", "其他字符集映射", "2.0", "为使字收入 Unihan 而临时赋予的 GB/T 12345-1990 码。"),
        UnihanFieldInfo("kRSAdobe_Japan1_6", "部首笔画", "4.1", "Adobe-Japan1-6 字体的部首笔画信息。"),
        UnihanFieldInfo("kRSUnicode", "IRG 来源", "2.0", "标准康熙部首与剩余笔画数，格式“部首.附加笔画”；撇号表示简化部首。"),
        UnihanFieldInfo("kSBGY", "词典索引", "3.2", "《宋本广韵》中的位置。"),
        UnihanFieldInfo("kSemanticVariant", "异体字", "2.0", "意义相同或相近、通常可互换的异体字码点。"),
        UnihanFieldInfo("kSimplifiedVariant", "异体字", "2.0", "对应的简体字码点。"),
        UnihanFieldInfo("kSMSZD2003Index", "词典索引", "15.1", "《商务新字典》中的页码.字位。"),
        UnihanFieldInfo("kSMSZD2003Readings", "读音与释义", "15.1", "《商务新字典》所载普通话拼音与粤拼读音。"),
        UnihanFieldInfo("kSpecializedSemanticVariant", "异体字", "2.0", "仅在特定义项上可互换的语义异体字码点。"),
        UnihanFieldInfo("kSpoofingVariant", "异体字", "13.0", "外形相近、可能造成混淆或钓鱼的异体字；不含 z 变体与兼容变体。"),
        UnihanFieldInfo("kStrange", "字典类数据", "14.0", "被标为“怪异”字形的原因代码，例如不对称、类注音、草书、含谚文或片假名部件等。"),
        UnihanFieldInfo("kTaiwanTelegraph", "其他字符集映射", "2.0", "台湾汉字电报码。"),
        UnihanFieldInfo("kTang", "读音与释义", "2.0", "唐代读音，源自《唐诗词汇》。"),
        UnihanFieldInfo("kTayNumeric", "数值", "17.0", "傣语（Chữ Nôm Tày）中用汉字表示的数值。"),
        UnihanFieldInfo("kTGH", "其他字符集映射", "11.0", "《通用规范汉字表》年份与表中的序号。"),
        UnihanFieldInfo("kTGHZ2013", "读音与释义", "13.0", "《通用规范汉字字典》所载拼音读音，附字典位置。"),
        UnihanFieldInfo("kTotalStrokes", "IRG 来源", "3.1", "按 IRG 规则计算的总笔画数（含部首）。"),
        UnihanFieldInfo("kTraditionalVariant", "异体字", "2.0", "对应的繁体字码点。"),
        UnihanFieldInfo("kUnihanCore2020", "字典类数据", "13.0", "是否属于 Unihan Core 2020 东亚必备最小字集。"),
        UnihanFieldInfo("kVietnamese", "读音与释义", "3.1.1", "越南语国语字（Quốc ngữ）读音。"),
        UnihanFieldInfo("kVietnameseNumeric", "数值", "15.1", "越南语喃字中用汉字表示的数值。"),
        UnihanFieldInfo("kXerox", "其他字符集映射", "2.0", "Xerox 编码映射。"),
        UnihanFieldInfo("kXHC1983", "读音与释义", "5.1", "《现代汉语词典》所载拼音读音，附词典位置。"),
        UnihanFieldInfo("kZhuang", "读音与释义", "16.0", "壮语读音；非标准壮语词带星号。"),
        UnihanFieldInfo("kZhuangNumeric", "数值", "15.1", "壮语方块字（Sawndip）中用汉字表示的数值。"),
        UnihanFieldInfo("kZVariant", "异体字", "2.0", "z 变体：同一抽象字形被重复编码的字，含旧“字源分离规则”造成的字。"),
    ).associateBy { it.name }

    val names: List<String> get() = INFO.keys.sorted()

    fun of(name: String): UnihanFieldInfo = INFO[name]
        ?: INFO.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
        ?: UnihanFieldInfo(name, "未知字段", "", "Unihan 官方资料中没有这个字段的说明。")

    /** Case-insensitive filter over both the official field name and its value. */
    fun filter(values: List<UnihanFieldValue>, query: String): List<UnihanFieldValue> {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return values
        return values.filter { value ->
            value.field.lowercase(Locale.ROOT).contains(needle) ||
                value.value.lowercase(Locale.ROOT).contains(needle)
        }
    }
}
