package com.Souvik.ProductionPdfService.controller;

import com.Souvik.ProductionPdfService.service.PdfIngestionService;
import com.Souvik.ProductionPdfService.service.RagChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
public class PdfController {
    private final RagChatService ragChatService;
    private final PdfIngestionService pdfIngestionService;

    public PdfController(RagChatService ragChatService, PdfIngestionService pdfIngestionService) {
        this.ragChatService = ragChatService;
        this.pdfIngestionService = pdfIngestionService;
    }
    @PostMapping("/upload")
   public String upload(@RequestParam MultipartFile file) throws IOException {
        if(pdfIngestionService.isAlreadyPresent(file.getOriginalFilename()))
        {
            return "File already exists, you can ask your questions";
        }
       pdfIngestionService.ingestPdf(file);
       return "PDF uploaded successfully";
   }
    @GetMapping("/ask")
    public String ask(@RequestParam String question,
                      @RequestParam String fileName)
    {
        return ragChatService.ask(question,fileName);
    }
    @GetMapping("/askAuto")
    public String askAuto(@RequestParam String question) throws IOException {
      return ragChatService.askAuto(question);
    }
    @GetMapping("/getPdfList")
    public List<String> getUploadedFiles() throws IOException {
        return new ArrayList<>(pdfIngestionService.getFileNameDescriptions().keySet());
    }
}
