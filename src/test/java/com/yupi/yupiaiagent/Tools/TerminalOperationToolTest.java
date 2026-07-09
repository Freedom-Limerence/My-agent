package com.yupi.yupiaiagent.Tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TerminalOperationToolTest {

    @Test
    void executeTerminalCommand() {
        TerminalOperationTool terminalOperationTool = new TerminalOperationTool();
        String command = "echo Hello, World!";
        String result = terminalOperationTool.executeTerminalCommand(command);
        Assertions.assertNotNull( result);
    }
}