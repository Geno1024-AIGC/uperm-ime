package com.geno1024.ai.upermime.core

/** Ordering choices for Unihan field search results. */
enum class UnihanSort {
    /** Official code point order, then field name. The historical default. */
    CODE_POINT,

    /** Field name order, so every `kMandarin` sits next to every other one. */
    FIELD,

    /** Folded value order, so similar readings and definitions group together. */
    VALUE,
}
