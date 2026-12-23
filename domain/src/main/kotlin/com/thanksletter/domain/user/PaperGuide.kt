package com.thanksletter.domain.user

enum class PaperGuide {
    WELCOME,
    COACH,
    SHARE;

    companion object {
        fun findByName(name: String?): PaperGuide? {
            return entries.find { paperGuide -> paperGuide.name == name }
        }
    }
}
