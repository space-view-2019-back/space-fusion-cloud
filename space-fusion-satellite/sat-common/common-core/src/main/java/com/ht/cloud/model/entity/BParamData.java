package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.vo.param.AnomalyAnalyzeParamVo;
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
 * @since 2021-03-26
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BParamData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 源码值
     */
    private String rawValue;

    /**
     * 工程值
     */
    private Double paramValue;

    /**
     * 工程值（描述类型-带详情 非描述类型-带符号）
     */
    private String paramValueDetail;

    /**
     * 实时/延时标志 true-延时 false-实时
     */
    private Boolean delayFlag;

    /**
     * 异常标识 1-超出门限错误 2-状态类错误 3-随时间变化错误 4-关联判读错误
     */
    private Short errorFlag;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
    private Timestamp satelliteTime;

    /**
     * 校准后星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
    private Timestamp correctedSatelliteTime;

    /**
     * 入库时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
    private Timestamp insertTime;

    /**
     * b_param表id
     */
    private Long paramId;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 测控/数传任务id
     * 对应b_telemetry_plan/b_data_transmission_task表id
     */
    private Long taskId;

    /**
     * 包ID，用于自定义参数划分到具体包下面
     */
    private Long packageId;

    /**
     * 数据对应的遥测参数
     */
    private BParam param;

    /**
     * 参数名
     */
    private String paraName;

    /**
     * 参数代号
     */
    private String paraCode;

    @TableField(exist = false)
    private Boolean error;

    public BParamData(BParam param, Boolean delayFlag,
                      String rawValue, Double paramValue, String paramValueDetail,
                      Timestamp satelliteTime, Timestamp insertTime,
                      Long taskId) {
        this.delayFlag = delayFlag;
        this.rawValue = rawValue;
        this.paramValue = paramValue;
        this.paramValueDetail = paramValueDetail;
        this.satelliteTime = satelliteTime;
        this.insertTime = insertTime;
        this.paramId = param.getId();
        this.paraCode = param.getParaCode();
        this.paraName = param.getParaName();
        this.satelliteId = param.getSatelliteId();
        this.packageId = param.getPkgId();
        this.taskId = taskId;
    }

    @Override
    public String toString() {
        return "BParamData{" +
                "rawValue='" + rawValue + '\'' +
                ", paramValue=" + paramValue +
                ", paramValueDetail='" + paramValueDetail + '\'' +
                ", paraCode='" + paraCode + '\'' +
                '}';
    }

    public String dingErrorMsg() {
        return String.format(String.format("> %s : %s(0x%s)", paraCode, paramValueDetail, rawValue));
    }

    public  AnomalyAnalyzeParamVo makeAnalyzeVo() {
        return new AnomalyAnalyzeParamVo(paramValue,satelliteTime,paramId,paraName,paraCode);
    }
}
