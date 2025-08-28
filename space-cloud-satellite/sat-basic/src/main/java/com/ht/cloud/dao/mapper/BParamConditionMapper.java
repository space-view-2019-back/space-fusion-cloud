package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BParamCondition;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wang
 * @since 2023-03-28
 */
public interface BParamConditionMapper extends BaseMapper<BParamCondition> {

    List<BParamCondition> getParamConditionList(
            @Param("reportId") Long reportId,
            @Param("satelliteId") Long satelliteId,
            @Param("assignIdList") Set<Long> assignIdList);
}
