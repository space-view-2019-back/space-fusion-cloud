package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.ht.cloud.model.enums.FilePathTypeEnum;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2022-03-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
public class BTaskData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 文件类型，详见TaskDataTypeEnum
     */
    private TaskDataTypeEnum type;

    /**
     * 文件名称
     */
    private String name;

    /**
     * 文件大小（字节）
     */
    private Long size;

    /**
     * 文件路径类型，详见FilePathTypeEnum
     */
    private FilePathTypeEnum pathType;

    /**
     * FTP：b_ftp_config表id；
     * OBS：填写bucketName；
     * 其他类型视情况填写
     */
    private String pathConfig;

    /**
     * 文件路径
     */
    private String path;

    /**
     * 文件处理状态，详见TaskDataStatusEnum
     */
    private TaskDataStatusEnum status;

    /**
     * 文件入库时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime insertTime;

    /**
     * 文件最近操作时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 任务类型，详见TaskTypeEnum
     */
    private TaskTypeEnum taskType;

    /**
     * 对应任务的任务id
     */
    private Long taskId;

    /**
     * 文件详情JSON（根据文件类型不同而不同）
     */
    private String detailJson;

    /**
     * 卫星id，对应b_satellite表
     */
    private Long satelliteId;

    /**
     * 上级ID
     */
    private Long parentId;

    /**
     * 是否删除
     */
    private Boolean isDeleted;

    /**
     * 状态描述
     */
    private String statusDesc;

    /**
     * 分组ID
     */
    private Long groupId;

    private String handleConfig;

    @TableField(exist = false)
    @JsonIgnoreProperties("childrenData")
    private List<BTaskData> childrenData;

    /*========================以下为自定义参数========================*/

    /**
     * 数据关联测控圈次
     */
    @TableField(exist = false)
    private BTelemetryPlan telemetryPlan;

    /**
     * 数据关联数传任务
     */
    @TableField(exist = false)
    private BDataTransmissionTask dataTransmissionTask;

    public BTaskData(TaskDataTypeEnum type, String name, Long size, FilePathTypeEnum pathType, String pathConfig, String path,
                     TaskDataStatusEnum status, LocalDateTime insertTime, LocalDateTime updateTime, TaskTypeEnum taskType, Long taskId, Long groupId) {
        super();
        this.type = type;
        this.name = name;
        this.size = size;
        this.pathType = pathType;
        this.pathConfig = pathConfig;
        this.path = path;
        this.status = status;
        this.insertTime = insertTime;
        this.updateTime = updateTime;
        this.taskType = taskType;
        this.taskId = taskId;
        this.groupId = groupId;
    }
}
