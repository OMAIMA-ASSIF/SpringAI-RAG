package net.omaima.f2pi;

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
import java.util.List;

@Component
public class DataLoader {

    @Value("classpath:/pdfs/SpringMicroservices.pdf")
    private Resource pdfFile;

    @Value("infos.json")
    private String vectorStoreName;

    // Correction de la déclaration du log
    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    @Bean
    public SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel){
        // Correction : Utilisation du Builder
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

            TextSplitter textSplitter = new TokenTextSplitter();
            List<Document> chunks = textSplitter.split(documents);

            // Ici, l'embeddingModel (Mistral ou autre) est utilisé pour transformer le texte en vecteurs
            simpleVectorStore.add(chunks);
            simpleVectorStore.save(fileStore);
            log.info("Vector Store saved to => " + path);
        }
        return simpleVectorStore;
    }
}