package com.thanksletter.modules.api.paging

data class Cursor(
    val index: Long?,
    val limit: Int
) {

    fun fetchLimit(): Int {
        return limit + 1
    }
}
