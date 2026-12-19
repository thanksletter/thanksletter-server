package com.thanksletter.storage.memory.core.rollingpaper

import org.springframework.beans.factory.DisposableBean
import org.springframework.data.redis.connection.MessageListener
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.listener.ChannelTopic
import org.springframework.data.redis.listener.RedisMessageListenerContainer
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperRealtimeEventRedisDao(
    private val stringRedisTemplate: StringRedisTemplate,
    redisConnectionFactory: RedisConnectionFactory
) : RollingPaperRealtimeEventRepository, DisposableBean {

    companion object {
        private const val ROLLING_PAPER_REALTIME_CHANNEL = "rolling-paper-realtime"
    }

    private val listenerContainer = RedisMessageListenerContainer().apply {
        setConnectionFactory(redisConnectionFactory)
        afterPropertiesSet()
        start()
    }

    override fun publish(event: String) {
        stringRedisTemplate.convertAndSend(ROLLING_PAPER_REALTIME_CHANNEL, event)
    }

    override fun subscribe(listener: (String) -> Unit) {
        listenerContainer.addMessageListener(
            MessageListener { message, _ -> listener(String(message.body, Charsets.UTF_8)) },
            ChannelTopic(ROLLING_PAPER_REALTIME_CHANNEL)
        )
    }

    override fun destroy() {
        listenerContainer.destroy()
    }
}
