package com.yupi.yupiaiagent.app;

import com.yupi.yupiaiagent.Tools.GetTimeTool;
import com.yupi.yupiaiagent.rag.DocumentReader;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest
class LoveAppTest {

    @Resource
    private LoveApp loveApp;
    @Resource
    private DocumentReader documentReader;

    @Test
    void testChat() {
        String chatId = UUID.randomUUID().toString();
        // 第一轮
        String message = "你好，我是程序员鱼皮";
        String answer = loveApp.doChat(message, chatId);
        Assertions.assertNotNull(answer);
        // 第二轮
        message = "我想让另一半（编程导航）更爱我";
        answer = loveApp.doChat(message, chatId);
        Assertions.assertNotNull(answer);
        // 第三轮
        message = "我的另一半叫什么来着？刚跟你说过，帮我回忆一下";
        answer = loveApp.doChat(message, chatId);
        Assertions.assertNotNull(answer);
    }



    @Test
    void doChatWithReport() {
        String chatId = UUID.randomUUID().toString();
        // 第一轮
        String message = "你好，我是程序员鱼皮，我想让另一半（编程导航）更爱我，但是我不知道该怎么做";
        LoveApp.LoveReport loveReport = loveApp.doChatWithReport(message, chatId);
        Assertions.assertNotNull(loveReport);

    }

    @Test
    void DocumentLoad(){
        documentReader.DocumentLoad();
    }

    @Test
    void doChatWithVectorStore() {
        String chatId = UUID.randomUUID().toString();
        // 第一轮
        String message = "我婚后生活不亲密，怎么改善";
        String string = loveApp.doChatWithVectorStore(message, chatId);
        Assertions.assertNotNull(string);

    }


    @Test
    void getTime() {
        String time = loveApp.getTime(LocalDateTime.now());
        Assertions.assertNotNull(time);
        System.out.println(time);
    }
}
