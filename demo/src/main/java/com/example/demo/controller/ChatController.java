package com.example.demo.controller;

import com.example.demo.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * Streaming SSE endpoint
     */
    @GetMapping(
            value = "/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> stream(
            @RequestParam String msg,
            @RequestParam(defaultValue = "default-user") String sessionId
    ) {

        log.info(
                "event=stream_request_received sessionId={} msgLength={}",
                sessionId,
                msg.length()
        );

        return chatService.stream(sessionId, msg)

                .doOnCancel(() ->
                        log.warn(
                                "event=client_closed_connection sessionId={}",
                                sessionId
                        )
                )

                .doOnError(e ->
                        log.error(
                                "event=controller_stream_error sessionId={} error={}",
                                sessionId,
                                e.toString()
                        )
                )

                .doOnComplete(() ->
                        log.info(
                                "event=controller_stream_completed sessionId={}",
                                sessionId
                        )
                );
    }
}