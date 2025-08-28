package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.bo.watch.WatchRuleHandleConfigDTO;
import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import com.ht.cloud.model.enums.RuleTypeEnum;
import com.ht.cloud.model.enums.WatchTargetEnum;
import com.ht.cloud.model.enums.WatchTypeEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 *
 * </p>
 *
 * @author
 * @since 2021-03-16
 */
@Data
public class BParamRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键int8-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * b_param表id
     */
    private Long paramId;

    /**
     * 判读规则
     * 1 - 阈值
     * 2 - 状态(rule_desc中存正常值)
     * 3 - 状态(rule_desc中存异常值)
     * 4 - 随时间变化(rule_desc中 0-随时间递减 1-随时间不变 2-随时间递增)
     * 5 - 关联计算
     */
    private Integer ruleType;

    /**
     * 判读描述
     * 描述值为rule_type字段
     */
    private String ruleDesc;

    /**
     * 关键规则id
     */
    private String associateRuleId;

    /**
     * 允许偏差范围
     */
    private String errorRange;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 是否被关联
     */
    private Boolean isAssociated;

    /**
     * t-启用 f-禁用
     */
    private Boolean status;

    /**
     * 参数代号
     */
    @TableField(exist = false)
    private String paraCode;
    /**
     * 参数名
     */
    @TableField(exist = false)
    private String paraName;

    /**
     * 规则对应的参数是否被用户订阅
     */
    @TableField(exist = false)
    private Boolean isParamSubscribed;

    /**
     * 参数处理描述
     */
    @TableField(exist = false)
    private String paramProcDesc;


    /**
     * 新增时供前端使用的伪id
     */
    @TableField(exist = false)
    private String fakeId;

    /**
     *  proc_id  处理方法
     */
    @TableField(exist = false)
    private Integer procId;

    /**
     * 关联判读规则列表
     */
    @TableField(exist = false)
    private List<BParamRule> associateRules;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BParamRule that = (BParamRule) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public BWatchRule transRule(WatchRuleHandleConfigDTO configDTO) {
        BWatchRule rule = new BWatchRule();
        rule.setId(IdUtil.getSnowflakeNextId());
        rule.setFormulaResult(Boolean.FALSE);
        rule.setType(WatchTypeEnum.TELEMETRY_PARAM);
        rule.setTypeId(paramId);
        rule.setDisable(Boolean.FALSE);
        rule.setFailHandleConfig(JacksonUtil.toJsonString(configDTO));
        rule.setSatelliteId(satelliteId);
        rule.setTarget(WatchTargetEnum.TELEMETRY_PARAM);
        rule.setVersionId(IdUtil.getSnowflakeNextId());
        rule.setValidCount(1);
        //表达式装换
        RuleTypeEnum ruleTypeEnum = RuleTypeEnum.getEnum(ruleType);
        String formula = null;
        try {
            switch (ruleTypeEnum) {
                case THRESHOLD -> {
                    formula = String.format("%s(%s,%s)", ParamJudgeTypeEnum.BETWEEN.getCode(), paramId, ruleDesc.trim());
                }
                case DESC_NORMAL -> {
                    formula = String.format("%s(%s,%s)", ParamJudgeTypeEnum.IN.getCode(), paramId, ruleDesc);
                }
                case DESC_ERROR -> {
                    formula = String.format("%s(%s,%s)", ParamJudgeTypeEnum.NOT_IN.getCode(), paramId, ruleDesc);
                }
                case NO_CHANGE_OVER_TIME -> {
                    formula = String.format("%s(%s)", ParamJudgeTypeEnum.REMAIN.getCode(), paramId);
                }
                case INCREASE_WITH_TIME -> {
                    formula = String.format("%s(%s)", ParamJudgeTypeEnum.INCR.getCode(), paramId);
                }
                case RANGE_CHANGE -> {
                    formula = String.format("%s(%s,true,%s)", ParamJudgeTypeEnum.RANGE_CHANGE.getCode(), paramId, Integer.valueOf(ruleDesc.split(",")[1]) / 2);
                }
            }
        } catch (Exception e) {
            System.out.println("错误的参数ID ==》》 " + id);
        }
        rule.setFormula(formula);
        return rule;
    }
}
