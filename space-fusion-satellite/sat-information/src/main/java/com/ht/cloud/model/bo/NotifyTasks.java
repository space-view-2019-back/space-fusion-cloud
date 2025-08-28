package com.ht.cloud.model.bo;

import com.ht.cloud.model.enums.TaskNotifyTypeEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotifyTasks implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;


    /**
     * 运营商 HY-寰宇
     */
    private String provider;


    /**
     * 操作类型
     */
    @NotNull(message = "操作类型必填")
    private TaskNotifyTypeEnum type;


    /**
     * 描述
     */
    private String description;

    /**
     * 任务列表
     */
    @NotEmpty(message = "任务列表必填")
    private List<NotifyTaskDetail> tasks;

}
