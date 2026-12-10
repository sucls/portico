package com.cycads.uaa.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.serializer.JdkSerializationRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;

/**
 * 会话序列化：使用 JDK 序列化，避免 Jackson 多态白名单拒绝业务主体类型。
 *
 * <p>对称部署下稳定；若需跨版本滚动升级，建议改为带白名单的 Jackson 序列化。</p>
 */
@Configuration(proxyBeanMethods = false)
public class SessionSerializationConfiguration {

    @Bean("springSessionDefaultRedisSerializer")
    public RedisSerializer<Object> springSessionDefaultRedisSerializer() {
        return new JdkSerializationRedisSerializer();
    }
}
