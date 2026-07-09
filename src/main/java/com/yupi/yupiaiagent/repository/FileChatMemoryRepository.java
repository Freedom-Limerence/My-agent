package com.yupi.yupiaiagent.repository;

import com.fasterxml.jackson.core.type.TypeReference;

import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AbstractMessage;
import org.springframework.ai.chat.messages.Message;
import com.fasterxml.jackson.databind.ObjectMapper; // 正确
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FileChatMemoryRepository implements ChatMemoryRepository {

    private static final File BASE_DIR = new File("chat-memory");

    // 关键：用 Spring AI 兼容的 ObjectMapper（识别 @JsonTypeInfo）
    private ObjectMapper objectMapper;

    public FileChatMemoryRepository(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        if (!BASE_DIR.exists()) {
            BASE_DIR.mkdirs();
        }
    }

    //
    @Override
    public List<String> findConversationIds() {
        List<String> conversationIds = new ArrayList<>();
        // 检查目录是否存在
        if (!BASE_DIR.exists() || !BASE_DIR.isDirectory()) {
            return conversationIds;
        }

        // 列出所有 .json 文件
        File[] files = BASE_DIR.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) {
            return conversationIds;
        }

        // 文件名去掉 .json 就是 conversationId
        for (File file : files) {
            String fileName = file.getName();
            String conversationId = fileName.substring(0, fileName.lastIndexOf(".json"));
            conversationIds.add(conversationId);
        }

        return conversationIds;
    }

    // 读：反序列化为 List<AbstractMessage>（多态成功）
    @Override
    public List<Message> findByConversationId(String conversationId) {
        File file = new File(BASE_DIR, conversationId + ".json");
        if (!file.exists()) return new ArrayList<>();
        try {
            // 必须用 AbstractMessage，不能用 Message 接口
            List<AbstractMessage> abstractMessages = objectMapper.readValue(file,
                    new TypeReference<List<AbstractMessage>>() {
                    }
            );
            // 2. 转成 List<Message> 返回（安全强转）
            return new ArrayList<>(abstractMessages);
        } catch (IOException e) {
            throw new RuntimeException("读取会话文件失败", e);
        }
    }



    // 写：序列化 List<Message> → JSON（自动带 type 字段）
    public void saveAll(String conversationId, List<Message> messages) {
        File file = new File(BASE_DIR, conversationId + ".json");
        try {
            // ✅ 现在绝对有 writeValue
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, messages);
        } catch (IOException e) {
            throw new RuntimeException("保存会话失败", e);
        }
    }


    public void deleteByConversationId(String conversationId) {
        new File(BASE_DIR, conversationId + ".json").delete();

    }
}
