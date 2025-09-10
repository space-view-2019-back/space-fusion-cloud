package com.ht.cloud.model.dto.template;

import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.ht.cloud.util.ServiceUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryProcessTemplateDTO {

    private Integer templateType  = ServiceUtil.TEMPLATE_GROUP_TYPE;

    private Integer subTemplateType;

    /**
     * 用户(ID)
     */
    private Long loginId;

    public QueryProcessTemplateDTO(Long loginId, Integer subTemplateType) {
        this.loginId = loginId;
        this.subTemplateType = subTemplateType;
    }

    public static QueryProcessTemplateDTO makeVo(PlanTypeEnum planType, Long loginId) {
       return new QueryProcessTemplateDTO(loginId, ServiceUtil.getTemplateType(planType, ProcessTypeEnum.CREATE));
    }
}
