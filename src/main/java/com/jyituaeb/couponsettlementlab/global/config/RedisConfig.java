package com.jyituaeb.couponsettlementlab.global.config;

import org.springframework.context.annotation.Configuration;

// StringRedisTemplate는 Spring Boot가 spring.data.redis 설정을 보고
// 자동으로 빈을 만들어 주므로 지금 당장 별도 커스텀 빈을 넣지 않아도 동작
// 커넥션 풀이나 직렬화/타임아웃 옵션을 세밀하게 제어하고 싶을 때 추가로 ㄱㄱ
@Configuration
public class RedisConfig {
}
