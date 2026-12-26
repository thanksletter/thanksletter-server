package com.thanksletter.support.log

enum class LogField(
    val fieldName: String
) {
    REQUEST_ID(fieldName = "requestId"),
    STATUS(fieldName = "status"),
    DURATION_MS(fieldName = "durationMs"),
    REQUEST(fieldName = "request"),
    REQUEST_METHOD(fieldName = "method"),
    REQUEST_PATH(fieldName = "path"),
    REQUEST_URI(fieldName = "uri"),
    REQUEST_PARAMS(fieldName = "params"),
    REQUEST_BODY(fieldName = "body"),
    USER(fieldName = "user"),
    USER_SEQ(fieldName = "seq"),
    CLIENT(fieldName = "client"),
    CLIENT_IP(fieldName = "ip"),
    CLIENT_AGENT(fieldName = "agent"),
    CLIENT_REFERER(fieldName = "referer"),
    ERROR(fieldName = "error"),
    ERROR_CODE(fieldName = "code"),
    ERROR_MESSAGE(fieldName = "message"),
    ERROR_STACK_TRACE(fieldName = "stackTrace")
}
