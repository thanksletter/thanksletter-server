package com.thanksletter.modules.api.response

import com.thanksletter.modules.api.paging.Cursor

class CursorPagingResponse<T>(
    val data: List<T>,
    val hasNext: Boolean,
    val nextIndex: Long?
) {

    companion object {
        fun <S, T> of(
            items: List<S>,
            cursor: Cursor,
            indexOf: (S) -> Long,
            mapper: (S) -> T
        ): CursorPagingResponse<T> {
            val hasNext = items.size > cursor.limit
            val pageItems = items.take(n = cursor.limit)
            val nextIndex = if (hasNext) pageItems.lastOrNull()?.let { indexOf(it) } else null
            val data = pageItems.map { mapper(it) }
            return CursorPagingResponse(
                data = data,
                hasNext = hasNext,
                nextIndex = nextIndex
            )
        }
    }
}
