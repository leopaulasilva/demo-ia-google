package com.example.demo;

import com.example.demo.service.ChatMemoryService;
import com.example.demo.service.ChatService;
import com.example.demo.service.GeminiGateway;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.generativeai.ChatSession;
import com.google.cloud.vertexai.generativeai.ContentMaker;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
class ChatMemoryServiceTest {

    @Mock
    private GeminiGateway geminiGateway;

    @Mock
    private ChatMemoryService memoryService;

    @Mock
    private ChatSession chatSession;

    @InjectMocks
    private ChatService chatService;

    @Test
    void deveRecuperarHistoricoEPowerSessao() {
        String sessionId = "user-123";
        String pergunta = "Qual foi minha última dúvida?";

        // 1. Simula histórico vindo do Redis
        Content msgAntiga = ContentMaker.fromString("Como usar Java 21?");
        when(memoryService.getHistory(sessionId)).thenReturn(Flux.just(msgAntiga));

        // 2. Simula o gateway criando a sessão COM o histórico
        when(geminiGateway.createNewSession(anyList())).thenReturn(chatSession);

        // 3. Simula a resposta da IA
        when(geminiGateway.stream(eq(pergunta), eq(chatSession)))
                .thenReturn(Flux.just("Sua última dúvida foi sobre Java."));

        // 4. Mocks para o saveMessage (usamos leniency ou stubbing conforme necessário)
        when(memoryService.saveMessage(anyString(), anyString(), anyString()))
                .thenReturn(Mono.empty());

        // EXECUÇÃO E VALIDAÇÃO
        StepVerifier.create(chatService.stream(sessionId, pergunta))
                .expectNext("Sua última dúvida foi sobre Java.")
                .verifyComplete();

        // Garante que o histórico foi buscado no Redis
        verify(memoryService).getHistory(sessionId);

        // Garante que a sessão foi criada passando uma lista de histórico
        verify(geminiGateway).createNewSession(argThat(list -> !list.isEmpty()));

        // Garante que a nova interação foi salva
        verify(memoryService, atLeastOnce()).saveMessage(eq(sessionId), anyString(), anyString());
    }
}
