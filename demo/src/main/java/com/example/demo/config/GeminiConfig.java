package com.example.demo.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.generativeai.ContentMaker;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.util.Collections;

@Configuration
public class GeminiConfig {

    @Value("${google.cloud.credentials.location}")
    private Resource credentialsResource;

    private final String projectId = "pure-quasar-491203-u2";
    private final String location = "southamerica-east1";

    @Bean
    public VertexAI vertexAI() throws IOException {
        // Carrega as credenciais do JSON enviado
        GoogleCredentials credentials = GoogleCredentials.fromStream(credentialsResource.getInputStream())
                .createScoped(Collections.singletonList("https://www.googleapis.com/auth/cloud-platform"));

        return new VertexAI.Builder()
                .setProjectId(projectId)
                .setLocation(location)
                .setCredentials(credentials)
                .setApiEndpoint(location + "-aiplatform.googleapis.com")
                .build();
    }

    @Bean
    public GenerativeModel generativeModel(VertexAI vertexAI) {
        return new GenerativeModel.Builder()
                .setModelName("gemini-2.5-flash")
                .setVertexAi(vertexAI)
                .setSystemInstruction(ContentMaker.fromString(
                        "Você é um assistente prestativo que fala apenas em Português do Brasil. " +
                                "Responda de forma clara e objetiva."
                )) // Método na linha 156 do seu código
                .build();
    }
}