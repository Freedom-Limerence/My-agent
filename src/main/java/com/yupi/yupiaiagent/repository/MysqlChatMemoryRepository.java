package com.yupi.yupiaiagent.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.yupiaiagent.entity.ChatMessage;
import com.yupi.yupiaiagent.mapper.ChatMessageMapper;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Repository
public class MysqlChatMemoryRepository implements ChatMemory {

    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Override
    public void add(String conversationId, Message message) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setConversationId(conversationId);
        chatMessage.setMessageType(message.getMessageType());
        chatMessage.setContent(message.getText());
        chatMessage.setMetadata(message.getMetadata());
        chatMessage.setCreateTime(LocalDateTime.now());
        chatMessage.setUpdateTime(LocalDateTime.now());


        chatMessageMapper.insert(chatMessage);
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        for (Message message : messages) {
            add(conversationId, message);
        }
    }

    @Override
    public List<Message> get(String conversationId) {
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMessage::getConversationId, conversationId)
                .orderByDesc(ChatMessage::getCreateTime);
        List<ChatMessage> chatMessages = chatMessageMapper.selectList(wrapper);

        return chatMessages.stream()
                .map(chatMsg -> switch (chatMsg.getMessageType()) {
                    case USER -> new UserMessage(chatMsg.getContent());
                    case ASSISTANT -> new AssistantMessage(chatMsg.getContent());
                    case SYSTEM -> new SystemMessage(chatMsg.getContent());
                    default -> throw new IllegalArgumentException("不支持的消息类型: " + chatMsg.getMessageType());
                })
                .collect(Collectors.toList());
    }




    public void clear(String conversationId) {
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMessage::getConversationId, conversationId);
        chatMessageMapper.deleteById( wrapper);
    }
    }

