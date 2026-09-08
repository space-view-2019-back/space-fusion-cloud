package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.sf.core.utils.Base64Util;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.sql.Timestamp;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2023-08-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BPackageData implements Serializable {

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
     * 遥测包数据
     */
    private byte[] data;

    /**
     * 正确性标识
     * true-正确包
     * false-错误包
     */
    private Boolean valid;

    /**
     * 入库时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp insertTime;

    /**
     * b_package表id，TAG
     */
    private Long packageId;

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
     * 校准后星上时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp correctedSatelliteTime;

    /**
     * data进行Base64Encode之后的数据
     * TDengine中data字段其实存储的是这个
     */
    @JsonIgnore
    @TableField(exist = false)
    private byte[] base64Data;

    /**
     * 数据对应的遥测包
     */
    @TableField(exist = false)
    @JsonIgnore
    private BPackage bPackage;

    @TableField(exist = false)
    private String packageCode;

    /**
     * 包下面解析出来的数据
     */
    @TableField(exist = false)
    @JsonIgnore
    private List<BParamData> paramDataList;

    public BPackageData(byte[] data,
                        Timestamp satelliteTime, Timestamp insertTime,
                        Boolean valid, Long packageId, TelemetryTypeEnum typeEnum) {
        this.satelliteTime = satelliteTime;
        this.data = data;
        this.valid = valid;
        this.insertTime = insertTime;
        this.packageId = packageId;
        this.typeEnum = typeEnum;
        this.type = typeEnum.getType();
    }

    /**
     * DFHY01 RS485数据专用
     *
     * @param data
     * @param satelliteTime
     * @param packageCode
     */
    public BPackageData(byte[] data, Timestamp satelliteTime, String packageCode) {
        this.satelliteTime = satelliteTime;
        this.data = data;
        this.packageCode = packageCode;
        this.valid = true;
        this.typeEnum = TelemetryTypeEnum.DATA_TRANSMISSION;
        this.type = typeEnum.getType();
        this.id = IdUtil.getSnowflakeNextId();
    }

    /**
     * TMP 用
     *
     * @param data
     * @param satelliteTime
     * @param insertTime
     * @param packageId
     */
    public BPackageData(byte[] data, Timestamp satelliteTime, Timestamp insertTime, Long packageId) {
        this.insertTime = insertTime;
        this.satelliteTime = satelliteTime;
        this.data = data;
        this.packageId = packageId;
        this.valid = true;
        this.typeEnum = TelemetryTypeEnum.DATA_TRANSMISSION;
        this.type = typeEnum.getType();
    }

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

    public void setBase64Data(byte[] base64Data) {
        if(ObjectUtil.isNotNull(base64Data)){
            this.data = Base64Util.decodeFast(base64Data);
        }
    }

    public DelayFlagEnum getDelayFlagEnum() {
        if (this.type == null) {
            return null;
        }

        return switch (this.typeEnum) {
            case REALTIME, REALTIME_AOS , CAN_REALTIME, DATA_TRANSMISSION -> DelayFlagEnum.REALTIME;
            case DELAYED,DELAYED_AOS,  CAN_DELAYED -> DelayFlagEnum.DELAYED;
            default -> null;
        };
    }

}
