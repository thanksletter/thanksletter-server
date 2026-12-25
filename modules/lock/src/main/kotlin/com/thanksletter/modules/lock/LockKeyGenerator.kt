package com.thanksletter.modules.lock

import java.lang.reflect.Method

internal object LockKeyGenerator {

    const val INVALID_LOCK_MESSAGE = "중복 요청 방지 설정이 올바르지 않습니다."
    private const val KEY_SEPARATOR = ":"

    fun generate(
        distributedLock: DistributedLock,
        arguments: Map<String, Any?>
    ): String {
        val lockKey = findKeyValues(
            distributedLock = distributedLock,
            arguments = arguments
        ).joinToString(separator = KEY_SEPARATOR)
        return "lock:${distributedLock.name}:$lockKey"
    }

    private fun findKeyValues(
        distributedLock: DistributedLock,
        arguments: Map<String, Any?>
    ): List<Any> {
        if (distributedLock.fixedKey.isNotEmpty()) {
            return listOf(distributedLock.fixedKey)
        }
        check(value = distributedLock.keys.isNotEmpty()) { INVALID_LOCK_MESSAGE }
        val keyValues = distributedLock.keys.map { key ->
            findKeyValue(
                key = key,
                arguments = arguments
            )
        }
        return if (distributedLock.sorted) sortNumbers(keyValues = keyValues) else keyValues
    }

    private fun findKeyValue(
        key: String,
        arguments: Map<String, Any?>
    ): Any {
        val keyValue = if (arguments.containsKey(key = key)) {
            arguments[key]
        } else {
            findPropertyValue(
                propertyName = key,
                targets = arguments.values.filterNotNull()
            )
        }
        return checkNotNull(value = keyValue) { INVALID_LOCK_MESSAGE }
    }

    private fun findPropertyValue(
        propertyName: String,
        targets: List<Any>
    ): Any? {
        val propertyValues = targets.flatMap { target ->
            target.javaClass.methods
                .filter {
                    isGetter(
                        method = it,
                        propertyName = propertyName
                    )
                }
                .map { it.invoke(target) }
        }
        check(value = propertyValues.size == 1) { INVALID_LOCK_MESSAGE }
        return propertyValues.single()
    }

    private fun isGetter(
        method: Method,
        propertyName: String
    ): Boolean {
        val getterName = "get${propertyName.replaceFirstChar { it.uppercaseChar() }}"
        return method.parameterCount == 0
                && (method.name == propertyName || method.name == getterName)
    }

    private fun sortNumbers(keyValues: List<Any>): List<Long> {
        return keyValues
            .map { checkNotNull(value = it as? Long) { INVALID_LOCK_MESSAGE } }
            .sorted()
    }
}
