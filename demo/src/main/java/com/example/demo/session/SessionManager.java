
package com.example.demo.session;

import com.google.cloud.vertexai.generativeai.ChatSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class SessionManager {

    private final Map<String, ManagedSession> sessions = new ConcurrentHashMap<>();
    private static final long TTL_SECONDS = 300;

    public ChatSession create(String sessionId, ChatSession session){
        sessions.put(sessionId, new ManagedSession(session));
        return session;
    }

    public void touch(String sessionId){
        ManagedSession ms = sessions.get(sessionId);
        if(ms != null){
            ms.lastAccess = Instant.now();
        }
    }

    public void destroy(String sessionId){
        ManagedSession removed = sessions.remove(sessionId);
        if(removed != null){
            log.info("event=session_destroyed sessionId={}", sessionId);
        }
    }

    public void cleanup(){
        Instant now = Instant.now();
        sessions.entrySet().removeIf(e -> 
            now.getEpochSecond() - e.getValue().lastAccess.getEpochSecond() > TTL_SECONDS
        );
    }

    private static class ManagedSession {
        ChatSession session;
        Instant lastAccess;

        ManagedSession(ChatSession s){
            this.session = s;
            this.lastAccess = Instant.now();
        }
    }
}
