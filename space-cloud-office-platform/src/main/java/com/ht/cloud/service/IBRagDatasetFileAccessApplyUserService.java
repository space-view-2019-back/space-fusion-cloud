package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.rag.QueryBRagDatasetFileAccessApplyUserDTO;
import com.ht.cloud.model.dto.rag.SaveBRagDatasetFileAccessApplyUserDTO;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyUser;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyUserVo;

import java.util.List;

/**
 * <p>
 * 知识库文件可访问性审批部门负责人表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
public interface IBRagDatasetFileAccessApplyUserService extends IService<BRagDatasetFileAccessApplyUser> {

    /**
     * 分页查询
     *
     * @param query 查询参数
     * @return 分页结果
     */
    Page<BRagDatasetFileAccessApplyUserVo> getListPage(QueryBRagDatasetFileAccessApplyUserDTO query);

    /**
     * 新增/修改
     *
     * @param dto 入参
     * @return 实体
     */
    BRagDatasetFileAccessApplyUser saveOrUpdateRagDatasetFileAccessApplyUser(SaveBRagDatasetFileAccessApplyUserDTO dto);

    /**
     * 删除单条
     *
     * @param id 记录ID
     */
    void removeRagDatasetFileAccessApplyUser(Long id);

    /**
     * 批量删除
     *
     * @param ids 记录ID列表
     */
    void batchRemoveRagDatasetFileAccessApplyUser(List<Long> ids);
}