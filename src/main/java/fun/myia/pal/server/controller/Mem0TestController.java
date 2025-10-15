package fun.myia.pal.server.controller;

import fun.myia.pal.server.service.DifyLLM;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;

/**
 * Mem0记忆功能测试接口
 */
@RestController
@RequestMapping("/api/mem0")
@Slf4j
@Tag(name = "Mem0 Test API", description = "Mem0记忆功能测试接口")
public class Mem0TestController {

    @Autowired
    private DifyLLM difyLLM;

    @Value("${custom.llm.dify.mem0ApiKey}")
    private String mem0ApiKey;

    /**
     * 测试Mem0记忆功能
     * GET /api/mem0/test?message=你好我叫张三&userId=test_user
     */
    @GetMapping("/test")
    @Operation(summary = "测试Mem0记忆功能", description = "使用集成了Mem0的Dify应用进行对话测试")
    public String testMem0(@RequestParam String message,
                          @RequestParam(defaultValue = "test_user") String userId) {
        log.info("测试Mem0记忆功能：用户={}, 消息={}", userId, message);

        String response = difyLLM.chat(message, userId, new ArrayList<>(), mem0ApiKey);
        log.info("Mem0回复：{}", response);

        return response;
    }
}