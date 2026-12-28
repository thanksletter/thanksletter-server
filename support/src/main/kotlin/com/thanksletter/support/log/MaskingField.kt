package com.thanksletter.support.log

import com.thanksletter.support.log.MaskingType.HIDDEN
import com.thanksletter.support.log.MaskingType.LENGTH_ONLY

enum class MaskingField(
    val fieldName: String,
    val maskingType: MaskingType
) {
    PASSWORD(
        fieldName = "password",
        maskingType = HIDDEN
    ),
    TOKEN(
        fieldName = "token",
        maskingType = HIDDEN
    ),
    SHARE_TOKEN(
        fieldName = "shareToken",
        maskingType = HIDDEN
    ),
    LINK_TOKEN(
        fieldName = "linkToken",
        maskingType = HIDDEN
    ),
    CODE(
        fieldName = "code",
        maskingType = HIDDEN
    ),
    STATE(
        fieldName = "state",
        maskingType = HIDDEN
    ),
    AUTHOR_NAME(
        fieldName = "authorName",
        maskingType = HIDDEN
    ),
    CONTENT(
        fieldName = "content",
        maskingType = LENGTH_ONLY
    ),
    SIGNATURE(
        fieldName = "signature",
        maskingType = LENGTH_ONLY
    ),
    DETAIL(
        fieldName = "detail",
        maskingType = LENGTH_ONLY
    ),
    MEMO(
        fieldName = "memo",
        maskingType = LENGTH_ONLY
    ),
    KEYWORD(
        fieldName = "keyword",
        maskingType = LENGTH_ONLY
    );

    companion object {
        private val fieldsByName = entries.associateBy { it.fieldName.lowercase() }

        fun findByFieldName(fieldName: String): MaskingField? {
            return fieldsByName[fieldName.lowercase()]
        }
    }
}
