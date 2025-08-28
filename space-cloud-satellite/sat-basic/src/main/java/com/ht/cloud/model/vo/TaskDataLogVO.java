package com.ht.cloud.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDataLogVO {

    /**
     * 文件名称
     */
    private String name;

    private String fileName;

    /**
     * 文件类型，详见TaskDataTypeEnum
     */
    private TaskDataTypeEnum type;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 上级ID
     */
    private Long parentId;


    @JsonIgnoreProperties("childrenData")
    private List<TaskDataLogVO> childrenData;

    /**
     * 状态描述
     */
    private String statusDesc;

    /**
     * 文件处理状态，详见TaskDataStatusEnum
     */
    private TaskDataStatusEnum status;

    private Set<String> fileNames;

    /**
     * 分组ID
     */
    private Long groupId;

    private String handleConfig;

    /**
     * 操作用户
     */
    private String operateUser = "系统";

    private String key;

}
