package com.wfms.dto.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.entity.BProcess;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryProcessDTO extends Page<BProcess> {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 型号
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long styleId;

    /**
     * 专业组
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String techGroup;

    /**
     * 流程名称
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String name;


    /**
     * 流程状态
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private ProcessNodeStatusEnum status;

    /**
     * 节假日类型
     */
    private List<HolidayType> holidayCfg;

    private String queryHolidayCfg;

}
