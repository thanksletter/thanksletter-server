package com.thanksletter.domain.user

enum class TermsCode(val version: String) {
    SERVICE(version = "1.0"),
    PRIVACY(version = "1.0");

    companion object {
        fun findByName(name: String): TermsCode? {
            return entries.find { termsCode -> termsCode.name == name }
        }

        fun isAllIncluded(termsCodes: Set<TermsCode>): Boolean {
            return termsCodes.containsAll(entries)
        }

        fun findCurrentVersions(): String {
            return entries.joinToString(separator = ",") { termsCode -> "${termsCode.name}:${termsCode.version}" }
        }

        fun isAllAgreed(agreedVersionsByCode: Map<String, Set<String>>): Boolean {
            return entries.all { termsCode -> termsCode.isAgreedIn(agreedVersions = agreedVersionsByCode[termsCode.name].orEmpty()) }
        }
    }

    fun isAgreedIn(agreedVersions: Set<String>): Boolean {
        return version in agreedVersions
    }
}
