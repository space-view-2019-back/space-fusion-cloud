package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.sf.core.utils.Base64Util;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2023-02-19
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BFrameData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 星上时间，TS
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp satelliteTime;

    /**
     * 原帧数据
     */
    private byte[] data;

    /**
     * data进行Base64Encode之后的数据
     * TDengine中data字段其实存储的是这个
     */
    @JsonIgnore
    @TableField(exist = false)
    private byte[] base64Data;

    /**
     * 帧序号
     */
    private Integer seq;

    /**
     * 是否有效帧(false-无效 true-有效)
     */
    private Boolean valid;

    /**
     * 校准后星上时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp correctedSatelliteTime;

    /**
     * 入库时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp insertTime;

    /**
     * 测控/数传任务id
     * 对应b_telemetry_plan/b_data_transmission_task表id
     */
    private Long taskId;

    /**
     * b_satellite表id，TAG
     */
    private Long satelliteId;

    /**
     * 遥测数据类型，TAG
     * 对应TelemetryTypeEnum枚举类
     * MybatisPlus v3.5.3.2中的通用枚举与TDengine驱动暂不兼容无法自动转换
     * TODO：等TDengine修复此问题后将类型改回 TelemetryTypeEnum type
     */
    private Byte type;

    /**
     * 暂时使用typeEnum管理type与TelemetryTypeEnum的关系
     */
    @TableField(exist = false)
    private TelemetryTypeEnum typeEnum;

    /**
     * 解扰后的遥测帧
     */
    @JsonIgnore
    @TableField(exist = false)
    private byte[] decryptData;

    public void setType(Byte type) {
        this.type = type;
        this.typeEnum = TelemetryTypeEnum.getEnumByType(type);
    }

    public void setTypeEnum(TelemetryTypeEnum typeEnum) {
        this.typeEnum = typeEnum;
        if (typeEnum != null) {
            this.type = typeEnum.getType();
        }
    }

    public BFrameData(Long satelliteId, byte[] data,
                      Integer seq, Boolean valid,
                      Timestamp satelliteTime, Timestamp insertTime,
                      Long taskId, TelemetryTypeEnum typeEnum) {
        this.satelliteTime = satelliteTime;
        this.data = data;
        this.seq = seq;
        this.valid = valid;
        this.insertTime = insertTime;
        this.taskId = taskId;
        this.satelliteId = satelliteId;
        this.typeEnum = typeEnum;
        this.type = typeEnum.getType();
    }

    public void setBase64Data(byte[] base64Data) {
        this.base64Data = base64Data;
        if (base64Data != null) {
            this.data = Base64Util.decodeFast(base64Data);
        }
    }
}
