package com.sf.quality.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.quality.model.entity.BWaveProcessPlanNodeJoinDefaultValue;

import java.util.List;

/**
 * <p>
 * 流程策划节点关联默认值配置Service
 * </p>
 *
 * @author system
 * @since 2025-01-09
 */
public interface IBWaveProcessPlanNodeJoinDefaultValueService extends IService<BWaveProcessPlanNodeJoinDefaultValue> {

    /**
     * 根据节点关联ID查询默认值列表
     *
     * @param nodeJoinId 节点关联ID
     * @return 默认值列表
     */
    List<BWaveProcessPlanNodeJoinDefaultValue> getByNodeJoinId(Long nodeJoinId);

    /**
     * 根据版本ID查询所有默认值列表
     *
     * @param versionId 版本ID
     * @return 默认值列表
     */
    List<BWaveProcessPlanNodeJoinDefaultValue> getByVersionId(Long versionId);

    /**
     * 根据版本ID删除所有默认值配置
     *
     * @param versionId 版本ID
     * @return 是否成功
     */
    Boolean deleteByVersionId(Long versionId);
}
