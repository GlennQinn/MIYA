# 绘本逻辑删除功能实现

## 概述

绘本管理系统实现了完整的逻辑删除功能，用户删除绘本时不会从数据库中物理删除记录，而是通过设置状态标志位来标记为已删除，确保数据的完整性和可恢复性。

## 数据库设计

### 状态字段设计
```sql
status INT NOT NULL DEFAULT 0 COMMENT '绘本状态（0: 正常, 1: 已删除）'
```

### 状态值定义
- **0**: 正常状态 - 绘本可见，正常显示和使用
- **1**: 已删除状态 - 绘本已被逻辑删除，不会在列表中显示

### 索引优化
```sql
KEY `idx_wx_id_status` (`wx_id`, `status`),
KEY `idx_child_id_status` (`child_id`, `status`)
```
通过复合索引优化查询性能，确保过滤删除状态的查询高效执行。

## 后端实现

### 1. 实体类修改
```java
@Entity
@Table(name = "storybook")
public class Storybook extends BaseEntity {
    /**
     * 绘本状态（0: 正常, 1: 已删除）
     */
    @Column(name = "status", nullable = false)
    private Integer status = 0;
    
    // ... 其他字段
}
```

### 2. Repository层
所有查询方法都增加了状态过滤：
```java
// 按状态查询
Page<Storybook> findByWxIdAndStatus(String wxId, Integer status, Pageable pageable);
Page<Storybook> findByWxIdAndChildIdAndStatus(String wxId, Long childId, Integer status, Pageable pageable);

// 权限验证查询（用于删除操作）
Optional<Storybook> findByIdAndWxIdAndStatus(Long id, String wxId, Integer status);

// 统计查询
long countByWxIdAndStatus(String wxId, Integer status);
long countByChildIdAndStatus(Long childId, Integer status);

// 搜索查询
@Query("SELECT s FROM Storybook s WHERE s.wxId = :wxId AND s.status = :status AND " +
       "(s.name LIKE %:keyword% OR s.description LIKE %:keyword% OR s.recognizedTitle LIKE %:keyword%)")
Page<Storybook> searchByKeywordAndWxId(@Param("keyword") String keyword, @Param("wxId") String wxId,
                                      @Param("status") Integer status, Pageable pageable);
```

### 3. Service层实现
```java
@Service
@Transactional
public class StorybookServiceImpl implements StorybookService {
    
    // 获取绘本列表 - 只返回未删除的绘本
    @Override
    public Page<Storybook> getStorybooksByWxId(String wxId, Pageable pageable) {
        return storybookRepository.findByWxIdAndStatus(wxId, 0, pageable);
    }
    
    // 获取绘本详情 - 验证状态
    @Override
    public Storybook getStorybookById(Long id) {
        Optional<Storybook> storybookOpt = storybookRepository.findById(id);
        if (storybookOpt.isPresent() && Integer.valueOf(0).equals(storybookOpt.get().getStatus())) {
            return storybookOpt.get();
        }
        return null; // 不存在或已删除
    }
    
    // 逻辑删除 - 设置状态为1
    @Override
    public boolean deleteStorybook(Long id, String wxId) {
        Optional<Storybook> storybookOpt = storybookRepository.findByIdAndWxIdAndStatus(id, wxId, 0);
        
        if (storybookOpt.isEmpty()) {
            return false; // 不存在或无权限
        }
        
        Storybook storybook = storybookOpt.get();
        storybook.setStatus(1); // 逻辑删除
        storybookRepository.save(storybook);
        return true;
    }
    
    // 统计 - 只统计未删除的绘本
    @Override
    public long countStorybooksByWxId(String wxId) {
        return storybookRepository.countByWxIdAndStatus(wxId, 0);
    }
}
```

### 4. Controller层
```java
@RestController
@RequestMapping("/storybook")
public class StorybookController {
    
    @DeleteMapping("/{id}")
    @Operation(summary = "删除绘本", description = "软删除指定的绘本")
    public ResponseEntity<Map<String, Object>> deleteStorybook(
            @PathVariable Long id,
            @RequestParam String wxId) throws Exception {
        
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
}
```

## 前端处理

### 小程序删除逻辑
```javascript
// 删除绘本
async deleteStorybook() {
  if (!this.data.selectedStorybook || !this.data.selectedStorybook.id) {
    wx.showToast({
      title: '绘本信息错误',
      icon: 'error'
    });
    return;
  }

  // 确认删除
  const confirmResult = await wx.showModal({
    title: '确认删除',
    content: `确定要删除绘本"${this.data.selectedStorybook.name}"吗？`,
    confirmText: '删除',
    confirmColor: '#ff4444'
  });

  if (!confirmResult.confirm) {
    return;
  }

  this.setData({ deleteLoading: true });

  try {
    const app = getApp()
    const userInfo = app.globalData.userInfo || wx.getStorageSync('userInfo')
    const wxId = userInfo.wxId || userInfo.openid;
    
    const response = await new Promise((resolve, reject) => {
      config.request({
        url: `/storybook/${this.data.selectedStorybook.id}?wxId=${wxId}`,
        method: 'DELETE',
        success: resolve,
        fail: reject
      });
    });

    if (response.statusCode === 200) {
      wx.showToast({
        title: '删除成功',
        icon: 'success'
      });

      // 关闭弹窗
      this.closeStorybookModal();

      // 重新加载绘本列表
      await this.loadStorybooks();
    } else {
      wx.showToast({
        title: '删除失败',
        icon: 'error'
      });
    }

  } catch (error) {
    console.error('删除绘本失败:', error);
    wx.showToast({
      title: '网络错误',
      icon: 'error'
    });
  } finally {
    this.setData({ deleteLoading: false });
  }
}
```

## 数据库迁移

### 执行迁移脚本
```bash
# 使用Docker管理脚本
./docker/manage.sh enter mysql

# 或直接连接数据库执行
mysql -u root -p pal_server < src/main/resources/sql/20250626_fix_storybook_status_type.sql
```

### 迁移内容
1. **字段类型确认**: 确保status字段为INT类型
2. **默认值设置**: 设置默认值为0（正常状态）
3. **数据验证**: 检查现有数据的状态值分布

## 功能特性

### 1. 数据安全
- ✅ 删除操作不会物理删除数据
- ✅ 误删除的数据可以通过修改状态恢复
- ✅ 保留完整的数据历史记录

### 2. 权限控制
- ✅ 只能删除自己上传的绘本
- ✅ 通过wxId验证用户权限
- ✅ 删除前验证绘本存在性和权限

### 3. 查询优化
- ✅ 所有列表查询自动过滤已删除数据
- ✅ 使用复合索引优化查询性能
- ✅ 统计功能只计算有效数据

### 4. 用户体验
- ✅ 删除前确认提示
- ✅ 删除成功后自动刷新列表
- ✅ 清晰的错误提示和状态反馈

## 测试验证

### 1. 删除功能测试
```bash
# 测试删除绘本
curl -X DELETE "http://localhost:8080/storybook/1?wxId=test_wx_id"

# 验证绘本不再出现在列表中
curl "http://localhost:8080/storybook/list?wxId=test_wx_id"

# 验证绘本详情返回空
curl "http://localhost:8080/storybook/1"
```

### 2. 数据库验证
```sql
-- 检查状态分布
SELECT status, COUNT(*) as count FROM storybook GROUP BY status;

-- 检查已删除的绘本
SELECT id, name, status, wx_id FROM storybook WHERE status = 1;

-- 验证逻辑删除后的查询
SELECT * FROM storybook WHERE wx_id = 'test_wx_id' AND status = 0;
```

## 恢复机制

### 管理员恢复功能（可选）
```sql
-- 恢复误删除的绘本
UPDATE storybook SET status = 0 WHERE id = ? AND status = 1;

-- 查询所有已删除的绘本
SELECT id, name, wx_id, upload_date 
FROM storybook 
WHERE status = 1 
ORDER BY upload_date DESC;
```

## 总结

绘本逻辑删除功能确保了：

1. **数据完整性**: 删除操作不会丢失数据
2. **用户体验**: 删除后绘本立即从列表中消失
3. **性能优化**: 通过索引优化查询性能
4. **权限安全**: 严格的权限验证机制
5. **可恢复性**: 支持数据恢复（管理员功能）

该实现遵循了软删除的最佳实践，在保证功能完整性的同时，确保了数据的安全性和系统的稳定性。 