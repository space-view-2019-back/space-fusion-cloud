package com.wfms.dto.process;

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
public class QueryWbsProgressProcessDTO{

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 型号
     */
    private Long styleId;

}
