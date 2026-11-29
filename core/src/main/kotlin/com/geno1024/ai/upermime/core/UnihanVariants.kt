package com.geno1024.ai.upermime.core

/** One navigable relationship from the current character to another code point. */
data class VariantLink(
    val field: String,
    val label: String,
    val codePoint: Int,
)

/**
 * Turns Unihan variant fields into clickable relationships. Kept in :core so a
 * future Windows TSF can offer the same navigation.
 */
object UnihanVariants {
    private val LABELS = linkedMapOf(
        "kCompatibilityVariant" to "兼容变体",
        "kJapaneseNewVariant" to "日本新字体",
        "kJapaneseOldVariant" to "日本旧字体",
        "kSemanticVariant" to "语义异体",
        "kSimplifiedVariant" to "简体",
        "kSpoofingVariant" to "易混淆异体",
        "kSpecializedSemanticVariant" to "特定义项异体",
        "kTraditionalVariant" to "繁体",
        "kZVariant" to "z 变体",
        "kJinmeiyoKanji" to "人名用汉字",
        "kJoyoKanji" to "常用汉字",
    )

    private val ORDER = LABELS.keys.toList()

    fun labelFor(field: String): String? = LABELS[field]

    /** Collects unique links in field/value order, ignoring non-variant fields. */
    fun from(fields: List<UnihanFieldValue>): List<VariantLink> =
        fields.flatMap { field ->
            val label = LABELS[field.field] ?: return@flatMap emptyList()
            CodePointLinks.find(field.value).map { ref ->
                VariantLink(field.field, label, ref.codePoint)
            }
        }.distinct().sortedWith(
            compareBy<VariantLink> { ORDER.indexOf(it.field) }.thenBy { it.codePoint },
        )
}
