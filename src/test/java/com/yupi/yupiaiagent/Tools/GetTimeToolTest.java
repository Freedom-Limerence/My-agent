package com.yupi.yupiaiagent.Tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class GetTimeToolTest {

    @Test
    void getTime() {
        GetTimeTool getTimeTool = new GetTimeTool();
        String time = getTimeTool.getTime();
        Assertions.assertNotNull(time);
        System.out.println(time);
    }
}