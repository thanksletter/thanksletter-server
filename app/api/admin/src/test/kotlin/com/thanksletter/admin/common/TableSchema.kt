package com.thanksletter.admin.common

import java.nio.file.Files
import java.nio.file.Path

object TableSchema {

    private const val SCHEMA_FILE_NAME = "schema.sql"
    private const val SECRET_SCHEMA_FILE_PATH = "secret/server/schema.sql"
    private const val SETTINGS_FILE_NAME = "settings.gradle.kts"
    private const val STATEMENT_END = ";"

    fun readCreateTableStatements(tableNames: List<String>): List<String> {
        val schema = Files.readString(findSchemaPath())
        val statements = tableNames.map {
            findCreateTableStatement(
                schema = schema,
                tableName = it
            )
        }
        return statements
    }

    private fun findSchemaPath(): Path {
        val rootPath = generateSequence(seed = Path.of("").toAbsolutePath()) { it.parent }
            .firstOrNull {
                Files.exists(
                    Path.of(
                        it.toString(),
                        SETTINGS_FILE_NAME
                    )
                )
            }
        checkNotNull(value = rootPath) { "프로젝트 최상위 폴더를 찾지 못했습니다." }
        val schemaPath = listOf(SCHEMA_FILE_NAME, SECRET_SCHEMA_FILE_PATH)
            .map {
                Path.of(
                    rootPath.toString(),
                    it
                )
            }
            .firstOrNull { Files.exists(it) }
        checkNotNull(value = schemaPath) { "테이블 정의 파일이 없어 테스트 테이블을 생성할 수 없습니다." }
        return schemaPath
    }

    private fun findCreateTableStatement(
        schema: String,
        tableName: String
    ): String {
        val pattern = Regex(
            pattern = "CREATE TABLE IF NOT EXISTS $tableName \\(.*?;\\s*$",
            options = setOf(
                RegexOption.DOT_MATCHES_ALL,
                RegexOption.MULTILINE
            )
        )
        val statement = pattern.find(input = schema)?.value
        checkNotNull(value = statement) { "테이블 정의 파일에 $tableName 테이블 정의가 없습니다." }
        return statement.trim().removeSuffix(suffix = STATEMENT_END)
    }
}
