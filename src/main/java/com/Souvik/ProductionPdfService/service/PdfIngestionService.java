package com.Souvik.ProductionPdfService.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.print.Doc;
import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;

@Service
public class PdfIngestionService {
    private final SimpleVectorStore vectorStore;
    private final ChatClient chatClient;

    public PdfIngestionService(SimpleVectorStore vectorStore, ChatClient chatClient) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClient;
    }
    public void ingestPdf(MultipartFile file) throws IOException {
        Resource resource = new InputStreamResource(file.getInputStream());
        PagePdfDocumentReader reader = new PagePdfDocumentReader(resource);
        List<Document> documents = reader.get();
        TokenTextSplitter splitter = new TokenTextSplitter();
        List<Document> chunks = splitter.apply(documents);
        for(Document doc : chunks)
        {
            doc.getMetadata()
                    .put(
                            "fileName",
                            file.getOriginalFilename()
                    );
        }
        vectorStore.add(chunks);
        vectorStore.save(
                new File(
                        "vector-store.json"
                )
        );
        getAndSaveDesc(file.getOriginalFilename(),chunks);

        System.out.println("Documents : " + documents.size());
        System.out.println("Chunks : " + chunks.size());
        System.out.println("PDF loaded into VectorStore");
    }
    //it will first create a desc for the new file and same the new file name and desc to the json file
    public void getAndSaveDesc(String fileName,List<Document> chunks) throws IOException {
        StringBuilder content=new StringBuilder();
        for(int i=0;i<Math.min(10,chunks.size());i++)
        {
            content.append(chunks.get(i).getText());
        }
        String prompt =
                """
                Generate a two-line description
                of the following document.
        
                %s
        
                Keep the description under
                30 words.
                """
                        .formatted(content);
        String description =
                chatClient
                        .prompt(prompt)
                        .call()
                        .content();
        //System.out.println(description);
        File descriptionFile =
                new File(
                        "document-descriptions.json"
                );

        ObjectMapper mapper = new ObjectMapper();
        ObjectNode root;
        if(!descriptionFile.exists())
        {
            root=mapper.createObjectNode();
        }
        else
        {
            root = (ObjectNode) mapper.readTree(descriptionFile);
        }
        root.put(fileName,description);
        mapper.writerWithDefaultPrettyPrinter().writeValue(descriptionFile,root);

    }
    //it will return a map containing the file name as a key and desc as a value
    public Map<String,String> getFileNameDescriptions() throws IOException {

        Map<String, String> descriptions =new HashMap<>();

        File file = new File("document-descriptions.json");

        if (!file.exists()) {
            return descriptions;
        }
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(file);
        Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String fileName = entry.getKey();
            String description = entry.getValue().asText();
            descriptions.put(fileName, description);
        }
        return descriptions;
    }
    public boolean isAlreadyPresent(String fileName) throws IOException {
        if(getFileNameDescriptions().containsKey(fileName))
            return true;
        return false;
    }
    /*checks if the given pdf is already present in vectorStore or not.it is costly method. there is an alternative method
    present above
    public boolean isAlreadyUploaded(String fileName) throws IOException {
        File file=new File("vector-store.json");
        if(!file.exists())//check if vector-store.json is available or not
            return false;
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(file);
        Iterator<JsonNode> iterator = root.elements();

        while(iterator.hasNext())
        {
            JsonNode document = iterator.next();

            JsonNode metadata = document.get("metadata");

            if(metadata != null
                    && metadata.has("fileName")
                    && metadata.get("fileName")
                    .asText()
                    .equals(fileName))
            {
                return true;
            }
        }

        return false;

    }

     */
  /*
  it will return the list of all uploaded file by examining the vectorStore(costly method)
  there is another mdethod above which will return the file name and desc, we have use that

    public List<String> getUploadedFiles() throws IOException {
        Set<String> set=new HashSet<>();
        File file=new File("vector-store.json");
        if(!file.exists())
            return new ArrayList<>(set);
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(file);
        Iterator<JsonNode> iterator = root.elements();
        while(iterator.hasNext())
        {
            JsonNode document=iterator.next();
            JsonNode metadata=document.get("metadata");
            if(metadata != null && metadata.has("fileName"))
            set.add(metadata.get("fileName").asText());
        }
        return new ArrayList<>(set);

    }

   */


}
