package fun.myia.pal.server.repository;

import fun.myia.pal.server.entity.Storybook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * 绘本Repository
 */
@RepositoryRestResource(path = "storybook", collectionResourceRel = "storybook")
public interface StorybookRepository extends PagingAndSortingRepository<Storybook, Long>, CrudRepository<Storybook, Long> {

    /**
     * 根据微信ID和状态查询绘本列表，按上传日期降序排列
     */
    List<Storybook> findByWxIdAndStatusOrderByUploadTimeDesc(String wxId, Integer status);

    /**
     * 根据微信ID和状态分页查询绘本列表
     */
    Page<Storybook> findByWxIdAndStatus(String wxId, Integer status, Pageable pageable);

    /**
     * 根据孩子ID和状态查询绘本列表，按上传日期降序排列
     */
    List<Storybook> findByChildIdAndStatusOrderByUploadTimeDesc(Long childId, Integer status);

    /**
     * 根据孩子ID和状态分页查询绘本列表
     */
    Page<Storybook> findByChildIdAndStatus(Long childId, Integer status, Pageable pageable);

    /**
     * 根据微信ID、孩子ID和状态查询绘本列表，按上传日期降序排列
     */
    List<Storybook> findByWxIdAndChildIdAndStatusOrderByUploadTimeDesc(String wxId, Long childId, Integer status);

    /**
     * 根据微信ID、孩子ID和状态分页查询绘本列表
     */
    Page<Storybook> findByWxIdAndChildIdAndStatus(String wxId, Long childId, Integer status, Pageable pageable);

    /**
     * 统计微信ID对应的绘本数量
     */
    long countByWxIdAndStatus(String wxId, Integer status);

    /**
     * 统计孩子ID对应的绘本数量
     */
    long countByChildIdAndStatus(Long childId, Integer status);

    /**
     * 根据ID、微信ID和状态查询绘本（用于权限验证）
     */
    Optional<Storybook> findByIdAndWxIdAndStatus(Long id, String wxId, Integer status);

    /**
     * 根据微信ID、状态和时间范围查询绘本
     */
        List<Storybook> findByWxIdAndStatusAndUploadTimeBetween(String wxId, Integer status,
                                                          Date startDate, Date endDate);

    /**
     * 根据关键词搜索绘本（搜索名称和描述）
     */
    @Query("SELECT s FROM Storybook s WHERE s.status = :status AND " +
           "(s.name LIKE %:keyword% OR s.description LIKE %:keyword% OR s.recognizedTitle LIKE %:keyword%)")
    Page<Storybook> searchByKeyword(@Param("keyword") String keyword, @Param("status") Integer status, Pageable pageable);

    /**
     * 根据关键词和微信ID搜索绘本
     */
    @Query("SELECT s FROM Storybook s WHERE s.wxId = :wxId AND s.status = :status AND " +
           "(s.name LIKE %:keyword% OR s.description LIKE %:keyword% OR s.recognizedTitle LIKE %:keyword%)")
    Page<Storybook> searchByKeywordAndWxId(@Param("keyword") String keyword, @Param("wxId") String wxId,
                                          @Param("status") Integer status, Pageable pageable);

    /**
     * 根据关键词和孩子ID搜索绘本
     */
    @Query("SELECT s FROM Storybook s WHERE s.childId = :childId AND s.status = :status AND " +
           "(s.name LIKE %:keyword% OR s.description LIKE %:keyword% OR s.recognizedTitle LIKE %:keyword%)")
    Page<Storybook> searchByKeywordAndChildId(@Param("keyword") String keyword, @Param("childId") Long childId,
                                             @Param("status") Integer status, Pageable pageable);

    /**
     * 根据关键词、微信ID和孩子ID搜索绘本
     */
    @Query("SELECT s FROM Storybook s WHERE s.wxId = :wxId AND s.childId = :childId AND s.status = :status AND " +
           "(s.name LIKE %:keyword% OR s.description LIKE %:keyword% OR s.recognizedTitle LIKE %:keyword%)")
    Page<Storybook> searchByKeywordAndWxIdAndChildId(@Param("keyword") String keyword, @Param("wxId") String wxId,
                                                     @Param("childId") Long childId, @Param("status") Integer status, Pageable pageable);

    /**
     * 查询未识别标题的绘本列表
     */
    List<Storybook> findByTitleRecognizedAndStatusOrderByUploadTimeAsc(boolean titleRecognized, Integer status);
} 