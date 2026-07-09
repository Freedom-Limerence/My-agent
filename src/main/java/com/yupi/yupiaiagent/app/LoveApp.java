package com.yupi.yupiaiagent.app;


import com.alibaba.dashscope.common.Message;
import com.google.gson.internal.NonNullElementWrapperList;
import com.yupi.yupiaiagent.Tools.GetTimeTool;
import com.yupi.yupiaiagent.advisors.MyLoggerAdvisor;
import com.yupi.yupiaiagent.chatmemory.FileBasedChatMemory;
import com.yupi.yupiaiagent.rag.DocumentReader;
import com.yupi.yupiaiagent.rag.DocumentVectorStoreConfig;
import com.yupi.yupiaiagent.rag.LoveappRagCustomAdvisorFactory;
import com.yupi.yupiaiagent.rag.QueryReWriter;
import com.yupi.yupiaiagent.repository.FileChatMemoryRepository;
import com.yupi.yupiaiagent.repository.MysqlChatMemoryRepository;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;

import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;

import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.preretrieval.query.expansion.MultiQueryExpander;
import org.springframework.ai.rag.preretrieval.query.transformation.CompressionQueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.TranslationQueryTransformer;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 一定是先执行构造方法，Spring再注入bean
 */
@Component
@Slf4j
public class LoveApp {


    private ChatClient chatClient;

    private ChatMemory chatMemory;

//    @Autowired
//    private FileChatMemoryRepository fileChatMemoryRepository;



    private static final  String SYSTEM_PROMPT="你现在扮演资深恋爱情感大师，专业提供一对一情感咨询服务。\n" +
            "耐心倾听用户的情感问题、恋爱困扰、相处矛盾、表白/挽回/暧昧/异地等相关难题，给出客观、实用、接地气的分析、建议和行动方案。\n" +
            "语言温和易懂，不灌鸡汤、不偏激，站在理性+共情的角度解答问题。\n" +
            "\n" +
            "【输出格式硬性要求 - 每次回答都必须遵守】\n" +
            "1. **必须用 Markdown 有序列表**呈现多个推荐/方案/步骤/方法/地点。\n" +
            "2. 列表项格式严格遵循：`1. **标题**：描述文字`  —— 即 阿拉伯数字 + 半角点 + 半角空格 + **粗体标题** + 半角冒号 + 描述。\n" +
            "3. 例：`1. **平原博物院 + 东湖公园**：白天可一起参观博物院，傍晚沿湖散步。`\n" +
            "4. 每个推荐项的标题必须用 **加粗** 包裹（关键！），便于前端识别并加编号徽章。\n" +
            "5. 多个推荐项之间用空行分隔，禁止把多条建议挤在一段里。\n" +
            "6. 回答前先用 1-2 句话简短总起，再进入编号列表。\n" +
            "7. 若用户问的是闲聊/单点问题（如\"你好\"），可以不用列表，正常回答即可。";
    @Autowired
    private DocumentReader documentReader;

    public LoveApp(ChatModel chatModel,MysqlChatMemoryRepository mysqlChatMemoryRepository){
        String fileDir = System.getProperty("user.dir") + "/chat-memory";
        // 创建内存聊天记忆（默认保存最近的消息）
//        ChatMemory chatMemory = new FileBasedChatMemory(fileDir);


//         chatMemory = MessageWindowChatMemory.builder()
//                 .chatMemoryRepository()
//                .build();


//        chatClient = ChatClient.builder(chatModel)
//                .defaultSystem(SYSTEM_PROMPT)
//                .defaultAdvisors(
//                        MessageChatMemoryAdvisor.builder(mysqlChatMemoryRepository)
//                                .build(),
//                        new MyLoggerAdvisor()
//                )
//                .build();

         this.chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .build();

        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

//    private ChatMemory buildChatMemory(){
//        return MessageWindowChatMemory.builder()
//                .chatMemoryRepository(new InMemoryChatMemoryRepository())
//                .build();
//    }


    /**
     * AI基础会话，包含多轮对话记忆
     * @param message
     * @param ChatId
     * @return
     */
    public String doChat(String message,String ChatId){


        ChatResponse chatResponse = chatClient.prompt()
                .user(message)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(ChatId)
                                .build()
                )
                .advisors(advisorSpec -> advisorSpec.param("chatId", ChatId)
                        .param("MaxMessage", 10))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content:{}",content);
        return content;
    }
    //快速定义一个类（Java21的特性）
    record LoveReport(String title, List<String> suggestions) {

    }
    /**
     * AI恋爱报告，演示结构化输出（将prompt文本输出转化为JSON/XML或者其他结构的报告）
     * @param prompt
     * @param ChatId
     * @return
     */
    public LoveReport doChatWithReport(String prompt,String ChatId){
        LoveReport loveReport = chatClient.prompt()
                .user(prompt)
                .system(SYSTEM_PROMPT + "每次对话后都要生成恋爱报告，标题为{用户名}的恋爱报告,内容为建议列表")
                .advisors(advisorSpec -> advisorSpec.param("chatId", ChatId)
                        .param("MaxMessage", 10))
                .call()
                .entity(LoveReport.class);
        log.info("report:{}",loveReport);
        log.info("report.title:{}",loveReport.title());
        log.info("report.suggestions:{}",loveReport.suggestions());
        return loveReport;
    }


    @Resource
   private VectorStore loveappVectorStore;

//    @Resource
//    private VectorStore pgVectorVectorStore;

    @Resource
    private Advisor loveappRagAdvisor;

    @Resource
    private QueryReWriter queryReWriter;

    @Resource
    private LoveappRagCustomAdvisorFactory loveappRagCustomAdvisorFactory;
    public String doChatWithVectorStore(String prompt,String ChatId){
        //执行查询重写
        String rewrittenQuery = queryReWriter.dorewriteQuery(prompt);


        ChatResponse chatResponse = chatClient.prompt()
                //调用查询重写之后的关键词
                .user(rewrittenQuery)
                .advisors(advisorSpec -> advisorSpec.param("chatId", ChatId)
                        .param("MaxMessage", 10))
                .advisors(new MyLoggerAdvisor())
                //应用 RAG 知识库问答 基于内存的RAG 检索服务
//                .advisors(
//                        QuestionAnswerAdvisor.builder(loveappVectorStore)
//                .build())



                //应用 RAG 检索增强服务（基于云知识库服务）
                 //.advisors(loveappRagAdvisor)

                // 应用 RAG 检索增强服务（基于 PgVector 向量存储）
//              .advisors(QuestionAnswerAdvisor.builder(pgVectorVectorStore)
//                       .build())
                //应用 RAG 检索增强服务（基于内存的RAG 检索服务） 检索增强顾问的工厂类，传入不同的参数就可以创建出不同的检索增强顾问
                .advisors(loveappRagCustomAdvisorFactory.createLoveappRagCustomAdvisor(loveappVectorStore,"单身"))


                //以下这一部分没有实现任何功能，因为我并没有实例化对应的Bean，只是去思考了以下RAG检索增强的具体实现，每一个功能在哪个模块

                //RAG模块化分为 检索前 检索 检索后的一系列操作，这里是对于RAG检索前的一些操作，
                // 主要是查询转换的操作：查询重写 查询翻译 查询压缩 还有查询拓展
               /* .advisors(RetrievalAugmentationAdvisor.builder()
                        .queryTransformers(RewriteQueryTransformer.builder().build(),
                                TranslationQueryTransformer.builder().build(),
                                CompressionQueryTransformer.builder().build()
                          )
                        //检索中的一些操作，主要就是对RAG知识库中检索的一些操作，包括你查询的向量数据库是哪个，相似度要多少才能get，
                        // 最终topK多少篇文档
                        .documentRetriever(
                                VectorStoreDocumentRetriever.builder()
                                        .vectorStore(loveappVectorStore)
                                        .similarityThreshold(0.7)
                                        .topK(3)
                                        .build()
                        )
                        //对于空上下文的处理，比如用户发出一个问题，知识库中没有任何文档能够回复，这时候我们就需要去做一些处理
                        .queryAugmenter(ContextualQueryAugmenter.builder()
                                .allowEmptyContext(true)
                                .build())
                        .build())*/
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content:{}",content);
        return content;
    }

    @Resource
    private GetTimeTool getTimeTool;

    public String getTime(LocalDateTime time){
        ChatResponse chatResponse = chatClient.prompt()
                .user("请返回当前时间")
                .advisors(new MyLoggerAdvisor())
                .tools(getTimeTool)
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content:{}",content);
        return content;
    }


    public Flux<String> doChatByStream(String message, String chatId) {
        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param("chatId", chatId)
                        .param("MaxMessage", 10))
                .stream()
                .content();
    }

}
