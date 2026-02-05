package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.TaskStatusEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-28
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BTelemetryPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 圈次代码
     */
    private String code;


    /**
     * 遥测接收站点ID
     */
    private Long receiveStationId;

    /**
     * 指令发送站点ID
     */
    private Long sendStationId;

    /**
     * 计划开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledStartTime;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;

    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime actualEndTime;

    /**
     * 最高仰角
     */
    private String maxElevation;

    /**
     * 最低仰角
     */
    private String minElevation;

    /**
     * 值班人员b_user_id表id
     */
    private Long caretakerUserId;

    /**
     * 数据更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 是否是系统自动添加的圈次
     */
    private Boolean isAutoAdd;

    /**
     * 是否是测试圈次
     */
    private Boolean isTest;

    /**
     * 状态 1 正常 2 取消  3禁用编辑
     */
    private TaskStatusEnum status = TaskStatusEnum.NORMAL;

    /**
     * 计划类型 0：应急 1：普通
     */
    private Integer planType;

    /**
     * 圈次描述
     */
    private String description;

    /**
     * 遥测数据dat绝对路径
     */
    private String datFilePath;

    /**
     * 遥测数据文件dat大小
     */
    private Integer datFileSize;

    /**
     * 遥测数据dat解析标识，0-未解析 1-解析中 2-解析成功 3-解析失败
     */
    private Integer datFileParseFlag;

    /**
     * 圈次异常日志
     * <p>
     * "{\"53e87ace-6d36-44d1-bf44-f7e560b7a6de\":{\"type\":\"测控\",\"description\":\"123123\"}}"
     */
    private String errorLog;

    /**
     * 圈次值班日志
     */
    private String dutyLog;

    /**
     * 上注圈次标识，true-数据上注圈次 false-普通圈次
     */
    private Boolean uploadFlag = false;

    /**
     * 任务圈号
     */
    private Integer periodNum;

    /*========================以下为自定义参数========================*/

    /**
     * b_satellite表中satelliteId对应的实体
     */
    @TableField(exist = false)
    private String satelliteName;

    @TableField(exist = false)
    private boolean hasError = false;


    @TableField(exist = false)
    private Integer insCount;

    /**
     * s_user表中userId对应的实体
     */
    @TableField(exist = false)
    private UserBasicInfoVo caretakerUser;

    /**
     * 值班人员名称
     */
    @TableField(exist = false)
    private String caretakerUserName;

    @TableField(exist = false)
    private BStation receiveStation;

    @TableField(exist = false)
    private BStation sendStation;

    /**
     * 测控圈次对应上注指令条数
     */
    @TableField(exist = false)
    private Integer instructionListCount;

    /**
     * 测控圈次对应上注指令
     */
    @TableField(exist = false)
    private List<RTelemetryPlanInstruction> instructionList;

    /**
     * 测控圈次对应遥测帧质量评分
     */
    @TableField(exist = false)
    private Integer qualityScore;

    /**
     * 测控圈次对应钉钉消息日志信息
     */
    @TableField(exist = false)
    private Integer dingTalkLogListCount;

    /**
     * 测控圈次对应圈次值班日志
     */
    @TableField(exist = false)
    private Integer planLogListCount;

    /**
     * 是否过境 0-全部 1-已过境圈次 2-未过境圈次 3-正在过境圈次
     */
    @TableField(exist = false)
    private Integer passType;

    @TableField(exist = false)
    private TaskTypeEnum taskType = TaskTypeEnum.TELEMETRY_PLAN;

    /**
     * 条件查询用时间类型，1-开始时间 2-结束时间 3-更新时间
     */
    @TableField(exist = false)
    private Integer timeType;

    @TableField(exist = false)
    private Long providerId;

    @TableField(exist = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    LocalDateTime[] timeRange;

    /**
     * 供应商ID
     */
    @TableField(exist = false)
    private BProvider provider;

    /**
     * 合并详情
     */
    private String mergeDetail;

    /**
     * 地面站接收信息
     */
    @TableField(exist = false)
    private String stationInfo;

    @TableField(exist = false)
    private Long[] mergeIds;

    @TableField(exist = false)
    private String betweenMinutes;

    public BTelemetryPlan(Long id, LocalDateTime actualStartTime, LocalDateTime actualEndTime) {
        this.id = id;
        this.actualStartTime = actualStartTime;
        this.actualEndTime = actualEndTime;
    }

    public BTelemetryPlan(Long id, Long receiveStationId, Long sendStationId, LocalDateTime scheduledStartTime, LocalDateTime scheduledEndTime, String maxElevation, String minElevation, Long caretakerUserId, Long satelliteId) {
        this.id = id;
        this.receiveStationId = receiveStationId;
        this.sendStationId = sendStationId;
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledEndTime;
        this.maxElevation = maxElevation;
        this.minElevation = minElevation;
        this.caretakerUserId = caretakerUserId;
        this.satelliteId = satelliteId;
    }

    public BTelemetryPlan(String code, Long receiveStationId, LocalDateTime scheduledStartTime, Long satelliteId) {
        this.id = IdUtil.getSnowflakeNextId();
        this.code = code;
        this.receiveStationId = receiveStationId;
        this.sendStationId = receiveStationId;
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledStartTime.plusMinutes(30);
        this.actualStartTime = scheduledStartTime;
        this.isAutoAdd = Boolean.TRUE;
        this.satelliteId = satelliteId;
        this.status = TaskStatusEnum.NORMAL;
    }

    public static BTelemetryPlan makeAutoTelemetryPlan(Long stationId, String code, LocalDateTime scheduledStartTime, Long satelliteId) {
        return new BTelemetryPlan(code, stationId, scheduledStartTime, satelliteId);
    }

}
