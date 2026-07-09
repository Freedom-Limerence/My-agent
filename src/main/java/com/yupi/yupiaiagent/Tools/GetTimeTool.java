package com.yupi.yupiaiagent.Tools;


import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class GetTimeTool {

    @Tool(name = "GetTime", description = "获取当前时间")
    public String getTime(){
        return LocalDateTime.now().toString();
    }
}
