package com.example.KnowledgeOS.service.impl;

import com.example.KnowledgeOS.dto.RagResponse;
import com.example.KnowledgeOS.service.GenerationService;
import com.example.KnowledgeOS.service.HybridRetrievalService;
import com.example.KnowledgeOS.service.QueryIntentClassifier;
import com.example.KnowledgeOS.service.RagPipelineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class RagPipelineServiceImpl implements RagPipelineService {

    private final HybridRetrievalService hybridRetrievalService;
    private final GenerationService generationService;
    private final com.example.KnowledgeOS.service.ContextBuilder contextBuilder;
    private final QueryIntentClassifier intentClassifier;
    private final ChatClient chatClient;

    @Override
    public RagResponse query(String userQuery) {
        return query(userQuery, List.of());
    }

    @Override
    public RagResponse query(String userQuery, List<ChatHistoryMessage> history) {
        QueryIntentClassifier.QueryIntent intent = intentClassifier.classify(userQuery, history);
        log.info("Detected intent: {} | Classification confidence: N/A", intent);
        return queryWithIntent(userQuery, history, intent);
    }

    @Override
    public Flux<RagStreamEvent> queryStream(String userQuery) {
        return queryStream(userQuery, List.of());
    }

    @Override
    public Flux<RagStreamEvent> queryStream(String userQuery, List<ChatHistoryMessage> history) {
        QueryIntentClassifier.QueryIntent intent = intentClassifier.classify(userQuery, history);
        log.info("Detected intent: {} | Classification confidence: N/A", intent);
        return queryStreamWithIntent(userQuery, history, intent);
    }

    @Override
    public RagResponse queryWithIntent(String userQuery, List<ChatHistoryMessage> history, QueryIntentClassifier.QueryIntent intent) {
        if (intent == null) {
            intent = intentClassifier.classify(userQuery, history);
        }
        if (intent == QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION) {
            return handleGeneralConversation(userQuery, history);
        }
        if (intent == QueryIntentClassifier.QueryIntent.MIXED_QUERY) {
            return handleMixedQuery(userQuery, history);
        }
        return handleKnowledgeQuery(userQuery, history);
    }

    @Override
    public Flux<RagStreamEvent> queryStreamWithIntent(String userQuery, List<ChatHistoryMessage> history, QueryIntentClassifier.QueryIntent intent) {
        if (intent == null) {
            intent = intentClassifier.classify(userQuery, history);
        }
        if (intent == QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION) {
            return handleGeneralConversationStream(userQuery, history);
        }
        if (intent == QueryIntentClassifier.QueryIntent.MIXED_QUERY) {
            return handleMixedQueryStream(userQuery, history);
        }
        return handleKnowledgeQueryStream(userQuery, history);
    }

    private RagResponse handleGeneralConversation(String userQuery, List<ChatHistoryMessage> history) {
        String answer = answerGeneral(userQuery, history, false);
        return new RagResponse(userQuery, answer, List.of(), List.of(), null);
    }

    private Flux<RagStreamEvent> handleGeneralConversationStream(String userQuery, List<ChatHistoryMessage> history) {
        log.info("Query received: '{}' | Selected execution path: GENERAL_CONVERSATION | RAG retrieval was executed: false", userQuery);
        log.info("Content streaming started for GENERAL_CONVERSATION");
        Flux<String> content = answerGeneralStream(userQuery, history);
        return content
                .map(chunk -> new RagStreamEvent("content", chunk, null))
                .concatWith(Flux.just(new RagStreamEvent("citations", null, List.of()), new RagStreamEvent("done", null, null)));
    }

    private RagResponse handleMixedQuery(String userQuery, List<ChatHistoryMessage> history) {
        String retrievalQuery = rewriteQueryForRetrieval(userQuery, history);
        HybridRetrievalService.RetrievalResult retrievalResult = hybridRetrievalService.retrieve(retrievalQuery);
        if (retrievalResult.getTopChunks() == null || retrievalResult.getTopChunks().isEmpty()) {
            String answer = answerGeneral(userQuery, history, true);
            return new RagResponse(userQuery, answer, List.of(), List.of(), retrievalResult.getDebugInfo());
        }
        com.example.KnowledgeOS.service.ContextBuilder.BuiltContext builtContext = contextBuilder.buildContext(retrievalResult.getTopChunks());
        List<ChatHistoryMessage> merged = mergeHistoryWithContext(history, builtContext.getFormattedContext());
        String answer = generationService.generateAnswer(userQuery, retrievalResult.getTopChunks(), retrievalResult, merged).answer();
        return new RagResponse(userQuery, answer, builtContext.getCitations(), retrievalResult.getTopChunks(), retrievalResult.getDebugInfo());
    }

    private Flux<RagStreamEvent> handleMixedQueryStream(String userQuery, List<ChatHistoryMessage> history) {
        String retrievalQuery = rewriteQueryForRetrieval(userQuery, history);
        HybridRetrievalService.RetrievalResult retrievalResult = hybridRetrievalService.retrieve(retrievalQuery);
        if (retrievalResult.getTopChunks() == null || retrievalResult.getTopChunks().isEmpty()) {
            Flux<String> content = answerGeneralStream(userQuery, history);
            return content
                    .map(chunk -> new RagStreamEvent("content", chunk, null))
                    .concatWith(Flux.just(new RagStreamEvent("citations", null, List.of()), new RagStreamEvent("done", null, retrievalResult.getDebugInfo())));
        }
        com.example.KnowledgeOS.service.ContextBuilder.BuiltContext builtContext = contextBuilder.buildContext(retrievalResult.getTopChunks());
        List<ChatHistoryMessage> merged = mergeHistoryWithContext(history, builtContext.getFormattedContext());
        Flux<String> contentStream = generationService.generateAnswerStream(userQuery, retrievalResult.getTopChunks(), retrievalResult, merged);
        return contentStream
                .map(chunk -> new RagStreamEvent("content", chunk, null))
                .concatWith(Flux.just(new RagStreamEvent("citations", null, builtContext.getCitations()), new RagStreamEvent("done", null, retrievalResult.getDebugInfo())));
    }

    private RagResponse handleKnowledgeQuery(String userQuery, List<ChatHistoryMessage> history) {
        log.info("Query received: '{}' | Selected execution path: KNOWLEDGE_QUERY | RAG retrieval will be executed", userQuery);
        String retrievalQuery = rewriteQueryForRetrieval(userQuery, history);
        HybridRetrievalService.RetrievalResult retrievalResult = hybridRetrievalService.retrieve(retrievalQuery);
        int chunkCount = retrievalResult.getTopChunks() == null ? 0 : retrievalResult.getTopChunks().size();
        log.info("Number of retrieved chunks: {} | Context passed to generation: {}", chunkCount, chunkCount > 0);
        return generationService.generateAnswer(userQuery, retrievalResult.getTopChunks(), retrievalResult, history);
    }

    private Flux<RagStreamEvent> handleKnowledgeQueryStream(String userQuery, List<ChatHistoryMessage> history) {
        log.info("Query received: '{}' | Selected execution path: KNOWLEDGE_QUERY | RAG retrieval will be executed", userQuery);
        String retrievalQuery = rewriteQueryForRetrieval(userQuery, history);
        HybridRetrievalService.RetrievalResult retrievalResult = hybridRetrievalService.retrieve(retrievalQuery);
        int chunkCount = retrievalResult.getTopChunks() == null ? 0 : retrievalResult.getTopChunks().size();
        log.info("Number of retrieved chunks: {} | Context passed to generation: {}", chunkCount, chunkCount > 0);
        if (retrievalResult.getTopChunks() == null || retrievalResult.getTopChunks().isEmpty()) {
            return Flux.just(
                    new RagStreamEvent("content", "I'm sorry, but no relevant document context was found to answer your question.", null),
                    new RagStreamEvent("citations", null, List.of()),
                    new RagStreamEvent("done", null, null)
            );
        }
        com.example.KnowledgeOS.service.ContextBuilder.BuiltContext builtContext = contextBuilder.buildContext(retrievalResult.getTopChunks());
        log.info("Content streaming started for KNOWLEDGE_QUERY");
        Flux<String> contentStream = generationService.generateAnswerStream(userQuery, retrievalResult.getTopChunks(), retrievalResult, history);
        return contentStream
                .map(chunk -> new RagStreamEvent("content", chunk, null))
                .concatWith(Flux.just(
                        new RagStreamEvent("citations", null, builtContext.getCitations()),
                        new RagStreamEvent("done", null, retrievalResult.getDebugInfo())
                ));
    }

    private String answerGeneral(String userQuery, List<ChatHistoryMessage> history, boolean mixed) {
        String lower = userQuery == null ? "" : userQuery.toLowerCase(Locale.ROOT);
        if (lower.contains("what was my last question") || lower.contains("my last question")) {
            String lastUser = findLastUserQuestion(history);
            if (lastUser != null && !lastUser.isBlank()) {
                return "Your last question was: " + lastUser;
            }
            return "I don't see a previous user question in this conversation yet.";
        }
        String system = "You are KnowledgeOS Assistant, a helpful enterprise AI assistant. " +
                "Always prioritize and answer ONLY the CURRENT USER QUESTION. " +
                "Previous messages in conversation history are provided strictly for context to resolve references (it, that, this, they, previous, earlier). " +
                "Do not repeat previous questions or answers unless the user explicitly asks for them. " +
                "Do not confuse historical messages with the current question. " +
                (mixed ? "If relevant, you may use both conversation history and any provided document context. Be clear about sources when asked." : "Do not claim document citations unless document context was provided. ") +
                "Do not fabricate document details. Answer naturally and concisely.";
        String userPrompt = buildGeneralPrompt(userQuery, history);
        try {
            String response = chatClient.prompt()
                    .system(system)
                    .user(userPrompt)
                    .call()
                    .content();
            if (response == null || response.isBlank()) {
                return "I'm here to help. You can ask me about your documents or just chat with me.";
            }
            return response;
        } catch (Exception e) {
            log.debug("General conversation failed", e);
            return "I'm here to help. You can ask me about your documents, policies, or just have a conversation.";
        }
    }

    private Flux<String> answerGeneralStream(String userQuery, List<ChatHistoryMessage> history) {
        String lower = userQuery == null ? "" : userQuery.toLowerCase(Locale.ROOT);
        if (lower.contains("what was my last question") || lower.contains("my last question")) {
            String lastUser = findLastUserQuestion(history);
            if (lastUser != null && !lastUser.isBlank()) {
                return Flux.just("Your last question was: " + lastUser);
            }
            return Flux.just("I don't see a previous user question in this conversation yet.");
        }
        String system = "You are KnowledgeOS Assistant, a helpful enterprise AI assistant. " +
                "Always prioritize and answer ONLY the CURRENT USER QUESTION. " +
                "Previous messages in conversation history are provided strictly for context to resolve references (it, that, this, they, previous, earlier). " +
                "Do not repeat previous questions or answers unless the user explicitly asks for them. " +
                "Do not confuse historical messages with the current question. " +
                "Do not claim document citations unless document context was provided. Do not fabricate document details. Answer naturally and concisely.";
        String userPrompt = buildGeneralPrompt(userQuery, history);
        try {
            return chatClient.prompt()
                    .system(system)
                    .user(userPrompt)
                    .stream()
                    .content()
                    .filter(c -> c != null);
        } catch (Exception e) {
            log.debug("General conversation streaming failed", e);
            return Flux.just("I'm here to help. You can ask me about your documents, policies, or just have a conversation.");
        }
    }

    private String findLastUserQuestion(List<ChatHistoryMessage> history) {
        if (history == null) return null;
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatHistoryMessage m = history.get(i);
            if (m == null) continue;
            if ("USER".equalsIgnoreCase(m.role()) && m.content() != null && !m.content().isBlank()) {
                return m.content().trim();
            }
        }
        return null;
    }

    private String buildGeneralPrompt(String userQuery, List<ChatHistoryMessage> history) {
        StringBuilder sb = new StringBuilder();
        if (history != null && !history.isEmpty()) {
            sb.append("CONVERSATION HISTORY (for context only, do NOT answer these unless explicitly asked):\n\n");
            for (ChatHistoryMessage msg : history) {
                if (msg == null || msg.content() == null || msg.content().isBlank()) continue;
                String role = msg.role() == null ? "USER" : msg.role().toUpperCase();
                sb.append("[").append(role).append("]\n").append(msg.content().trim()).append("\n\n");
            }
        }
        sb.append("CURRENT USER QUESTION (answer this question only):\n");
        sb.append(userQuery == null ? "" : userQuery.trim());
        return sb.toString();
    }

    private List<ChatHistoryMessage> mergeHistoryWithContext(List<ChatHistoryMessage> history, String context) {
        List<ChatHistoryMessage> merged = new ArrayList<>();
        if (history != null) {
            merged.addAll(history);
        }
        if (context != null && !context.isBlank()) {
            merged.add(new ChatHistoryMessage("SYSTEM", "Document context (use if relevant):\n" + context));
        }
        return merged;
    }

    private String rewriteQueryForRetrieval(String userQuery, List<ChatHistoryMessage> history) {
        if (history == null || history.isEmpty() || userQuery == null) {
            return userQuery;
        }
        String q = userQuery.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return userQuery;
        }
        boolean needsRewrite = q.length() < 80 && (q.startsWith("what about") || q.startsWith("and") || q.startsWith("but")
                || q.contains("it") || q.contains("that") || q.contains("this") || q.contains("they") || q.contains("those") || q.contains("continue") || q.contains("simpler"));
        if (!needsRewrite) {
            return userQuery;
        }
        List<ChatHistoryMessage> recent = new ArrayList<>(history);
        Collections.reverse(recent);
        StringBuilder context = new StringBuilder();
        int turns = 0;
        for (ChatHistoryMessage msg : recent) {
            if (msg == null || msg.content() == null) continue;
            if ("USER".equalsIgnoreCase(msg.role()) && turns < 2) {
                context.append(msg.content().trim()).append(" ");
                turns++;
            }
            if (turns >= 2) break;
        }
        if (context.length() == 0) {
            return userQuery;
        }
        String rewritten = context.toString().trim() + " " + userQuery.trim();
        if (rewritten.length() > 500) {
            rewritten = rewritten.substring(0, 500);
        }
        return rewritten;
    }
}
