package com.sgms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

@SpringBootTest
public class RedisTest {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Test
    public void testRedisConnection() {
        // 1. Store Data
        String key = "test:connection:db2";
        String value = "Hello Redis DB 2";
        redisTemplate.opsForValue().set(key, value);
        System.out.println("成功写入数据到 Redis: " + key + " = " + value);

        // 2. Read Data
        String retrievedValue = redisTemplate.opsForValue().get(key);
        System.out.println("从 Redis 读取数据: " + retrievedValue);

        // 3. Verify
        if (value.equals(retrievedValue)) {
            System.out.println("Redis 测试通过！当前使用的是配置文件中指定的数据库。");
        } else {
            System.err.println("Redis 测试失败！读取的数据不匹配。");
        }
    }
}
