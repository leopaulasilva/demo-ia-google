package com.example.demo.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.google.api.gax.rpc.ResourceExhaustedException;
import com.google.api.gax.rpc.UnauthenticatedException;
import com.google.api.gax.rpc.ApiException;

import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    // Erro de Cota Excedida (Gemini)
    @ExceptionHandler(ResourceExhaustedException.class)
    public ResponseEntity<Object> handleRateLimit(ResourceExhaustedException ex) {
        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Map.of(
                        "error", "Limite atingido",
                        "message", "A cota gratuita do Gemini foi excedida. Aguarde um minuto antes de tentar novamente."
                ));
    }

    // Erro de Autenticação / API Key inválida (Gemini)
    @ExceptionHandler(UnauthenticatedException.class)
    public ResponseEntity<Object> handleAuthError(UnauthenticatedException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of(
                        "error", "Chave Inválida",
                        "message", "A API Key do Gemini não foi reconhecida ou expirou."
                ));
    }

    // Erro genérico da API do Google
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleGoogleApiError(ApiException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(Map.of(
                        "error", "Erro na API do Google",
                        "message", ex.getMessage()
                ));
    }

    // Fallback para qualquer outro erro inesperado
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGenericError(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "Erro Interno",
                        "message", "Ocorreu um imprevisto: " + ex.getMessage()
                ));
    }
}