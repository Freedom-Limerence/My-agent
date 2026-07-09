package com.yupi.yupiaiagent.Tools;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class SeachWebToolTest {

    private String searchApiKey = "khdsgr1XYSVqr1UykCtMWs2T";
    @Test
    void seachWeb() {

        SeachWebTool tool = new SeachWebTool(searchApiKey);
        String query = "程序员鱼皮编程导航 codefather.cn";
        String result = tool.seachWeb(query);
        assertNotNull(result);



    }
}