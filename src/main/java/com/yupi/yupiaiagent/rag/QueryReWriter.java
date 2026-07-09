package com.yupi.yupiaiagent.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
public class QueryReWriter {

    private final RewriteQueryTransformer rewriteQueryTransformer;

    public QueryReWriter(ChatModel dashcopeChatModel) {
       rewriteQueryTransformer = RewriteQueryTransformer.builder()
                .chatClientBuilder(ChatClient.builder(dashcopeChatModel))
                .build();
    }
    public String dorewriteQuery(String prompt) {
        Query query = new Query(prompt);
        Query transformedQuery = rewriteQueryTransformer.transform(query);
        return transformedQuery.text();

    }
}
