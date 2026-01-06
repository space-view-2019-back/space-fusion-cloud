package com.ht.cloud.model.vo;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParamData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.sql.Timestamp;

@Data
@NoArgsConstructor
public class InstructionParamVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 参数代号
     */
    private String paraCode;

    /**
     * 参数名
     */
    private String paraName;

    /**
     * 工程值（描述类型-带详情 非描述类型-带符号）
     */
    private String paramValueDetail;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
    private Timestamp satelliteTime;

    /**
     * 入库时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
    private Timestamp insertTime;

    /**
     * b_param表id
     */@JsonIgnore
    private Long paramId;

//    /**
//     * 排序
//     */
//    private Integer sort;

    /**
     * 判读属性描述
     */
    @JsonIgnore
    private String stageDesc;

    public InstructionParamVo(String paraCode, String paraName, Long paramId, String stageDesc) {
        super();
        this.paraCode = String.format("[%s]%s",stageDesc,paraCode);
        this.paraName = paraName;
        this.paramId = paramId;
        this.stageDesc = stageDesc;
    }

    public void putValue(BParamData paramData) {
        if (ObjectUtil.isNotNull(paramData)) {
            this.insertTime = paramData.getInsertTime();
            this.satelliteTime = paramData.getSatelliteTime();
            this.paramValueDetail = paramData.getParamValueDetail();
        }
    }

}