package fun.myia.pal.server.service;

import com.aliyun.oss.OSS;
import fun.myia.pal.server.entity.Storybook;
import fun.myia.pal.server.repository.StorybookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 绘本服务实现类
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class StorybookServiceImpl implements StorybookService {

    private final StorybookRepository storybookRepository;
    private final OSS ossClient; // 注入单例的OSS客户端
    private final StorybookCoverService storybookCoverService;

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.bucket}")
    private String bucket;

    @Value("${aliyun.oss.domain}")
    private String domain;

    @Override
    public Storybook saveStorybook(Storybook storybook) {
        log.info("开始保存绘本元数据，wxId: {}, name: {}", storybook.getWxId(), storybook.getName());

        // 直接保存，默认值由实体的@PrePersist方法自动设置
        Storybook savedStorybook = storybookRepository.save(storybook);

        log.info("绘本元数据保存成功，ID: {}", savedStorybook.getId());

        // 如果是PDF文件且未生成封面，则异步生成封面
        if (!savedStorybook.getIsImage() && !savedStorybook.getCoverGenerated()) {
            generateCoverAsync(savedStorybook);
        }

        return savedStorybook;
    }

    /**
     * 异步生成绘本封面
     * @param storybook 绘本对象
     */
    private void generateCoverAsync(Storybook storybook) {
        try {
            log.info("开始异步生成绘本封面，ID: {}, URL: {}", storybook.getId(), storybook.getOssUrl());
            
            // 生成封面
            String coverUrl = storybookCoverService.generateCoverFromPdf(storybook.getOssUrl());
            
            if (coverUrl != null) {
                // 更新绘本的封面信息
                storybook.setCoverUrl(coverUrl);
                storybook.setCoverGenerated(true);
                storybookRepository.save(storybook);
                
                log.info("绘本封面生成成功，ID: {}, 封面URL: {}", storybook.getId(), coverUrl);
            } else {
                log.warn("绘本封面生成失败，ID: {}", storybook.getId());
            }
        } catch (Exception e) {
            log.error("生成绘本封面时发生异常，ID: {}, 错误: {}", storybook.getId(), e.getMessage(), e);
        }
    }

    /**
     * 替换OSS URL中的域名为配置的自定义域名
     * @param storybook 绘本对象
     * @return 替换域名后的绘本对象
     */
    private Storybook replaceOssUrlDomain(Storybook storybook) {
        if (storybook == null || !StringUtils.hasText(domain)) {
            return storybook;
        }

        try {
            // 替换主文件URL
            if (StringUtils.hasText(storybook.getOssUrl())) {
                String originalUrl = storybook.getOssUrl();
                String newUrl = replaceUrlDomain(originalUrl);
                
                if (!originalUrl.equals(newUrl)) {
                    storybook.setOssUrl(newUrl);
                    log.debug("OSS URL域名替换: {} -> {}", originalUrl, newUrl);
                }
            }
            
            // 替换封面URL
            if (StringUtils.hasText(storybook.getCoverUrl())) {
                String originalCoverUrl = storybook.getCoverUrl();
                String newCoverUrl = replaceUrlDomain(originalCoverUrl);
                
                if (!originalCoverUrl.equals(newCoverUrl)) {
                    storybook.setCoverUrl(newCoverUrl);
                    log.debug("封面URL域名替换: {} -> {}", originalCoverUrl, newCoverUrl);
                }
            }
        } catch (Exception e) {
            log.warn("OSS URL域名替换失败: {}, 错误: {}", storybook.getOssUrl(), e.getMessage());
        }

        return storybook;
    }

    /**
     * 替换URL中的域名
     * @param originalUrl 原始URL
     * @return 替换域名后的URL
     */
    private String replaceUrlDomain(String originalUrl) {
        if (!StringUtils.hasText(originalUrl) || !StringUtils.hasText(domain)) {
            return originalUrl;
        }

        try {
            // 匹配并替换OSS域名
            // 支持格式：https://bucket.endpoint/path 或 http://bucket.endpoint/path
            String bucketDomain = bucket + "." + endpoint;
            
            if (originalUrl.contains(bucketDomain)) {
                // 替换为自定义域名格式: https://domain/path
                return originalUrl.replace(bucketDomain, domain);
            }
            
            // 如果URL已经是自定义域名，则不做处理
            if (originalUrl.contains(domain)) {
                return originalUrl;
            }
            
            // 尝试替换其他OSS格式
            if (originalUrl.contains(endpoint)) {
                // 处理其他可能的OSS URL格式
                return originalUrl.replace(endpoint, domain);
            }
            
            return originalUrl;
        } catch (Exception e) {
            log.warn("URL域名替换失败: {}, 错误: {}", originalUrl, e.getMessage());
            return originalUrl;
        }
    }

    /**
     * 批量替换绘本列表中的OSS URL域名
     * @param storybooks 绘本列表
     * @return 替换域名后的绘本列表
     */
    private List<Storybook> replaceOssUrlDomainBatch(List<Storybook> storybooks) {
        if (storybooks == null || storybooks.isEmpty()) {
            return storybooks;
        }

        return storybooks.stream()
                .map(this::replaceOssUrlDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Storybook> getStorybooksByWxId(String wxId, Pageable pageable) {
        log.debug("根据微信ID分页查询绘本列表，wxId: {}, page: {}, size: {}",
                wxId, pageable.getPageNumber(), pageable.getPageSize());

        Page<Storybook> originalPage = storybookRepository.findByWxIdAndStatus(wxId, 0, pageable);
        
        // 替换OSS URL域名
        List<Storybook> processedStorybooks = replaceOssUrlDomainBatch(originalPage.getContent());
        
        return new PageImpl<>(processedStorybooks, pageable, originalPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Storybook> getStorybooksByWxIdAndChildId(String wxId, Long childId, Pageable pageable) {
        log.debug("根据微信ID和孩子ID分页查询绘本列表，wxId: {}, childId: {}, page: {}, size: {}",
                wxId, childId, pageable.getPageNumber(), pageable.getPageSize());

        Page<Storybook> originalPage = storybookRepository.findByChildIdAndStatus( childId, 0, pageable);
        
        // 替换OSS URL域名
        List<Storybook> processedStorybooks = replaceOssUrlDomainBatch(originalPage.getContent());
        
        return new PageImpl<>(processedStorybooks, pageable, originalPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Storybook getStorybookById(Long id) {
        log.debug("根据ID查询绘本详情，id: {}", id);

        Optional<Storybook> optional = storybookRepository.findById(id);
        if (optional.isPresent()) {
            Storybook storybook = optional.get();
            // 只返回正常状态的绘本
            if (storybook.getStatus() == 0) {
                // 替换OSS URL域名
                return replaceOssUrlDomain(storybook);
            }
        }
        return null;
    }

    @Override
    @Transactional
    public boolean deleteStorybook(Long id, String wxId) {
        log.info("尝试删除绘本，id: {}, wxId: {}", id, wxId);

        // 查找绘本并验证权限
        Optional<Storybook> optionalStorybook = storybookRepository.findByIdAndWxIdAndStatus(id, wxId, 0);
        
        if (optionalStorybook.isPresent()) {
            Storybook storybook = optionalStorybook.get();
            
            // 删除OSS文件
            deleteOssFile(storybook.getOssUrl());
            
            // 执行软删除
            storybook.setStatus(1);
            storybookRepository.save(storybook);
            
            log.info("绘本删除成功，id: {}, name: {}", id, storybook.getName());
            return true;
        } else {
            log.warn("绘本删除失败，找不到绘本或无权限，id: {}, wxId: {}", id, wxId);
            return false;
        }
    }

    /**
     * 删除OSS文件
     * @param ossUrl OSS文件URL
     */
    private void deleteOssFile(String ossUrl) {
        if (!StringUtils.hasText(ossUrl)) {
            log.warn("OSS URL为空，跳过删除");
            return;
        }
        
        try {
            // 从OSS URL中提取object key
            String objectKey = extractObjectKeyFromUrl(ossUrl);
            if (!StringUtils.hasText(objectKey)) {
                log.warn("无法从URL中提取对象键，跳过删除，URL: {}", ossUrl);
                return;
            }
            
            // 使用注入的OSS客户端（线程安全，无需关闭）
            if (ossClient.doesObjectExist(bucket, objectKey)) {
                ossClient.deleteObject(bucket, objectKey);
                log.info("OSS文件删除成功，object key: {}", objectKey);
            } else {
                log.warn("OSS文件不存在，object key: {}", objectKey);
            }
            
        } catch (Exception e) {
            log.error("删除OSS文件失败，URL: {}, 错误: {}", ossUrl, e.getMessage(), e);
            // 注意：这里不抛出异常，避免影响数据库的软删除操作
        }
    }

    /**
     * 从OSS URL中提取对象键
     * @param ossUrl OSS文件URL
     * @return 对象键
     */
    private String extractObjectKeyFromUrl(String ossUrl) {
        try {
            // OSS URL格式通常为: https://bucket.endpoint/path/to/file
            // 或者: https://endpoint/bucket/path/to/file
            String bucketDomain = bucket + "." + endpoint;
            
            if (ossUrl.contains(bucketDomain)) {
                // 格式: https://bucket.endpoint/path/to/file
                int index = ossUrl.indexOf(bucketDomain);
                String afterDomain = ossUrl.substring(index + bucketDomain.length());
                return afterDomain.startsWith("/") ? afterDomain.substring(1) : afterDomain;
            } else if (ossUrl.contains(endpoint)) {
                // 格式: https://endpoint/bucket/path/to/file
                int index = ossUrl.indexOf(endpoint);
                String afterEndpoint = ossUrl.substring(index + endpoint.length());
                if (afterEndpoint.startsWith("/" + bucket + "/")) {
                    return afterEndpoint.substring(("/" + bucket + "/").length());
                }
            }
            
            // 尝试提取URL中最后的路径部分
            if (ossUrl.contains("/")) {
                // 简单的提取方式：取最后几个路径段
                String[] parts = ossUrl.split("/");
                if (parts.length >= 2) {
                    // 假设格式为: .../dir/filename
                    String dir = parts[parts.length - 2];
                    String filename = parts[parts.length - 1];
                    return dir + "/" + filename;
                }
            }
            
            log.warn("无法解析OSS URL格式，URL: {}", ossUrl);
            return null;
            
        } catch (Exception e) {
            log.error("解析OSS URL失败，URL: {}, 错误: {}", ossUrl, e.getMessage());
            return null;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countStorybooksByWxId(String wxId) {
        log.debug("统计微信ID对应的绘本数量，wxId: {}", wxId);

        return storybookRepository.countByWxIdAndStatus(wxId, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public long countStorybooksByChildId(Long childId) {
        log.debug("统计孩子ID对应的绘本数量，childId: {}", childId);

        return storybookRepository.countByChildIdAndStatus(childId, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Storybook> searchStorybooks(String wxId, String keyword, Pageable pageable) {
        log.debug("搜索绘本，wxId: {}, keyword: {}, page: {}, size: {}", 
                wxId, keyword, pageable.getPageNumber(), pageable.getPageSize());

        Page<Storybook> originalPage = storybookRepository.searchByKeywordAndWxId(keyword, wxId, 0, pageable);
        
        // 替换OSS URL域名
        List<Storybook> processedStorybooks = replaceOssUrlDomainBatch(originalPage.getContent());
        
        return new PageImpl<>(processedStorybooks, pageable, originalPage.getTotalElements());
    }
} 