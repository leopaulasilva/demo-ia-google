
package com.example.demo.stream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class StreamRegistry {

    private final Map<String, Disposable> activeStreams = new ConcurrentHashMap<>();

    public void register(String sessionId, Disposable disposable){

        Disposable previous =
                activeStreams.put(sessionId, disposable);

        if(previous != null && !previous.isDisposed()){
            previous.dispose();
            log.warn("event=duplicate_stream_cancelled sessionId={}", sessionId);
        }
    }

    public void complete(String sessionId){
        activeStreams.remove(sessionId);
    }
}
