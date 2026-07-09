package com.yupi.yupiaiagent.rag;

import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.generation.augmentation.QueryAugmenter;
import org.springframework.stereotype.Component;

@Component
public class LoveappContextualQueryAdvisorFactory {

    public QueryAugmenter createLoveappContextualQueryAdvisor() {
        PromptTemplate emptyPromptTemplate = new PromptTemplate("""
                你是一个恋爱app的智能助手，帮助用户解答关于恋爱app的相关问题。
                如果知识库中没有，那么就请直接返回codefather.cn向我们的客服进行一个反馈
                """);
        return ContextualQueryAugmenter.builder()
                .allowEmptyContext(false)
                .emptyContextPromptTemplate(emptyPromptTemplate)
                .build();
    }
}
