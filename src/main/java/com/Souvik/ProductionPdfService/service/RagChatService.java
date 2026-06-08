package com.Souvik.ProductionPdfService.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class RagChatService {
private final ChatClient chatClient;
private final SimpleVectorStore vectorStore;
private final PdfIngestionService pdfIngestionService;


    public RagChatService(ChatClient chatClient, SimpleVectorStore vectorStore, PdfIngestionService pdfIngestionService) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.pdfIngestionService = pdfIngestionService;
    }
    public String ask(String question,String fileName)
    {
        SearchRequest request =
                SearchRequest.builder()
                        .query(question)
                        .topK(2)
                        .filterExpression(
                                "fileName == '" + fileName + "'"
                        )
                        .build();

        List<Document> res = vectorStore.similaritySearch(request);
        for(Document d:res)
            System.out.println(d.getMetadata());
        StringBuilder context=new StringBuilder();
        for(Document d:res)
        {
            context.append(d.getText()).append("\n");
        }
        String prompt =
                """
                Answer the question using only the context below.
                Before start answering introduce youself within 1 line.
        
                Context:
                %s
        
                Question:
                %s
                """
                        .formatted(
                                context.toString(),
                                question
                        );

        return chatClient
                        .prompt(prompt)
                        .call()
                        .content();


    }
    public String askAuto(String question) throws IOException {
        String fileName=findRelevantFile(question);
        return ask(question,fileName);
    }
    public String findRelevantFile(String question) throws IOException {
        String prompt =
                """
                You are a document router.
                
                Available files:
                
                %s
                
                Question:
                
                %s
                
                        Rules:
                        1. Return EXACTLY one filename from the available files.
                        2. Keep the extension (.pdf).
                        3. Do not explain.
                        4. Do not modify the filename.
                        5. Return only the filename.
                """
                        .formatted(
                                pdfIngestionService.getFileNameDescriptions(),
                                question
                        );
        String fileName =
                chatClient
                        .prompt(prompt)
                        .call()
                        .content();
        System.out.println(fileName);
        return fileName;
    }
}
