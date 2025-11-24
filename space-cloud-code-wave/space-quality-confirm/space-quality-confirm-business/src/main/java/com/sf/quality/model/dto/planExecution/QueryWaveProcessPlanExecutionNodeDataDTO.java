package com.sf.quality.model.dto.planExecution;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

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
} 