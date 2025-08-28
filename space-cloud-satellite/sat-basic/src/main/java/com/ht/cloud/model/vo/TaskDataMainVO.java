package com.ht.cloud.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDataMainVO {

    private String handleConfig;

    private String operateUser;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    private List<TaskDataDtlVO> childrenData;

    public TaskDataMainVO(String handleConfig, String operateUser) {
        super();
        this.handleConfig = handleConfig;
        this.operateUser = operateUser;
    }

}
