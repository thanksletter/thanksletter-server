package com.thanksletter.storage.memory.core.rollingpaper

import java.util.concurrent.Executors
import org.springframework.beans.factory.DisposableBean
import org.springframework.data.redis.connection.MessageListener
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.listener.ChannelTopic
import org.springframework.data.redis.listener.RedisMessageListenerContainer
import org.springframework.scheduling.concurrent.ConcurrentTaskExecutor
import org.springframework.scheduling.concurrent.CustomizableThreadFactory
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperCursorEventRedisDao(
    private val stringRedisTemplate: StringRedisTemplate,
    redisConnectionFactory: RedisConnectionFactory
) : RollingPaperCursorEventRepository, DisposableBean {

    companion object {
        private const val ROLLING_PAPER_CURSOR_CHANNEL = "rolling-paper-cursor"
        private const val EVENT_THREAD_NAME_PREFIX = "rolling-paper-cursor-event-"
    }

    private val eventExecutor = Executors.newSingleThreadExecutor(CustomizableThreadFactory(EVENT_THREAD_NAME_PREFIX))

    private val listenerContainer = RedisMessageListenerContainer().apply {
        setConnectionFactory(redisConnectionFactory)
        setTaskExecutor(ConcurrentTaskExecutor(eventExecutor))
        afterPropertiesSet()
        start()
    }

    override fun publish(event: String) {
        stringRedisTemplate.convertAndSend(ROLLING_PAPER_CURSOR_CHANNEL, event)
    }

    override fun subscribe(listener: (String) -> Unit) {
        listenerContainer.addMessageListener(
            MessageListener { message, _ -> listener(String(message.body, Charsets.UTF_8)) },
            ChannelTopic(ROLLING_PAPER_CURSOR_CHANNEL)
        )
    }

    override fun destroy() {
        listenerContainer.destroy()
        eventExecutor.shutdownNow()
    }
}
