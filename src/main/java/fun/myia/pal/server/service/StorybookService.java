package fun.myia.pal.server.service;

import fun.myia.pal.server.entity.Storybook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 绘本服务接口
 */
public interface StorybookService {

    /**
     * 保存绘本
     */
    Storybook saveStorybook(Storybook storybook);

    /**
     * 根据微信ID获取绘本列表
     */
    Page<Storybook> getStorybooksByWxId(String wxId, Pageable pageable);

    /**
     * 根据微信ID和孩子ID获取绘本列表
     */
    Page<Storybook> getStorybooksByWxIdAndChildId(String wxId, Long childId, Pageable pageable);

    /**
     * 根据ID获取绘本详情
     */
    Storybook getStorybookById(Long id);

    /**
     * 删除绘本（软删除）
     */
    boolean deleteStorybook(Long id, String wxId);

    /**
     * 统计用户的绘本数量
     */
    long countStorybooksByWxId(String wxId);

    /**
     * 统计孩子的绘本数量
     */
    long countStorybooksByChildId(Long childId);

    /**
     * 搜索绘本
     */
    Page<Storybook> searchStorybooks(String wxId, String keyword, Pageable pageable);
} 