package com.example.KnowledgeOS.service.impl;

import com.example.KnowledgeOS.service.QueryIntentClassifier;
import com.example.KnowledgeOS.service.RagPipelineService.ChatHistoryMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QueryIntentClassifierImplTest {

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec callResponseSpec;

    private QueryIntentClassifierImpl classifier;

    @BeforeEach
    void setUp() {
        classifier = new QueryIntentClassifierImpl(chatClient);
    }

    @Test
    void classify_greeting_returnsGeneralConversation() {
        QueryIntentClassifier.QueryIntent result = classifier.classify("Hello", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION, result);
        verifyNoInteractions(chatClient);
    }

    @Test
    void classify_thanks_returnsGeneralConversation() {
        QueryIntentClassifier.QueryIntent result = classifier.classify("Thank you", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION, result);
        verifyNoInteractions(chatClient);
    }

    @Test
    void classify_whatCanYouDo_returnsGeneralConversation() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("GENERAL_CONVERSATION");

        QueryIntentClassifier.QueryIntent result = classifier.classify("What can you do?", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_whatIsKnowledgeOS_returnsGeneralConversation() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("GENERAL_CONVERSATION");

        QueryIntentClassifier.QueryIntent result = classifier.classify("What is KnowledgeOS?", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_broadConceptualQuestion_returnsKnowledgeQuery() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("KNOWLEDGE_QUERY");

        QueryIntentClassifier.QueryIntent result = classifier.classify("What is generative AI?", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_technicalQuestion_returnsKnowledgeQuery() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("KNOWLEDGE_QUERY");

        QueryIntentClassifier.QueryIntent result = classifier.classify("How does JWT authentication work?", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_documentQuestion_returnsKnowledgeQuery() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("KNOWLEDGE_QUERY");

        QueryIntentClassifier.QueryIntent result = classifier.classify("Explain the uploaded PDF", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_followUpWithHistory_returnsMixedQuery() {
        List<ChatHistoryMessage> history = List.of(
                new ChatHistoryMessage("USER", "What is microservices architecture?"),
                new ChatHistoryMessage("ASSISTANT", "Microservices are...")
        );
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("MIXED_QUERY");

        QueryIntentClassifier.QueryIntent result = classifier.classify("Explain that in simpler words.", history);
        assertEquals(QueryIntentClassifier.QueryIntent.MIXED_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_followUpWithUnrelatedHistory_returnsKnowledgeQuery() {
        List<ChatHistoryMessage> history = List.of(
                new ChatHistoryMessage("USER", "Hello"),
                new ChatHistoryMessage("ASSISTANT", "Hi there!")
        );
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("KNOWLEDGE_QUERY");

        QueryIntentClassifier.QueryIntent result = classifier.classify("What is dependency injection?", history);
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_invalidLLMOutput_defaultsToKnowledgeQuery() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("SOME_RANDOM_TEXT");

        QueryIntentClassifier.QueryIntent result = classifier.classify("Explain neural networks.", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_llmException_defaultsToKnowledgeQuery() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenThrow(new RuntimeException("LLM error"));

        QueryIntentClassifier.QueryIntent result = classifier.classify("What are the security vulnerabilities?", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_emptyHistory_works() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("KNOWLEDGE_QUERY");

        QueryIntentClassifier.QueryIntent result = classifier.classify("Explain microservices architecture.", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.KNOWLEDGE_QUERY, result);
        verify(chatClient, times(1)).prompt();
    }

    @Test
    void classify_nullInput_returnsGeneralConversation() {
        QueryIntentClassifier.QueryIntent result = classifier.classify(null, List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION, result);
        verifyNoInteractions(chatClient);
    }

    @Test
    void classify_blankInput_returnsGeneralConversation() {
        QueryIntentClassifier.QueryIntent result = classifier.classify("   ", List.of());
        assertEquals(QueryIntentClassifier.QueryIntent.GENERAL_CONVERSATION, result);
        verifyNoInteractions(chatClient);
    }
}
