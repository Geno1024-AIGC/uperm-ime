#ifndef UPERM_UNICODE_H
#define UPERM_UNICODE_H

/*
 * Windows TSF 接入契约（尚未实现）。
 *
 * 本头文件只声明语义边界；实现必须满足 :core 的 UnicodeParserTest 用例。
 * UTF-16 输出与 Kotlin 的 String 一致：辅助平面占 2 个 code units。
 */

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef enum uperm_parse_error {
    UPERM_OK = 0,
    UPERM_EMPTY = 1,
    UPERM_INVALID_HEX = 2,
    UPERM_TOO_MANY_DIGITS = 3,
    UPERM_OUT_OF_RANGE = 4,
    UPERM_SURROGATE = 5
} uperm_parse_error;

typedef struct uperm_parse_result {
    uperm_parse_error error;
    uint32_t code_point;                 /* valid only when error == UPERM_OK */
    uint16_t utf16[2];                   /* UTF-16LE, no trailing NUL */
    uint8_t utf16_length;                /* 1 for BMP, 2 for supplementary */
} uperm_parse_result;

/*
 * Parse a UTF-8 notation such as "1F600", "U+4E2D", "0x4E2D" or "\\u4E2D".
 * Returns 1 on success (result->error == UPERM_OK), 0 on a parse failure.
 * Never writes a partial character into utf16 on failure.
 */
int uperm_parse_utf8(const char *input, size_t length, uperm_parse_result *result);

#ifdef __cplusplus
}
#endif

#endif /* UPERM_UNICODE_H */
