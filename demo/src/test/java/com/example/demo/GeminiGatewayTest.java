package com.example.demo;

import com.example.demo.service.GeminiGateway;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.generativeai.ChatSession;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeminiGatewayTest {

    @Mock
    private GenerativeModel model;

    @Mock
    private ChatSession chatSession;

    @InjectMocks
    private GeminiGateway geminiGateway;

    @Test
    @DisplayName("Deve criar nova sessão injetando a lista de histórico do Redis")
    void deveCriarNovaSessaoCorretamenteComHistorico() {
        // Preparação: Mockando startChat(List<Content>)
        List<Content> history = Collections.emptyList();
        when(model.startChat()).thenReturn(chatSession);

        // Execução
        ChatSession session = geminiGateway.createNewSession(history);

        // Validação técnica de Arquiteto
        assertNotNull(session, "A sessão não deve ser nula para garantir a continuidade do contexto");
    }

    @Test
    @DisplayName("Deve propagar erro reativo quando a SDK do Google falha")
    void deveLidarComErroNoStreamQuandoSDKFalha() throws IOException {
        String input = "Teste de erro de conexão";

        // Simula falha na abertura do canal gRPC/Stream
        when(chatSession.sendMessageStream(anyString()))
                .thenThrow(new RuntimeException("Erro de conexão com Vertex AI"));

        // O StepVerifier valida que o erro flui pelo pipeline reativo sem travar a thread
        StepVerifier.create(geminiGateway.stream(input, chatSession))
                .expectErrorMatches(throwable -> throwable instanceof RuntimeException &&
                        throwable.getMessage().contains("Erro de conexão"))
                .verify();
    }
}