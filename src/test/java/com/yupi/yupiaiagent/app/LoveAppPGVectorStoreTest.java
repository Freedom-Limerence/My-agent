package com.yupi.yupiaiagent.app;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.List;
import java.util.Map;

@SpringBootTest
public class LoveAppPGVectorStoreTest {
    @Resource
    private VectorStore pgVectorVectorStore;

    @Test
    public void loveappPGVectorStoreTest(){


// ...

        List<Document> documents = List.of(
                new Document("鱼皮会教我们学习编程", Map.of("meta1", "meta1")),
                new Document("鱼皮的编程导航"),
                new Document("鱼皮是个人", Map.of("meta2", "meta2")));

// Add the documents to PGVector
        pgVectorVectorStore.add(documents);

// Retrieve documents similar to a query
        List<Document> results = this.pgVectorVectorStore.similaritySearch(SearchRequest.builder().query("我们怎么去学编程啊").topK(3).build());
        Assertions.assertNotNull(results);
    }
}
