package com.yupi.yupiaiagent.agent;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.yupi.yupiaiagent.agent.model.AgentState;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.internal.StringUtil;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Slf4j
public class ToolCallAgent extends  ReActAgent{

    //可用的工具
    private ToolCallback[] availableTools;

    //AI响应结果
    private ChatResponse chatResponse;

    //工具管理者
    private ToolCallingManager toolCallingManager;
    //禁止Spring AI自动调用工具，这里手动实现
    private ChatOptions chatOptions;

    public ToolCallAgent(ToolCallback[] availableTools){
        super();
        this.availableTools = availableTools;
        this.toolCallingManager = ToolCallingManager.builder()
                .build();
        this.chatOptions = DashScopeChatOptions.builder()
                .withParallelToolCalls(true)
                .build();
    }
    @Override
    public boolean think() {
        //校验，nextStepPrompt是否为空
        if (!StringUtil.isBlank(getNextStepPrompt())){
            UserMessage userMessage = new UserMessage(getNextStepPrompt());
            messageList.add(userMessage);
        }
        //创建提示词，传入对话列表以及chat Options
        Prompt prompt = new Prompt(getMessageList(),chatOptions);
        //先前的准备工作都已经做好，去调用大模型返回响应ChatResponse
        try {
            this.chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .toolCallbacks(availableTools)
                    .call()
                    .chatResponse();
            //返回助手消息（也就是AI输出的内容）
            AssistantMessage assistantMessage = this.chatResponse.getResult().getOutput();
            //输出文本内容
            String result = assistantMessage.getText();
            //输出调用的哪些工具
            List<AssistantMessage.ToolCall> toolCalls = assistantMessage.getToolCalls();
            //将原本的集合转换成字符串，方便日志输出，方便人进行一个查看
            String collectTool = toolCalls.stream()
                    .map(toolCall -> "工具名称:" + toolCall.name() + ",工具调用参数:" + toolCall.arguments())
                    .collect(Collectors.joining("\n"));
            getMessageList().add(assistantMessage);
            log.info("AI输出结果:{}",result);
            log.info("AI调用的工具:{}",collectTool);

            return true;
        } catch (Exception e) {
            log.error("ToolCallAgent think error:",e);
            return false;
        }
    }

    @Override
    public String act() {
        //判断是否有工具调用
        if (this.chatResponse == null) {
            return "没有AI响应结果，无法执行行动";
        }
        if (!this.chatResponse.hasToolCalls()){
            return "没有工具调用，AI输出结果为:" + this.chatResponse.getResult().getOutput().getText();
        }
        //执行工具调用
        Prompt prompt = new Prompt(getMessageList(),chatOptions);
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, getChatResponse());
        //将工具调用的结果添加到上下文中,conversationHistory直接就是封装好了add方法，添加助手消息以及Tools调用消息进入MessageList中
        setMessageList(toolExecutionResult.conversationHistory());
        //获取最新一条数据,可以看一下源码conversationHistory，最后添加一条消息就是Tool调用的信息
        ToolResponseMessage toolResponseMessage = (ToolResponseMessage) CollUtil.getLast(toolExecutionResult.conversationHistory());
        String result = toolResponseMessage.getResponses().stream()
                .map(reponse -> "工具" + reponse.name() + "输出结果为:" + reponse.responseData())
                .collect(Collectors.joining("\n"));
        boolean doTerminate = toolResponseMessage.getResponses().stream()
                .anyMatch(reponse -> reponse.name().equals("doTerminate"));
        if (doTerminate){
            setState(AgentState.FINISHED);
        }
        log.info("工具调用结果:{}",result);
        log.info("当前状态：{}", getState());
        return result;
    }
}
