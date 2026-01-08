package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.rule.OperateRuleDTO;
import com.ht.cloud.model.dto.rule.QueryJudeRuleDTO;
import com.ht.cloud.model.dto.rule.SaveWatchRuleConfigDTO;
import com.ht.cloud.model.entity.BWatchApplyCache;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.vo.QueryWatchVo;
import com.ht.cloud.model.vo.param.NormalRange;
import com.ht.cloud.model.vo.rule.RuleCalcExpVo;
import com.ht.cloud.model.vo.watch.QueryWatchGroupVo;
import com.sf.core.model.bo.CommonResponse;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-11
 */
public interface IBWatchRuleService extends IService<BWatchRule> {

    String transToChineseExp(RuleCalcExpVo expVo);

    String transToChineseExp(String exp, Long satelliteId);

    String transToExp(RuleCalcExpVo expVo);

    RuleCalcExpVo analysisExp(String exp, Long satelliteId);

    CommonResponse<?> saveOrUpdateConfig(List<SaveWatchRuleConfigDTO> configDTOList, Long insertUserId);

    List<QueryWatchGroupVo> queryList(@Param("query") QueryJudeRuleDTO dto);

    CommonResponse<?> removeEty(List<Long> removeIds);

    CommonResponse<?> showErrorInfo(Long errorId);

    List<BWatchApplyCache> getOperateList(OperateRuleDTO dataDto);

    void updateBatchApply(List<BWatchApplyCache> batchUpdateInsList);

    void resetVersion(Long ruleId, Long versionId);

    Long unHandleCount(String loginId);

    List<QueryWatchVo> assignRuleList(Long unitId);

    void userAnomalyResult(BWatchRule watchRule, NormalRange normalRange);

    void updateBatchRule(List<BWatchApplyCache> batchUpdateInsList);
}
