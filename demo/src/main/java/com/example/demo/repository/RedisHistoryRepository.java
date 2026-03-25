package com.example.demo.repository;

import com.google.cloud.vertexai.api.Content;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Slf4j
@Repository
@RequiredArgsConstructor
public class RedisHistoryRepository implements HistoryRepository {

    private final ReactiveStringRedisTemplate redis;

    private static final Duration TTL = Duration.ofMinutes(30);

    @Override
    public List<Content> load(String sessionId) {

        String key = "chat:history:" + sessionId;

        String json = redis.opsForValue()
                .get(key)
                .block();

        if (json == null) {
            return Collections.emptyList();
        }

        return deserialize(json);
    }

    @Override
    public void save(String sessionId, List<Content> history) {

        String key = "chat:history:" + sessionId;

        String json = serialize(history);

        redis.opsForValue()
                .set(key, json, TTL)
                .subscribe();

    }

    private List<Content> deserialize(String json) {
        // usar ObjectMapper
        return List.of();
    }

    private String serialize(List<Content> history) {
        return "{}";
    }
}
