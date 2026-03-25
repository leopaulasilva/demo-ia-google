package com.example.demo;

import com.example.demo.service.ChatMemoryService;
import com.example.demo.service.ChatService;
import com.example.demo.service.GeminiGateway;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.generativeai.ChatSession;
import com.google.cloud.vertexai.generativeai.ContentMaker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private GeminiGateway geminiGateway;

    @Mock
    private ChatMemoryService memoryService;

    @Mock
    private ChatSession chatSession;

    @InjectMocks
    private ChatService chatService;

    @Test
    void deveProcessarConversaComSucessoEGravarNoRedis() {
        String sessionId = "user-123";
        String pergunta = "Como funciona o Java 21?";

        // Simula histórico vazio vindo do Redis
        when(memoryService.getHistory(sessionId)).thenReturn(Flux.empty());

        // Simula a criação da sessão (que agora recebe List<Content>)
        when(geminiGateway.createNewSession(anyList())).thenReturn(chatSession);

        // Simula o Gemini enviando a resposta em partes
        Flux<String> respostaSimulada = Flux.just("Java 21 ", "é ", "LTS.");
        when(geminiGateway.stream(eq(pergunta), eq(chatSession))).thenReturn(respostaSimulada);

        // Simula a gravação no Redis (importante para não dar NullPointerException no subscribe)
        when(memoryService.saveMessage(anyString(), anyString(), anyString())).thenReturn(Mono.empty());

        // Execução com StepVerifier
        StepVerifier.create(chatService.stream(sessionId, pergunta))
                .expectNext("Java 21 ")
                .expectNext("é ")
                .expectNext("LTS.")
                .verifyComplete();

        // Verificações
        verify(memoryService).getHistory(sessionId); // Buscou histórico
        verify(geminiGateway).createNewSession(anyList()); // Criou sessão com histórico
        verify(memoryService, atLeast(2)).saveMessage(eq(sessionId), anyString(), anyString()); // Salvou pergunta e resposta
    }

    @Test
    void deveInjetarHistoricoNaSessaoQuandoExistir() {
        String sessionId = "user-123";
        Content historicoAntigo = ContentMaker.fromString("Pergunta anterior");

        // Simula que já existe algo no Redis
        when(memoryService.getHistory(sessionId)).thenReturn(Flux.just(historicoAntigo));
        when(geminiGateway.createNewSession(anyList())).thenReturn(chatSession);
        when(geminiGateway.stream(anyString(), any())).thenReturn(Flux.just("Resposta"));
        when(memoryService.saveMessage(anyString(), anyString(), anyString())).thenReturn(Mono.empty());

        chatService.stream(sessionId, "Nova pergunta").collectList().block();

        // Verifica se a lista passada para createNewSession continha o histórico do Redis
        verify(geminiGateway).createNewSession(argThat(list -> list.contains(historicoAntigo)));
    }
}