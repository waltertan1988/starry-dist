package com.walter.starry.security.autoconfigure;

import lombok.extern.slf4j.Slf4j;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.redisson.jcache.configuration.RedissonConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

import java.io.IOException;
import java.net.URL;
import java.util.concurrent.TimeUnit;

/**
 * Redisson相关配置（不采用redisson-spring-boot-starter自动配置的方式）
 * @Author: walter.tan
 * @DateTime: 2023-12-12 23:19:02
 */
@Slf4j
@AutoConfiguration
@AutoConfigureOrder(Ordered.LOWEST_PRECEDENCE)
@ConditionalOnMissingBean(RedissonClient.class)
public class StarryRedissonAutoConfiguration implements AutoCloseable{

    private static final String CONFIG_FILE = "redisson.yml";

    private final RedissonClient redissonClient;

    public StarryRedissonAutoConfiguration() throws IOException {
        URL resource = RedissonConfiguration.class.getClassLoader().getResource(CONFIG_FILE);
        log.info("Reading redisson config file: {}", resource);
        Config config = Config.fromYAML(resource);
        redissonClient = Redisson.create(config);
    }

    @Bean
    @ConditionalOnMissingBean(RedissonClient.class)
    public RedissonClient redissonClient() {
        return redissonClient;
    }

    @Override
    public void close() {
        this.redissonClient.shutdown(0, 60, TimeUnit.SECONDS);
        log.info("Shutdown redissonClient successfully.");
    }
}
