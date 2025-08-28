package com.wfms.vo.work;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.enums.WorkRecordType;
import com.wfms.util.TimeNumberConverUtil;
import com.wfms.vo.process.ProcessNodeNameVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkRecordInputDetailVo {

    @ApiModelProperty(value = "填报主名称")
    private String mainName;

    @ApiModelProperty(value = "填报副名称")
    private String subName;

    @ApiModelProperty(value = "填报工时")
    private BigDecimal workTime;

    @ApiModelProperty(value = "填报ID（填写工时发送请求时用）")
    private Long reqId;

    @ApiModelProperty(value = "型号ID（填写工时发送请求时用）")
    private Long styleId;

    @ApiModelProperty(value = "是否已经删除（已经删除的节点，只能查看不能再次编辑）")
    private boolean delete;

    @ApiModelProperty(value = "删除ID，流程-自定义,才有改字段")
    private Long deleteId;

    @ApiModelProperty(value = "签名（填写记录时提交，避免参数篡改）")
    private String signKey;

    @ApiModelProperty(value = "记录类型")
    private WorkRecordType recordType;

    @ApiModelProperty(value = "流程ID（跳转流程用，型号项目的具体卡片有）")
    private Long processId;

    @ApiModelProperty(value = "填报详情（型号3级列表才有这个）")
    private List<WorkRecordInputDetailVo> detailList;

    public WorkRecordInputDetailVo(String mainName, Long reqId) {
        this.mainName = mainName;
        this.reqId = reqId;
        this.workTime = BigDecimal.ZERO;
        this.recordType = WorkRecordType.WORK_TYPE;
        this.detailList = new ArrayList<>();
        this.styleId = reqId;
    }

    public WorkRecordInputDetailVo(ProcessNodeNameVo nodeNameVo) {

        this.mainName = nodeNameVo.getProcessName();

        StringBuilder nameStrBuilder = new StringBuilder();
        if(StrUtil.isNotBlank(nodeNameVo.getParentProcessName()) && StrUtil.isNotBlank(nodeNameVo.getParentNodeName())){
            nameStrBuilder.append(nodeNameVo.getParentProcessName());
            nameStrBuilder.append(">>" + nodeNameVo.getParentNodeName());
            this.mainName = nameStrBuilder.toString();
        }

        this.subName = nodeNameVo.getNodeName();
        this.reqId = nodeNameVo.getNodeId();
        this.recordType = WorkRecordType.NODE;
        this.workTime = BigDecimal.ZERO;
        this.styleId = nodeNameVo.getStyleId();
        this.processId = nodeNameVo.getProcessId();
    }

    public WorkRecordInputDetailVo(String mainName, SWorkTimeRecord timeRecord) {
        this.mainName = mainName;
        this.subName = timeRecord.getDescription();
        this.reqId = timeRecord.getTypeId();
        this.styleId = timeRecord.getStyleId();
        this.recordType = WorkRecordType.NODE_CUSTOM;
        this.workTime = BigDecimal.ZERO;
    }

    public void changeModel() {
        this.reqId = null;
        this.workTime = null;
        this.signKey = null;
    }

    public void calcSignKey(Long userId) {
        //已经删除的节点不能编辑，所以没有签名
        if (!delete && StrUtil.isBlank(signKey)) {
            this.signKey = DigestUtil.md5Hex(String.format("%s_%s_%s", reqId, StrUtil.EMPTY_JSON, userId));
        }

    }

    public void resetWorkTime(SWorkTimeRecord timeRecord) {
        if (ObjectUtil.isNotNull(timeRecord)) {
            workTime = TimeNumberConverUtil.minutesConvertToHours(timeRecord.getWorkTime());
            calcSignKey(timeRecord.getCreateUserId());
        }
    }
}
