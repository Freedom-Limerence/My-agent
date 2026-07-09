package com.yupi.yupiaiagent.rag;


import com.alibaba.cloud.ai.advisor.DocumentRetrievalAdvisor;
import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetriever;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetrieverOptions;
import com.mysql.cj.protocol.a.BlobValueEncoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

@Configuration
@Slf4j
public class DocumentRagClouldConfig {

    @Value("${spring.ai.dashscope.api-key}")
    private String DashScope_API_KEY;

    @Bean
    public Advisor loveRagCloadAdvisor(){
        //首先去接收API KEY，当前不能直接去new一个对象，
        // 因为如果你去new一个对象，直接调用构造方法，这里面只存在一个全参数的构造方法，其他数据我们都不想要去填写
        //因此我们进行链式的一个创建
        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(DashScope_API_KEY)
                .build();
        //在获取到Apikey之后，我们这个方法主要是想实现检索增强的advisors，并且是实现一个文档检索，因此先去做一个文档检索
        //注释的是我们需要获取的参数，是看源码得来的，我们需要dashscopeapi和options，因此下面去获取这两个参数
//        public DashScopeDocumentRetriever(DashScopeApi dashScopeApi, DashScopeDocumentRetrieverOptions options) {
//            Assert.notNull(options, "RetrieverOptions must not be null");
//            Assert.notNull(options.getIndexName(), "IndexName must not be null");
//            this.options = options;
//            this.dashScopeApi = dashScopeApi;
//        }


        final String indexName = "恋爱大师";
        DashScopeDocumentRetriever dashScopeDocumentRetriever = new DashScopeDocumentRetriever(dashScopeApi,
                DashScopeDocumentRetrieverOptions.builder()
                        .withIndexName(indexName)
                        .build());
        //上面我们构造了一个文档检索器，接下来就是返回最终的一个advisors
        return RetrievalAugmentationAdvisor.builder()
                .documentRetriever(dashScopeDocumentRetriever)
                .build();




    }
}
