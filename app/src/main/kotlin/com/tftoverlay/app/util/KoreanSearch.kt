package com.tftoverlay.app.util

/**
 * 한글 초성 검색 유틸리티.
 * 예: "무법자 키아나 리롤"에 대해 "ㅋㅇㄴ", "ㅁㅂㅈ", "키아나" 모두 매칭.
 */
object KoreanSearch {
  private val CHOSEONG = charArrayOf(
    'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ',
    'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
  )

  fun extractChoseong(text: String): String {
    val sb = StringBuilder(text.length)
    for (ch in text) {
      if (ch in '\uAC00'..'\uD7A3') {
        val idx = (ch.code - 0xAC00) / (21 * 28)
        sb.append(CHOSEONG[idx])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun isPureChoseongOrSpaces(query: String): Boolean {
    var hasJamo = false
    for (ch in query) {
      if (ch.isWhitespace()) continue
      if (ch in '\u3131'..'\u314E') {
        hasJamo = true
      } else {
        return false
      }
    }
    return hasJamo
  }

  fun matches(target: String, rawQuery: String): Boolean {
    val q = rawQuery.trim()
    if (q.isEmpty()) return true

    // 1. 일반 부분 문자열 검색 (대소문자 무시, 공백 무시 포함)
    if (target.contains(q, ignoreCase = true)) return true
    val compactTarget = target.replace(" ", "")
    val compactQuery = q.replace(" ", "")
    if (compactTarget.contains(compactQuery, ignoreCase = true)) return true

    // 2. 한글 초성 검색 (예: "ㅋㅇㄴ", "ㅂㅅㅇㄲ")
    if (isPureChoseongOrSpaces(q)) {
      val targetCho = extractChoseong(target)
      if (targetCho.contains(q)) return true
      val compactCho = targetCho.replace(" ", "")
      if (compactCho.contains(compactQuery)) return true
    }

    return false
  }
}
