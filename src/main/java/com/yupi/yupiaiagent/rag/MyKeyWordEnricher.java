package com.yupi.yupiaiagent.rag;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.model.transformer.KeywordMetadataEnricher;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MyKeyWordEnricher {


    @Resource
    private ChatModel dashscopeChatModel;

    public List<Document> documentEnrich(List<Document> documents)
    {
        KeywordMetadataEnricher keywordMetadataEnricher = new KeywordMetadataEnricher(dashscopeChatModel,8);
        return keywordMetadataEnricher.apply(documents);
    }
}
