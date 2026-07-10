package com.yupi.yupiaiagent.Controller;

import com.yupi.yupiaiagent.app.LoveApp;
import com.yupi.yupiaiagent.agent.MyManus;
import com.yupi.yupiaiagent.entity.ChatMessage;
import com.yupi.yupiaiagent.mapper.ChatMessageMapper;
import com.yupi.yupiaiagent.service.GuestLimitService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private LoveApp loveApp;

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel dashscopeChatModel;

    @Resource
    private ChatMessageMapper chatMessageMapper;

    @Resource
    private GuestLimitService guestLimitService;

    /** 检查游客是否超出体验次数，超出抛异常 */
    private void checkGuestLimit(HttpServletRequest request) {
        Object guestId = request.getAttribute("guestId");
        if (guestId == null) return; // 已登录用户，放行
        if (!guestLimitService.tryAcquire(guestId.toString())) {
            throw new GuestLimitExceededException();
        }
    }

    /** 游客体验次数用完时抛出的异常，由全局 @ExceptionHandler 处理 */
    @ResponseStatus(HttpStatus.FORBIDDEN)
    private static class GuestLimitExceededException extends RuntimeException {}

    @ExceptionHandler(GuestLimitExceededException.class)
    public ResponseEntity<Map<String, Object>> handleGuestLimitExceeded() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("requireLogin", true, "message", "您已用完免费体验次数，请登录后继续使用"));
    }

    @GetMapping("/love_app/chat/sync")
    public String doChatWithLoveAppSync(String message, String chatId, HttpServletRequest request) {
        checkGuestLimit(request);
        Object uid = request.getAttribute("userId");
        if (uid != null) {
            chatId = uid + "-" + chatId;
        }
        return loveApp.doChat(message, chatId);
    }

    @GetMapping(value = "/love_app/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> doChatWithLoveAppSSE(String message, String chatId, HttpServletRequest request) {
        checkGuestLimit(request);
        Object uid = request.getAttribute("userId");
        if (uid != null) {
            chatId = uid + "-" + chatId;
        }
        return loveApp.doChatByStream(message, chatId);
    }

    @GetMapping("/love_app/chat/sse/emitter")
    public SseEmitter doChatWithLoveAppSseEmitter(String message, String chatId, HttpServletRequest request) {
        checkGuestLimit(request);
        Object uid = request.getAttribute("userId");
        if (uid != null) {
            chatId = uid + "-" + chatId;
        }
        SseEmitter emitter = new SseEmitter(180000L);
        loveApp.doChatByStream(message, chatId)
                .subscribe(
                        chunk -> {
                            try {
                                emitter.send(chunk);
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                        },
                        emitter::completeWithError,
                        emitter::complete
                );
        return emitter;
    }

    @GetMapping("/manus/chat")
    public SseEmitter doChatWithManus(String message, HttpServletRequest request) {
        checkGuestLimit(request);
        Object uid = request.getAttribute("userId");
        if (uid != null) {
            message = "[用户" + uid + "] " + message;
        }
        MyManus yuManus = new MyManus(allTools, dashscopeChatModel);
        return yuManus.runStream(message);
    }

    @GetMapping("/love_app/chat/rag")
    public String doChatWithRag(String message, String chatId, HttpServletRequest request) {
        checkGuestLimit(request);
        Object uid = request.getAttribute("userId");
        if (uid != null) {
            chatId = uid + "-" + chatId;
        }
        return loveApp.doChatWithVectorStore(message, chatId);
    }

    /**
     * 查询对话历史
     */
    @GetMapping("/history")
    public List<ChatMessage> getHistory(String chatId, HttpServletRequest request) {
        Object uid = request.getAttribute("userId");
        if (uid != null) {
            chatId = uid + "-" + chatId;
        }
        return chatMessageMapper.selectByChatId(chatId);
    }
}