package com.sf.quality.model.dto.planExecution;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.exception.InvalidParamException;
import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * 荣誉奖励档案DTO
 * 
 * @author Wh
 */
@Data
public class QueryWaveProcessPlanExecutionNodeDataDTO extends Page<Object> {
    /**
     * 用户id（前端不传）
     */
    private Long userId;

    /**
     * 发布状态
     */
    private ProcessPlanExecutionNodeStatusEnum status;

    /**
     * 自校验
     */
    public void valid() {
        if(Objects.nonNull(this.status)){
            if(ProcessPlanExecutionNodeStatusEnum.RELEASE_FAIL.equals(this.status)){
                throw new InvalidParamException("查询状态不能为发布失败！");
            }
        }
    }
} 