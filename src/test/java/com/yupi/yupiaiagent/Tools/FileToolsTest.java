package com.yupi.yupiaiagent.Tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileToolsTest {

    @Test
    void readFile() {
        FileTools fileTools = new FileTools();
        String fileName = "test.txt";
        String result = fileTools.readFile(fileName);
        Assertions.assertNotNull(result);
    }

    @Test
    void writeFile() {

        FileTools fileTools = new FileTools();
        String fileName = "test.txt";
        String content = "Hello, World!";
        String result = fileTools.writeFile(fileName, content);
        Assertions.assertEquals("写入文件成功", result);
    }
}