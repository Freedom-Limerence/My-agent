package com.yupi.yupiaiagent.rag;


import jakarta.annotation.Resource;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

@Configuration
public class DocumentVectorStoreConfig {

    @Resource
    private DocumentReader documentReader;

    @Resource
    private MyTokenTextSplitter myTokenTextSplitter;

    @Resource
    private MyKeyWordEnricher myKeyWordEnricher;
    @Bean
    public VectorStore loveappVectorStore(EmbeddingModel model){
        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(model)
                .build();
        //加载文档
        List<Document> documents = documentReader.DocumentLoad();
        //切分器，Spring自带的切分器
//        List<Document> splitCustomizeddocuments = myTokenTextSplitter.splitCustomized(documents);
        //元数据增强器，就是添加了一些额外的标签（查询转换 T）
//        List<Document> documentedEnrich = myKeyWordEnricher.documentEnrich(documents);
        simpleVectorStore.add(documents);
        return  simpleVectorStore;
    }
}
