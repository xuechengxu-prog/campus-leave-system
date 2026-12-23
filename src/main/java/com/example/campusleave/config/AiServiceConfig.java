package com.example.campusleave.config;

import com.example.campusleave.service.ai.agents.ConsultAgentService;
import com.example.campusleave.service.ai.agents.MaterialCheckAgentService;
import com.example.campusleave.service.ai.agents.RiskEvalAgentService;
import com.example.campusleave.service.ai.agents.SupervisorAgentService;
import com.example.campusleave.service.ai.tools.RegulationTool;
import com.example.campusleave.service.ai.tools.StudentRecordTool;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiServiceConfig {

    @Bean
    public EmbeddingStoreContentRetriever contentRetriever(
            EmbeddingModel embeddingModel,
            InMemoryEmbeddingStore<TextSegment> embeddingStore) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(3)
                .minScore(0.5)
                .build();
    }

    @Bean
    public ConsultAgentService consultAgentService(
            ChatModel chatModel,
            RegulationTool regulationTool,
            EmbeddingStoreContentRetriever contentRetriever) {
        return AiServices.builder(ConsultAgentService.class)
                .chatModel(chatModel)
                .tools(regulationTool)
                .contentRetriever(contentRetriever)
                .build();
    }

    @Bean
    public MaterialCheckAgentService materialCheckAgentService(
            ChatModel chatModel,
            StudentRecordTool studentRecordTool) {
        return AiServices.builder(MaterialCheckAgentService.class)
                .chatModel(chatModel)
                .tools(studentRecordTool)
                .build();
    }

    @Bean
    public RiskEvalAgentService riskEvalAgentService(ChatModel chatModel) {
        return AiServices.builder(RiskEvalAgentService.class)
                .chatModel(chatModel)
                .build();
    }

    @Bean
    public SupervisorAgentService supervisorAgentService(ChatModel chatModel) {
        return AiServices.builder(SupervisorAgentService.class)
                .chatModel(chatModel)
                .build();
    }
}
