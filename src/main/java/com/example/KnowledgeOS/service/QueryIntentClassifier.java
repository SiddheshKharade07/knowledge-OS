package com.example.KnowledgeOS.service;

import com.example.KnowledgeOS.service.RagPipelineService.ChatHistoryMessage;

import java.util.List;

public interface QueryIntentClassifier {

    enum QueryIntent {
        GENERAL_CONVERSATION,
        KNOWLEDGE_QUERY,
        MIXED_QUERY
    }

    QueryIntent classify(String userQuery, List<ChatHistoryMessage> history);
}
