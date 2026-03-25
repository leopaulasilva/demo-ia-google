
package com.example.demo.service;

import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.generativeai.ChatSession;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.ResponseHandler;
import com.google.cloud.vertexai.generativeai.ResponseStream;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;
import reactor.util.retry.Retry;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
public class GeminiGateway {

    private final GenerativeModel model;
    private final MeterRegistry meterRegistry;

    public GeminiGateway(GenerativeModel model,
                         MeterRegistry meterRegistry) {
        this.model = model;
        this.meterRegistry = meterRegistry;
    }

    @CircuitBreaker(name = "geminiStream", fallbackMethod = "fallbackStream")
    public Flux<String> stream(String input, ChatSession chatSession) {

        Timer.Sample sample = Timer.start(meterRegistry);

        return Flux.defer(() -> {

                    ResponseStream<GenerateContentResponse> responseStream = null;
                    try {
                        responseStream = chatSession.sendMessageStream(input);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }

                    return Flux.fromIterable(responseStream)
                            .map(resp -> {
                                try {
                                    return ResponseHandler.getText(resp);
                                } catch (Exception chunkError) {

                                    log.warn("event=chunk_parse_error msg={}",
                                            chunkError.getMessage());

                                    return "";
                                }
                            })
                            .filter(t -> !t.isBlank())
                            .subscribeOn(Schedulers.boundedElastic());

                })

                // ✅ RETRY EXPONENCIAL INTELIGENTE (ANTES DO PRIMEIRO CHUNK)
                .retryWhen(
                        Retry.backoff(3, Duration.ofMillis(300))
                                .maxBackoff(Duration.ofSeconds(3))
                                .filter(this::isTransientError)
                                .doBeforeRetry(sig ->
                                        log.warn(
                                                "event=retry_llm attempt={} reason={}",
                                                sig.totalRetries() + 1,
                                                sig.failure().toString()
                                        )
                                )
                )

                // ✅ TIMEOUT REATIVO
                .timeout(Duration.ofSeconds(25))

                // ✅ LOG E MÉTRICA FINAL
                .doFinally(signal -> {

                    sample.stop(
                            meterRegistry.timer(
                                    "llm.stream.latency",
                                    "signal", signal.name()
                            )
                    );

                    log.info(
                            "event=llm_stream_finished signal={}",
                            signal
                    );

                });
    }

    // ================= FALLBACK =================

    private Flux<String> fallbackStream(String input,
                                        ChatSession session,
                                        Throwable ex) {

        log.error(
                "event=llm_fallback_triggered reason={}",
                ex.toString()
        );

        meterRegistry.counter(
                "llm.stream.fallback"
        ).increment();

        return Flux.just(
                "⚠️ Estou com instabilidade para responder agora. Tente novamente em instantes."
        );
    }

    // ================= TRANSIENT ERROR =================

    private boolean isTransientError(Throwable ex) {

        if (ex instanceof TimeoutException) return true;

        String msg = ex.getMessage();

        if (msg == null) return false;

        return msg.contains("UNAVAILABLE")
                || msg.contains("DEADLINE_EXCEEDED")
                || msg.contains("connection reset")
                || msg.contains("5");
    }

    public ChatSession createNewSession(List<Content> history) {

        ChatSession session = model.startChat();

        if (history != null && !history.isEmpty()) {
            session.setHistory(history);
        }

        return session;
    }
}
