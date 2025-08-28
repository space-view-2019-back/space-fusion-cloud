package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 任务数据查询DTO
 * @author: JiachengLai
 * @create: 2022-04-28
 **/

@Data
public class QueryInstructionRecordDTO extends TdPageDTO<Object> {
    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 指令ID集合
     */
    @NotEmpty
    private List<Long> instructionIds;

    /**
     * 是否为系统指令
     */
    private boolean systemInstruction;
}
