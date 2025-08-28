package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BInstructionRule;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2021-03-24
 */
public interface BInstructionRuleMapper extends BaseMapper<BInstructionRule> {

    @Select("select rule_desc from b_instruction_rule where satellite_id=#{satelliteId} and stage_type= 3 and instruction_type = 3 limit 1")
    String getCommonBeforExp(@Param("satelliteId") Long satelliteId);
}
