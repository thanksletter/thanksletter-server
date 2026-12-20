package com.thanksletter.app.test.rollingpaper.integrationtest

import java.net.http.WebSocket
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class MessageListener : WebSocket.Listener {

    val closedStatusCode = CompletableFuture<Int>()

    private val messages = LinkedBlockingQueue<String>()

    private val partialMessage = StringBuilder()

    fun receive(timeout: Duration): String? {
        return messages.poll(timeout.toMillis(), TimeUnit.MILLISECONDS)
    }

    override fun onText(
        webSocket: WebSocket,
        data: CharSequence,
        last: Boolean
    ): CompletionStage<*>? {
        partialMessage.append(data)
        if (last) {
            messages.add(partialMessage.toString())
            partialMessage.setLength(0)
        }
        webSocket.request(1)
        return null
    }

    override fun onClose(
        webSocket: WebSocket,
        statusCode: Int,
        reason: String
    ): CompletionStage<*>? {
        closedStatusCode.complete(statusCode)
        return null
    }
}
