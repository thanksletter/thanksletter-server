package com.thanksletter.modules.api.paging

class CursorPagingTestController {

    fun findItems(@CursorPageable cursor: Cursor): Cursor {
        return cursor
    }
}
