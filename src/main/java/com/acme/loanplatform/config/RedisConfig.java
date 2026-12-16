package com.acme.loanplatform.config;

import com.acme.loanplatform.loan.dto.LoanResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, LoanResponse> loanResponseRedisTemplate(
            RedisConnectionFactory connectionFactory
    ) {
        RedisTemplate<String, LoanResponse> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new JacksonJsonRedisSerializer<>(LoanResponse.class));
        template.afterPropertiesSet();
        return template;
    }
}
