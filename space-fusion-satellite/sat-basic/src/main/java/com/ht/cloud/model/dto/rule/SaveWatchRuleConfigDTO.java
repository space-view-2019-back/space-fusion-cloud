package com.ht.cloud.model.dto.rule;

import com.ht.cloud.model.bo.watch.WatchRuleHandleConfigDTO;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.enums.WatchTypeEnum;
import com.ht.cloud.model.vo.rule.ErrorInfoVo;
import com.ht.cloud.model.vo.rule.RuleCalcExpVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaveWatchRuleConfigDTO {

    /**
     * 数据ID
     */
    private Long id;

    @NotNull(message = "判读类型必填")
    private WatchTypeEnum type;

    @NotNull(message = "规则名称/标题必填")
    private String ruleTitle;

    private String ruleDesc;

    /**
     * 判读关联数据id，如指令id、遥测参数id、自定义参数id、故障id
     */
    private Long typeId;

    /**
     * 判读失败执行措施
     */
    @NotNull(message = "执行措施必填")
    private WatchRuleHandleConfigDTO handleConfig;

    @NotNull(message = "预期执行结果")
    private Boolean formulaResult;

    @NotNull(message = "卫星id必填")
    private Long satelliteId;

    @NotNull(message = "持续校验次数")
    private Integer validCount;

    /**
     * 模块ID
     */
    private Long unitId;

    @NotNull(message = "判断表达式必填")
    private RuleCalcExpVo formulaInfo;

    private ErrorInfoVo errorInfo;

    @NotEmpty(message = "审批人员必填")
    private List<Long> applyList;

    @NotEmpty(message = "校验人员必填")
    private List<Long> verifyList;

    public BWatchRule tranRule() {
        return new BWatchRule(id, type, satelliteId, ruleDesc);
    }

    public static void main(String[] args) {

    }
}
