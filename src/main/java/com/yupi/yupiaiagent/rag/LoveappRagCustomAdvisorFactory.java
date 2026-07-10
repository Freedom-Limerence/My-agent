package com.yupi.yupiaiagent.rag;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Component;

@Component
public class LoveappRagCustomAdvisorFactory {

    @Resource
    private LoveappContextualQueryAdvisorFactory loveappContextualQueryAdvisorFactory;
    /**
     * 创建一个自定义的RAG顾问
     * @param vectorStore
     * @param status
     * @return
     */
    public Advisor createLoveappRagCustomAdvisor(VectorStore vectorStore,String status) {
        //创建一个文档检索器
        VectorStoreDocumentRetriever.Builder builder = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .similarityThreshold(0.6)
                .topK(3);
        // 如果指定了 status，则添加过滤条件；否则搜索全部知识库
        if (status != null && !status.isEmpty()) {
            Filter.Expression expression = new FilterExpressionBuilder()
                    .eq("status", status)
                    .build();
            builder.filterExpression(expression);
        }
        VectorStoreDocumentRetriever retriever = builder.build();

        //创建一个检索增强顾问
        return RetrievalAugmentationAdvisor.builder()
                .documentRetriever(retriever)
                 .queryAugmenter(loveappContextualQueryAdvisorFactory.createLoveappContextualQueryAdvisor())
                .build();
    }
}