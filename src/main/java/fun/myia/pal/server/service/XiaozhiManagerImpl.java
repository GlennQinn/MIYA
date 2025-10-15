package fun.myia.pal.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fun.myia.pal.server.dto.DeviceRegisterDTO;
import fun.myia.pal.server.dto.DeviceUnBindDTO;
import lombok.Getter;
import lombok.Setter;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class XiaozhiManagerImpl implements XiaozhiManager {

    @Value("${xiaozhi-manager.api.base-url}")
    private String managerApiBaseUrl;

    @Value("${xiaozhi-manager.api.agentId}")
    private String agentId;

    private final OkHttpClient client = new OkHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void bindDevice(String deviceCode) {
        String url = managerApiBaseUrl + "/device/bind/" + agentId + "/" + deviceCode;
        log.info("绑定设备API调用 - URL: {}", url);
        
        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer 74dc4387b245e127a6063db2df29c405")
                .post(RequestBody.create(new byte[0], null))
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String body = response.body() != null ? response.body().string() : "null";
            log.info("绑定设备API响应 - deviceCode: {}, statusCode: {}, message: {}, body: {}",
                    deviceCode, response.code(), response.message(), body);

            if (!response.isSuccessful()) {
                log.error("绑定设备失败 - deviceCode: {}, statusCode: {}, message: {}, body: {}",
                        deviceCode, response.code(), response.message(), body);
                throw new RuntimeException("bindDevice failed: HTTP " + response.code());
            }

            // ✅ 解析 body，提取 code 和 msg
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode json = objectMapper.readTree(body);
            int code = json.path("code").asInt();
            String msg = json.path("msg").asText();

            if (code != 0) {
                throw new RuntimeException("bindDevice failed: " + msg);
            }

            log.info("设备绑定成功 - deviceCode: {}, agentId: {}", deviceCode, agentId);
        } catch (IOException e) {
            log.error("绑定设备网络异常 - deviceCode: {}, error: {}", deviceCode, e.getMessage(), e);
            throw new RuntimeException("bindDevice error", e);
        } catch (Exception e) {
            log.error("绑定设备未知异常 - deviceCode: {}, error: {}", deviceCode, e.getMessage(), e);
            throw new RuntimeException("bindDevice error", e);
        }
    }

    @Override
    public void unbindDevice(DeviceUnBindDTO unDeviveBind) {
        String url = managerApiBaseUrl + "/device/unbind";
        log.info("解绑设备API调用 - URL: {}", url);

        try {
            String json = objectMapper.writeValueAsString(unDeviveBind);
            log.debug("解绑设备请求参数 - JSON: {}", json);

            RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
            Request request = new Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer 74dc4387b245e127a6063db2df29c405") // ✅ 添加授权头
                    .post(body)
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "null";
                log.info("解绑设备API响应 - statusCode: {}, message: {}, body: {}",
                        response.code(), response.message(), responseBody);

                if (!response.isSuccessful()) {
                    log.error("解绑设备失败（HTTP错误） - statusCode: {}, message: {}, body: {}, deviceUnBindDTO: {}",
                            response.code(), response.message(), responseBody, unDeviveBind);
                    throw new RuntimeException("unbindDevice failed: HTTP " + response.code());
                }

                // ✅ 检查业务 code
                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode jsonNode = objectMapper.readTree(responseBody);
                int code = jsonNode.path("code").asInt();
                String msg = jsonNode.path("msg").asText();

                if (code != 0) {
                    log.error("解绑设备失败（业务错误） - code: {}, msg: {}, deviceUnBindDTO: {}",
                            code, msg, unDeviveBind);
                    throw new RuntimeException("unbindDevice failed: " + msg);
                }

                log.info("设备解绑成功 - deviceUnBindDTO: {}", unDeviveBind);
            }
        } catch (IOException e) {
            log.error("解绑设备网络异常 - deviceUnBindDTO: {}, error: {}", unDeviveBind, e.getMessage(), e);
            throw new RuntimeException("unbindDevice error", e);
        } catch (Exception e) {
            log.error("解绑设备未知异常 - deviceUnBindDTO: {}, error: {}", unDeviveBind, e.getMessage(), e);
            throw new RuntimeException("unbindDevice error", e);
        }
    }

    // 内部静态Result类
    @Setter
    @Getter
    public static class Result<T> {
        private int code;
        private String msg;
        private T data;
    }
}