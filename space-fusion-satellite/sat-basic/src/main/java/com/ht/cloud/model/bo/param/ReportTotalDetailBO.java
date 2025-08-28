package com.ht.cloud.model.bo.param;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.enums.ReportTotalTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class ReportTotalDetailBO implements Serializable {

    /**
     * 参数信息
     */
    private ReportParamQueryBO paramInfo;

    /**
     * (修改值)兼容结论填写
     */
    private List<String> valueList;

    /**
     * (行合并)兼容结论填写
     */
    private int rowSpan = 1;

    /**
     * (列合并)兼容结论填写
     */
    private int colSpan = 1;

    @JsonProperty("isMapping")
    private boolean mapping = false;

    @JsonProperty("isFoot")
    private boolean foot = false;

    @JsonIgnore
    private ReportTotalTypeEnum totalType;

    public void calcRowInfo(ReportParamQueryBO paramInfo) {
        this.paramInfo = paramInfo;
        ReportTotalTypeEnum totalType = this.paramInfo.getTotalType();
        calcRowInfo(totalType);
    }

    public void calcRowInfo(ReportTotalTypeEnum totalType) {
        this.totalType = totalType;
        this.mapping = totalType.getType() > ReportTotalTypeEnum.STATUS.getType() && totalType.getType() < ReportTotalTypeEnum.DATA.getType();
        this.setColSpan(totalType.getColSpan());
        this.setRowSpan(totalType.getRowSpan());
    }

    public void calcRowInfo(ReportTotalTypeEnum totalType, List<String> valueList) {
        calcRowInfo(totalType);
        this.valueList = valueList;
    }

    public void calcFootInfo(ReportTotalTypeEnum totalType) {
        calcRowInfo(totalType);
        this.valueList = totalType.getValueList();
    }

    public void putData(ReportTotalTypeEnum totalType, List<String> valueList) {
        this.mapping = ReportTotalTypeEnum.RESULT.equals(totalType);
        this.valueList = valueList;
    }

}
