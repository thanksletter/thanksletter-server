package com.thanksletter.support.log

import com.fasterxml.jackson.core.JsonFactory
import com.fasterxml.jackson.core.JsonGenerator
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.core.JsonToken.END_OBJECT
import com.fasterxml.jackson.core.JsonToken.FIELD_NAME
import com.fasterxml.jackson.core.JsonToken.START_OBJECT
import com.fasterxml.jackson.core.JsonToken.VALUE_NULL
import com.fasterxml.jackson.core.JsonToken.VALUE_STRING
import com.thanksletter.support.log.MaskingType.LENGTH_ONLY
import java.io.ByteArrayOutputStream

object LogMasker {

    private const val MASK = "***"
    private val jsonFactory = JsonFactory()

    fun maskJson(json: ByteArray): String? {
        val output = ByteArrayOutputStream(json.size)
        return try {
            jsonFactory.createParser(json).use { parser ->
                jsonFactory.createGenerator(output).use { generator ->
                    writeMaskedObject(
                        parser = parser,
                        generator = generator
                    )
                }
            }
            output.toString(Charsets.UTF_8).ifEmpty { null }
        } catch (_: JsonProcessingException) {
            null
        }
    }

    fun maskValue(
        name: String,
        value: String
    ): String {
        val maskingField = MaskingField.findByFieldName(fieldName = name) ?: return value
        return createMask(
            maskingField = maskingField,
            length = value.length
        )
    }

    private fun writeMaskedObject(
        parser: JsonParser,
        generator: JsonGenerator
    ) {
        if (parser.nextToken() != START_OBJECT) {
            return
        }
        generator.copyCurrentEvent(parser)
        while (parser.nextToken() != END_OBJECT || !parser.parsingContext.inRoot()) {
            generator.copyCurrentEvent(parser)
            if (parser.currentToken() == FIELD_NAME) {
                writeMaskedValue(
                    parser = parser,
                    generator = generator
                )
            }
        }
        generator.copyCurrentEvent(parser)
    }

    private fun writeMaskedValue(
        parser: JsonParser,
        generator: JsonGenerator
    ) {
        val maskingField = MaskingField.findByFieldName(fieldName = parser.currentName()) ?: return
        val token = parser.nextToken()
        if (token == VALUE_NULL) {
            generator.writeNull()
            return
        }
        val mask = createMask(
            maskingField = maskingField,
            length = if (token == VALUE_STRING) parser.textLength else null
        )
        generator.writeString(mask)
        parser.skipChildren()
    }

    private fun createMask(
        maskingField: MaskingField,
        length: Int?
    ): String {
        if (maskingField.maskingType == LENGTH_ONLY && length != null) {
            return "$MASK(${length}자)"
        }
        return MASK
    }
}
