package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BWatchRule;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */
public interface BWatchRuleMapper extends BaseMapper<BWatchRule> {

    List<BWatchRule> loadWatchRule(@Param("dataIdList") List<Long> dataIdList);
}
