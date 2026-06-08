package com.Souvik.ProductionPdfService.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;

@Configuration
public class PdfConfig {
    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel)
    {
        SimpleVectorStore vectorStore= SimpleVectorStore.builder(embeddingModel).build();
        File file=new File("vector-store.json");
        if(file.exists())
        {
            vectorStore.load(file);
            System.out.println("File loaded from disk");
        }
        return vectorStore;
    }
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder)
    {
        return builder.build();
    }
}
