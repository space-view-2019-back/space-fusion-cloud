package com.ht.cloud.model.bo;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.watch.WatchRuleHandleConfigDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.enums.WatchTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandleWatchRule {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花算法
     */
    private Long id;

    /**
     * 判读类型
     */
    private WatchTypeEnum type;

    /**
     * 判读关联数据id，如指令id、遥测参数id、自定义参数id、故障id
     */
    private Long typeId;

    /**
     * 判读公式
     */
    private String formula;

    private String codeFormula;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 描述
     */
    private String ruleTitle;

    private Boolean formulaResult;

    private List<Long> joinParamIdList;

    private List<BParamData> joinParamDataList;

    private Integer validCount;

    private WatchRuleHandleConfigDTO handleConfig;

    public static HandleWatchRule transHandle(BWatchRule watchRule) {
        HandleWatchRule handleWatchRule = new HandleWatchRule(watchRule.getId(), watchRule.getType(), watchRule.getTypeId(), watchRule.getFormula(),
                watchRule.getSatelliteId(), watchRule.getRuleTitle(), watchRule.getFormulaResult());
        handleWatchRule.setValidCount(watchRule.getValidCount());
        handleWatchRule.setCodeFormula(watchRule.getFormula());

        if (handleWatchRule.getFormulaResult()) {
            handleWatchRule.setHandleConfig(JacksonUtil.parseObject(watchRule.getSuccessHandleConfig(), WatchRuleHandleConfigDTO.class));
        } else {
            handleWatchRule.setHandleConfig(JacksonUtil.parseObject(watchRule.getFailHandleConfig(), WatchRuleHandleConfigDTO.class));
        }
        return handleWatchRule;
    }

    public String joinParamRawData() {
        return StrUtil.join(StrUtil.EMPTY, joinParamDataList.stream().map(paramData -> paramData.getRawValue()).collect(Collectors.toList()));
    }

    public void tranJoinParamData() {
        joinParamDataList = joinParamIdList.stream().map(paramId -> CacheManager.getCurrentParamData(SatSystemGlobalConstant.SYS_USER_ID, paramId)).collect(Collectors.toList());
    }


    public HandleWatchRule(Long id, WatchTypeEnum type, Long typeId, String formula, Long satelliteId, String ruleTitle, Boolean formulaResult) {
        this.id = id;
        this.type = type;
        this.typeId = typeId;
        this.formula = formula;
        this.satelliteId = satelliteId;
        this.ruleTitle = ruleTitle;
        this.formulaResult = formulaResult;
    }

    public HandleWatchRule(String formula) {
        this.formula = formula;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HandleWatchRule that = (HandleWatchRule) o;
        return Objects.equals(formula, that.formula);
    }

    @Override
    public int hashCode() {
        return Objects.hash(formula);
    }
}
