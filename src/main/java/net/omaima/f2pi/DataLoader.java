package net.omaima.f2pi;
import java.util.ArrayList;
import org.slf4j.Logger; // Ajouté
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

@Component
public class DataLoader {

    @Value("classpath:/pdfs/Installation.pdf")
    private Resource pdfFile;

    @Value("infos.json")
    private String vectorStoreName;

    // Correction de la déclaration du log
    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    @Bean
    public SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel){
        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(embeddingModel).build();

        // Chemin plus propre
        String path = Path.of("src", "main", "resources", "vectorstore", vectorStoreName)
                .toAbsolutePath()
                .toString();

        File fileStore = new File(path);

        if (fileStore.exists()){
            log.info("Vector Store exists => " + path);
            simpleVectorStore.load(fileStore);
        } else {
            log.info("Creating Vector Store...");
            PagePdfDocumentReader documentReader = new PagePdfDocumentReader(pdfFile);
            List<Document> documents = documentReader.read();

            List<Character> punctuationMarks = Arrays.asList('.', '!', '?', '\n');
            // 800 tokens per chunk with 100 tokens of overlap
            TextSplitter textSplitter = new TokenTextSplitter(
                    800,    // defaultChunkSize
                    100,    // minChunkSize
                    5,      // minChunkCharactersPerLine
                    10000,  // maxNumChunks
                    true,   // keepTerminators
                    punctuationMarks // La liste de caractères demandée
            );
            List<Document> allChunks = textSplitter.split(documents);

            log.info("Number of total chunks to process: " + allChunks.size());

            //TEST DE SÉCURITÉ : On ne traite que 20 chunks pour valider l'API
            //List<Document> testChunks = allChunks.subList(0, Math.min(20, allChunks.size()));

            log.info("Sending all chunks to Mistral API... Please wait.");
            try {
                simpleVectorStore.add(allChunks);
                simpleVectorStore.save(fileStore);
                log.info("Vector Store saved successfully!");
            } catch (Exception e) {
                log.error("Erreur lors de l'indexation : " + e.getMessage());
            }
        }
        return simpleVectorStore;
    }
}