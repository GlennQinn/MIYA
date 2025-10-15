package fun.myia.pal.server.controller;

import fun.myia.pal.server.service.StorybookCoverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/storybook-cover")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "绘本封面管理", description = "绘本封面生成和管理功能")
public class StorybookCoverController {

    private final StorybookCoverService storybookCoverService;

    @PostMapping("/generate")
    @Operation(summary = "生成封面", description = "从PDF文件生成封面图片")
    public ResponseEntity<Map<String, Object>> generateCover(
            @Parameter(description = "PDF文件URL")
            @RequestParam String pdfUrl) {

        try {
            log.info("开始生成封面，PDF URL: {}", pdfUrl);
            
            // 验证PDF文件
            if (!storybookCoverService.isValidPdf(pdfUrl)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "无效的PDF文件"
                ));
            }
            
            // 生成封面
            String coverUrl = storybookCoverService.generateCoverFromPdf(pdfUrl);
            
            if (coverUrl != null) {
                log.info("封面生成成功，封面URL: {}", coverUrl);
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "封面生成成功",
                        "coverUrl", coverUrl
                ));
            } else {
                log.warn("封面生成失败");
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "封面生成失败"
                ));
            }
        } catch (Exception e) {
            log.error("生成封面时发生异常: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "生成封面时发生异常: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/validate-pdf")
    @Operation(summary = "验证PDF文件", description = "检查PDF文件是否有效")
    public ResponseEntity<Map<String, Object>> validatePdf(
            @Parameter(description = "PDF文件URL")
            @RequestParam String pdfUrl) {

        try {
            boolean isValid = storybookCoverService.isValidPdf(pdfUrl);
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "isValid", isValid,
                    "message", isValid ? "PDF文件有效" : "PDF文件无效"
            ));
        } catch (Exception e) {
            log.error("验证PDF文件时发生异常: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "isValid", false,
                    "message", "验证PDF文件时发生异常: " + e.getMessage()
            ));
        }
    }
}
