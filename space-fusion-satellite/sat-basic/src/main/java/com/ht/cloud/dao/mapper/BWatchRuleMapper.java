package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.rule.OperateRuleDTO;
import com.ht.cloud.model.dto.rule.QueryJudeRuleDTO;
import com.ht.cloud.model.entity.BWatchApplyCache;
import com.ht.cloud.model.entity.BWatchRule;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-11
 */
public interface BWatchRuleMapper extends BaseMapper<BWatchRule> {

    Page<BWatchRule> queryList(@Param("query") QueryJudeRuleDTO dto);

    List<BWatchApplyCache> getOperateList(OperateRuleDTO dataDto);

    void updateBatchApply(@Param("dataList") List<BWatchApplyCache> dataList, @Param("updateVersion") Boolean updateVersion);

    Long unHandleCount(@Param("loginId") String loginId);

    List<BWatchRule> assignRuleList(@Param("unitId") Long unitId);

    void updateBatchRule(@Param("dataList")  List<BWatchApplyCache> batchUpdateInsList);
}
