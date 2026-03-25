package com.example.demo.repository;

import com.google.cloud.vertexai.api.Content;

import java.util.List;

public interface HistoryRepository {

    List<Content> load(String sessionId);

    void save(String sessionId, List<Content> history);

}
