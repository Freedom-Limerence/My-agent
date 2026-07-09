package com.yupi.yupiaiagent.agent;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MyManusTest {

  @Resource
  private MyManus myManus;

    @Test
    public void run(){
        String userPrompt = """
                给我找一些在新乡市附近的适合约会的地点的图片，并且标注在哪里
               并且制定一份完整的约会计划
                给我生成PDF文档
                """;
        SseEmitter result = myManus.runStream(userPrompt);
        assertNotNull(result);
    }
}