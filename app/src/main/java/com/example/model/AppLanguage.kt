package com.example.model

enum class AppLanguage(val code: String, val nativeLabel: String) {
  KANNADA("kn", "ಕನ್ನಡ"),
  ENGLISH("en", "English");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: KANNADA
  }
}
