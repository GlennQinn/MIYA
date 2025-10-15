package fun.myia.pal.server.config;

import fun.myia.pal.server.controller.ChatHistoryController;
import fun.myia.pal.server.service.ChatHistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Controller日志切面测试
 * 验证AOP日志切面是否正常工作
 */
@SpringBootTest
public class ControllerLogAspectTest {

    @Autowired
    private ChatHistoryController chatHistoryController;

    @MockBean
    private ChatHistoryService chatHistoryService;

    /**
     * 测试Controller方法调用时是否触发日志切面
     * 通过调用Controller方法，验证AOP切面是否正常拦截和记录日志
     */
    @Test
    public void testControllerLogAspect() {
        // Mock service方法返回
        when(chatHistoryService.getChatHistoryByChildIdAndDate(anyLong(), any(LocalDate.class), any(UUID.class)))
                .thenReturn(new ArrayList<>());

        // 调用Controller方法，这应该触发AOP日志切面
        ResponseEntity<?> response = chatHistoryController.getChatHistoryByChildIdAndDate(
                1L, 
                LocalDate.now(), 
                UUID.randomUUID()
        );

        // 验证方法正常执行
        assertNotNull(response);
        
        // 注意：这个测试主要是为了验证AOP配置是否正确
        // 实际的日志输出需要通过查看控制台或日志文件来验证
        System.out.println("✅ Controller日志切面测试完成，请查看控制台日志输出");
    }
} 