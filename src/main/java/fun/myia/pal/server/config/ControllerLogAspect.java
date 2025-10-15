package fun.myia.pal.server.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller统一日志切面
 * 
 * 功能：
 * 1. 统一记录所有Controller方法的完整请求信息（参数、响应、执行时间等）
 * 2. 在方法执行完成后统一输出一条包含完整信息的日志
 * 3. 支持正常请求和异常请求的统一日志格式
 * 4. 记录HTTP请求信息（方法、路径、IP等）
 * 5. 敏感信息自动脱敏处理
 */
@Aspect
@Component
@Slf4j
public class ControllerLogAspect {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    /**
     * 环绕通知：拦截所有Controller方法
     * 切点：所有在controller包下的类的public方法，但排除WeixinController的service方法（微信回调特殊处理）
     */
    @Around("execution(public * fun.myia.pal.server.controller..*(..)) && !execution(public String fun.myia.pal.server.controller.WeixinController.service(..))")
    public Object logControllerMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        
        // 获取方法信息
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = method.getName();
        
        // 获取HTTP请求信息
        HttpServletRequest request = getCurrentRequest();
        String httpMethod = request != null ? request.getMethod() : "UNKNOWN";
        String requestUri = request != null ? request.getRequestURI() : "UNKNOWN";
        String clientIp = getClientIp(request);
        
        // 获取方法参数
        Object[] args = joinPoint.getArgs();
        String[] paramNames = signature.getParameterNames();
        
        Object result = null;
        Exception exception = null;
        
        try {
            // 执行原方法
            result = joinPoint.proceed();
            return result;
        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            long endTime = System.currentTimeMillis();
            long executionTime = endTime - startTime;
            
            // 统一记录完整的请求日志
            logCompleteRequest(className, methodName, httpMethod, requestUri, clientIp, 
                             paramNames, args, result, exception, executionTime);
        }
    }

    /**
     * 统一记录完整的请求日志
     */
    private void logCompleteRequest(String className, String methodName, String httpMethod, 
                                   String requestUri, String clientIp, String[] paramNames, Object[] args,
                                   Object result, Exception exception, long executionTime) {
        try {
            Map<String, Object> logInfo = new HashMap<>();
            
            // 基本信息
            logInfo.put("controller", className);
            logInfo.put("method", methodName);
            logInfo.put("httpMethod", httpMethod);
            logInfo.put("uri", requestUri);
            logInfo.put("clientIp", clientIp);
            logInfo.put("executionTime", executionTime + "ms");
            
            // 构建请求参数信息
            Map<String, Object> params = new HashMap<>();
            if (paramNames != null && args != null) {
                for (int i = 0; i < Math.min(paramNames.length, args.length); i++) {
                    if (args[i] != null) {
                        // 对于敏感信息进行脱敏处理
                        if (isSensitiveParam(paramNames[i])) {
                            params.put(paramNames[i], "***");
                        } else if (isSimpleType(args[i])) {
                            params.put(paramNames[i], args[i]);
                        } else {
                            // 对于复杂对象，转换为JSON字符串（限制长度）
                            String jsonStr = objectMapper.writeValueAsString(args[i]);
                            params.put(paramNames[i], jsonStr.length() > 500 ? 
                                jsonStr.substring(0, 500) + "..." : jsonStr);
                        }
                    }
                }
            }
            logInfo.put("requestParams", params);
            
            // 处理响应结果和异常
            if (exception != null) {
                // 异常情况
                logInfo.put("status", "ERROR");
                logInfo.put("exception", exception.getClass().getSimpleName());
                logInfo.put("errorMessage", exception.getMessage());
                
                // 根据执行时间选择不同的日志级别和emoji
                String emoji = executionTime > 5000 ? "🐌❌" : "❌";
                log.error("{} API请求异常 - {}", emoji, objectMapper.writeValueAsString(logInfo));
            } else {
                // 正常情况
                logInfo.put("status", "SUCCESS");
                
                // 处理响应结果
                if (result instanceof ResponseEntity) {
                    ResponseEntity<?> responseEntity = (ResponseEntity<?>) result;
                    logInfo.put("httpStatus", responseEntity.getStatusCode().value());
                    
                    // 记录响应体信息（限制长度）
                    Object body = responseEntity.getBody();
                    if (body != null) {
                        if (isSimpleType(body)) {
                            logInfo.put("responseBody", body);
                        } else {
                            String jsonStr = objectMapper.writeValueAsString(body);
                            logInfo.put("responseBody", jsonStr.length() > 1000 ? 
                                jsonStr.substring(0, 1000) + "..." : jsonStr);
                        }
                    }
                } else if (result != null) {
                    if (isSimpleType(result)) {
                        logInfo.put("result", result);
                    } else {
                        String jsonStr = objectMapper.writeValueAsString(result);
                        logInfo.put("result", jsonStr.length() > 1000 ? 
                            jsonStr.substring(0, 1000) + "..." : jsonStr);
                    }
                }
                
                // 根据执行时间选择不同的日志级别和emoji
                if (executionTime > 5000) {
                    log.warn("🐌 API请求完成(慢查询) - {}", objectMapper.writeValueAsString(logInfo));
                } else if (executionTime > 1000) {
                    log.info("⚡ API请求完成 - {}", objectMapper.writeValueAsString(logInfo));
                } else {
                    log.info("✅ API请求完成 - {}", objectMapper.writeValueAsString(logInfo));
                }
            }
            
        } catch (Exception e) {
            log.warn("记录API请求日志失败: {}", e.getMessage());
        }
    }

    /**
     * 获取当前HTTP请求
     */
    private HttpServletRequest getCurrentRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取客户端IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return "UNKNOWN";
        }
        
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        
        // 处理多个IP的情况，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        
        return ip != null ? ip : "UNKNOWN";
    }

    /**
     * 判断是否为敏感参数
     */
    private boolean isSensitiveParam(String paramName) {
        if (paramName == null) {
            return false;
        }
        String lowerName = paramName.toLowerCase();
        return lowerName.contains("password") || 
               lowerName.contains("secret") || 
               lowerName.contains("token") ||
               lowerName.contains("key");
    }

    /**
     * 判断是否为简单类型
     */
    private boolean isSimpleType(Object obj) {
        if (obj == null) {
            return true;
        }
        Class<?> clazz = obj.getClass();
        return clazz.isPrimitive() ||
               clazz == String.class ||
               clazz == Boolean.class ||
               clazz == Byte.class ||
               clazz == Short.class ||
               clazz == Integer.class ||
               clazz == Long.class ||
               clazz == Float.class ||
               clazz == Double.class ||
               clazz == Character.class ||
               Number.class.isAssignableFrom(clazz);
    }
} 