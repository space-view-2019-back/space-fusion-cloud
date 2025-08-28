package com.ht.cloud.model.vo;

import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.BParamRule;
import com.ht.cloud.model.enums.RuleTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class HealthCheckDetail {

    /**
     * 错误枚举类型
     */
    private RuleTypeEnum errorEnum;
    /**
     * 报警消息
     */
    private String message;
    /**
     * 参数规则
     */
    private BParamRule paramRule;
    /**
     * 参数数据
     */
    private BParamData paramData;

    /**
     * 构造函数，用于创建健康检查详情对象
     *
     * @param paramData 健康检查的参数数据
     * @param errorEnum 错误枚举类型
     * @param message   消息
     * @param paramRule 参数规则
     */
    public HealthCheckDetail(BParamData paramData, RuleTypeEnum errorEnum, String message, BParamRule paramRule) {
        this.errorEnum = errorEnum;
        this.message = message;
        this.paramRule = paramRule;
        if (null != paramData && null != errorEnum) {
            paramData.setErrorFlag(errorEnum.getType().shortValue());
            this.paramData = paramData;
        }
    }

    /**
     * 构造函数，用于创建健康检查详情对象
     *
     * @param paramData 健康检查的参数数据
     */
    public HealthCheckDetail(BParamData paramData) {
        super();
        this.paramData = paramData;
    }

}
