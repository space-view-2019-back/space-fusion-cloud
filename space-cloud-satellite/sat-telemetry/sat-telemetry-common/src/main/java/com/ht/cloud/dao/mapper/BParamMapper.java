package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BParam;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-23
 */
public interface BParamMapper extends BaseMapper<BParam> {

    void dropRoleParam(@Param("paramIdList") List<Long> paramIdList);

    void dropUserParam(@Param("paramIdList") List<Long> paramIdList);
}
