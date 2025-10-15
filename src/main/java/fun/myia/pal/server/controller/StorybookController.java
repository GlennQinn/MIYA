package fun.myia.pal.server.controller;

import fun.myia.pal.server.entity.Storybook;
import fun.myia.pal.server.service.StorybookService;
import fun.myia.pal.server.service.StorybookAnalysisService;
import fun.myia.pal.server.service.StorybookCoverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import java.util.Map;

@RestController
@RequestMapping("/storybook")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "绘本管理", description = "绘本上传、查看、删除等功能")
public class StorybookController {

    private final StorybookService storybookService;
    private final StorybookAnalysisService storybookAnalysisService;
    private final StorybookCoverService storybookCoverService;

    @PostMapping("/upload")
    @Operation(summary = "上传绘本", description = "保存绘本元数据到数据库，并异步调用AI进行内容识别")
    public ResponseEntity<Storybook> uploadStorybook(
            @Valid @RequestBody Storybook storybook) throws Exception {

        // 保存绘本基础信息
        Storybook savedStorybook = storybookService.saveStorybook(storybook);

        // 异步调用AI分析服务进行绘本识别
        log.info("绘本上传成功，开始异步AI分析，ID: {}, 文件: {}",
                savedStorybook.getId(), savedStorybook.getOssUrl());
        storybookAnalysisService.analyzeStorybookAsync(savedStorybook);

        return ResponseEntity.ok(savedStorybook);
    }

    @GetMapping("/list")
    @Operation(summary = "获取绘本列表", description = "分页获取用户的绘本列表")
    public ResponseEntity<Page<Storybook>> getStorybookList(
            @Parameter(description = "微信ID")
            @RequestParam @NotBlank(message = "微信ID不能为空") String wxId,

            @Parameter(description = "孩子ID")
            @RequestParam(required = false) String childId,

            @Parameter(description = "页码", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "页码不能为负数") int page,

            @Parameter(description = "每页大小", example = "10")
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页大小至少为1") @Max(value = 100, message = "每页大小不能超过100") int size,

            @Parameter(description = "排序字段", example = "uploadTime")
            @RequestParam(defaultValue = "uploadTime") String sortBy,

            @Parameter(description = "排序方向", example = "desc")
            @RequestParam(defaultValue = "desc") String sortDirection) throws Exception {

        // 创建排序对象
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Storybook> storybooks;
        if (childId != null && !childId.trim().isEmpty()) {
            try {
                Long childIdLong = Long.valueOf(childId.trim());
                // 根据微信ID和孩子ID查询
                storybooks = storybookService.getStorybooksByWxIdAndChildId(wxId, childIdLong, pageable);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("孩子ID格式不正确");
            }
        } else {
            // 仅根据微信ID查询
            storybooks = storybookService.getStorybooksByWxId(wxId, pageable);
        }

        return ResponseEntity.ok(storybooks);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取绘本详情", description = "根据ID获取绘本详细信息")
    public ResponseEntity<Storybook> getStorybookById(
            @Parameter(description = "绘本ID")
            @PathVariable @Min(value = 1, message = "绘本ID必须为正数") Long id) throws Exception {

        Storybook storybook = storybookService.getStorybookById(id);
        if (storybook == null) {
            throw new IllegalArgumentException("绘本不存在或已被删除");
        }

        return ResponseEntity.ok(storybook);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除绘本", description = "软删除指定的绘本")
    public ResponseEntity<Map<String, Object>> deleteStorybook(
            @Parameter(description = "绘本ID")
            @PathVariable @Min(value = 1, message = "绘本ID必须为正数") Long id,

            @Parameter(description = "微信ID")
            @RequestParam @NotBlank(message = "微信ID不能为空") String wxId) throws Exception {

        boolean deleted = storybookService.deleteStorybook(id, wxId);
        if (!deleted) {
            throw new IllegalArgumentException("绘本不存在或无权限删除");
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "绘本删除成功",
                "id", id
        ));
    }

    @GetMapping("/count")
    @Operation(summary = "获取绘本数量", description = "获取用户的绘本总数")
    public ResponseEntity<Map<String, Object>> getStorybookCount(
            @Parameter(description = "微信ID")
            @RequestParam @NotBlank(message = "微信ID不能为空") String wxId,

            @Parameter(description = "孩子ID")
            @RequestParam(required = false) @Min(value = 1, message = "孩子ID必须为正数") String childId) throws Exception {

        try {
            long count;
            if (childId != null) {
                count = storybookService.countStorybooksByChildId(Long.valueOf(childId));
            } else {
                count = storybookService.countStorybooksByWxId(wxId);
            }

            return ResponseEntity.ok(Map.of(
                    "count", count,
                    "wxId", wxId,
                    "childId", childId
            ));
        } catch (Exception e) {
            log.error("获取绘本数量失败", e);
            return ResponseEntity.ok(Map.of(
                    "count", 0L,
                    "wxId", wxId,
                    "childId", childId,
                    "error", e.getMessage()
            ));
        }
    }

    @GetMapping("/search")
    @Operation(summary = "搜索绘本", description = "根据关键词搜索绘本")
    public ResponseEntity<Page<Storybook>> searchStorybooks(
            @Parameter(description = "微信ID")
            @RequestParam @NotBlank(message = "微信ID不能为空") String wxId,

            @Parameter(description = "搜索关键词")
            @RequestParam @NotBlank(message = "搜索关键词不能为空") String keyword,

            @Parameter(description = "页码", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "页码不能为负数") int page,

            @Parameter(description = "每页大小", example = "10")
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页大小至少为1") @Max(value = 100, message = "每页大小不能超过100") int size) throws Exception {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadTime"));
        Page<Storybook> storybooks = storybookService.searchStorybooks(wxId, keyword, pageable);

        return ResponseEntity.ok(storybooks);
    }

    @PostMapping("/{id}/generate-cover")
    @Operation(summary = "生成绘本封面", description = "为指定的PDF绘本生成封面图片")
    public ResponseEntity<Map<String, Object>> generateCover(
            @Parameter(description = "绘本ID")
            @PathVariable @Min(value = 1, message = "绘本ID必须为正数") Long id,
            
            @Parameter(description = "微信ID")
            @RequestParam @NotBlank(message = "微信ID不能为空") String wxId) throws Exception {

        // 获取绘本信息
        Storybook storybook = storybookService.getStorybookById(id);
        if (storybook == null) {
            throw new IllegalArgumentException("绘本不存在或已被删除");
        }

        // 验证权限
        if (!wxId.equals(storybook.getWxId())) {
            throw new IllegalArgumentException("无权限操作此绘本");
        }

        // 检查是否为PDF文件
        if (storybook.getIsImage()) {
            throw new IllegalArgumentException("图片文件无需生成封面");
        }

        // 检查是否已生成封面
        if (storybook.getCoverGenerated()) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "封面已存在",
                    "coverUrl", storybook.getCoverUrl(),
                    "id", id
            ));
        }

        try {
            // 生成封面
            String coverUrl = storybookCoverService.generateCoverFromPdf(storybook.getOssUrl());
            
            if (coverUrl != null) {
                // 更新绘本的封面信息
                storybook.setCoverUrl(coverUrl);
                storybook.setCoverGenerated(true);
                storybookService.saveStorybook(storybook);
                
                log.info("绘本封面生成成功，ID: {}, 封面URL: {}", id, coverUrl);
                
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "封面生成成功",
                        "coverUrl", coverUrl,
                        "id", id
                ));
            } else {
                log.warn("绘本封面生成失败，ID: {}", id);
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "封面生成失败",
                        "id", id
                ));
            }
        } catch (Exception e) {
            log.error("生成绘本封面时发生异常，ID: {}, 错误: {}", id, e.getMessage(), e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "封面生成失败: " + e.getMessage(),
                    "id", id
            ));
        }
    }
} 