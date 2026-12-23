package com.walter.starry.security.base.config;

import com.walter.starry.common.constant.MqConstant;
import com.walter.starry.security.base.listener.redis.RedisSubscribe;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;

/**
 * @author: walter.tan
 * @datetime: 2023/9/6 22:32
 */
@Slf4j
@Configuration
public class RedisConfig {
    @Autowired
    private ConfigurableEnvironment environment;
    @Autowired
    private List<MessageListener> messageListenerList;

    @Bean
    @ConditionalOnMissingBean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory){
        StringRedisTemplate template = new StringRedisTemplate(factory);
        template.setConnectionFactory(factory);
        return template;
    }

    /**
     * 配置Redis消息监听
     * @param connectionFactory
     * @param executor
     * @return
     */
    @Bean
    @ConditionalOnProperty(name = MqConstant.Redis.CONDITIONAL_ON_PROP, havingValue = "true")
    RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory, @Qualifier("redisSubscribeVirtualThreadTaskExecutor") ExecutorService executor) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.setTaskExecutor(executor);

        for (MessageListener messageListener : messageListenerList) {
            RedisSubscribe redisSubscribe = AnnotationUtils.findAnnotation(messageListener.getClass(), RedisSubscribe.class);
            if(Objects.isNull(redisSubscribe)){
                log.warn("@{} is missing and skip adding MessageListener: {}", RedisSubscribe.class.getSimpleName(), messageListener.getClass().getName());
                continue;
            }

            String topic = redisSubscribe.topic().name();
            String namespace = environment.resolvePlaceholders(redisSubscribe.namespace());
            container.addMessageListener(messageListener, ChannelTopic.of(this.getChannelName(namespace, topic)));
        }

        return container;
    }

    /**
     * 获取订阅消息的channel名称
     * @param namespace
     * @param topic
     * @return
     */
    public String getChannelName(String namespace, String topic){
        return StringUtils.isBlank(namespace) ? topic : String.format("%s:%s", namespace, topic);
    }
}
