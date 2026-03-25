
package com.example.demo.service;

import com.example.demo.repository.HistoryRepository;
import com.example.demo.session.SessionManager;
import com.example.demo.stream.StreamRegistry;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.generativeai.ChatSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.Semaphore;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final GeminiGateway gateway;
    private final SessionManager sessionManager;
    private final StreamRegistry streamRegistry;
    private final HistoryRepository historyRepository;

    private final Semaphore semaphore = new Semaphore(100);

    public Flux<String> stream(String sessionId, String msg){

        return Flux.defer(() -> {

            if(!semaphore.tryAcquire()){
                return Flux.just("⚠️ Muitas sessões simultâneas. Tente novamente.");
            }

            return Mono.fromCallable(() ->
                            historyRepository.load(sessionId)
                    )
                    .subscribeOn(Schedulers.boundedElastic())

                    .flatMapMany(history -> {

                        ChatSession session =
                                gateway.createNewSession(history);

                        sessionManager.create(sessionId, session);

                        return gateway.stream(msg, session)

                                .limitRate(32)
                                .timeout(Duration.ofSeconds(30))

                                .doOnSubscribe(sub -> {
                                    Disposable disposable = sub::cancel;
                                    streamRegistry.register(sessionId, disposable);
                                })

                                .doFinally(signal -> {
                                    sessionManager.destroy(sessionId);
                                    semaphore.release();
                                })

                                .doOnComplete(() -> {

                                    List<Content> updated =
                                            session.getHistory();

                                    Mono.fromRunnable(() ->
                                                    historyRepository.save(sessionId, updated)
                                            )
                                            .subscribeOn(Schedulers.boundedElastic())
                                            .subscribe();
                                });
                    });
        });
    }
}