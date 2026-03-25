package com.example.demo.service;

import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.generativeai.ContentMaker;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
public class ChatMemoryService {

    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private static final String PREFIX = "chat:history:";
    private static final Duration SESSION_TTL = Duration.ofHours(2);

    public ChatMemoryService(ReactiveRedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Mono<Void> saveMessage(String sessionId, String role, String text) {
        String key = PREFIX + sessionId;
        String entry = role + ": " + text;

        return redisTemplate.opsForList()
                .rightPush(key, entry)
                .then(redisTemplate.expire(key, SESSION_TTL))
                .then();
    }

    public Flux<Content> getHistory(String sessionId) {
        return redisTemplate.opsForList()
                .range(PREFIX + sessionId, 0, -1)
                .map(entry -> {
                    if (entry.startsWith("user: ")) {
                        // Role padrão "user"
                        return ContentMaker.fromString(entry.replace("user: ", ""));
                    } else {
                        return Content.newBuilder()
                                .setRole("model")
                                .addParts(com.google.cloud.vertexai.api.Part.newBuilder()
                                        .setText(entry.replace("ai: ", ""))
                                        .build())
                                .build();
                    }
                });
    }

    public Mono<Boolean> clearMemory(String sessionId) {
        return redisTemplate.delete(PREFIX + sessionId)
                .map(count -> count > 0);
    }
}