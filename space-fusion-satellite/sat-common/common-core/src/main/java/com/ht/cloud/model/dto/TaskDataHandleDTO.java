package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDataHandleDTO {

    /**
     * 操作人ID
     */
    private Long insertUserId;

    /**
     * groupId
     */
    private Long groupId;

    /**
     * 数据Id
     */
    private Long dataId;


    /**
     * 卫星ID,用于区分队列
     */
    private Long satelliteId;

    /**
     * 操作详情
     */
    @NotNull(message = "操作类型必须填写")
    private List<TaskDataHandleTypeDTO> handleDetail;
}
