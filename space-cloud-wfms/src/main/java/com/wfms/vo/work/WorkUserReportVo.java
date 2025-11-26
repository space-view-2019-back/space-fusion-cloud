package com.wfms.vo.work;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.BDingClockRecord;
import com.wfms.entity.SUser;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.util.CommonUtil;
import com.wfms.util.TimeNumberConverUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Slf4j
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkUserReportVo {

    @ApiModelProperty(value = "序号")
    private String seqNo;

    @ApiModelProperty(value = "日期")
    private String workTime;

    @ApiModelProperty(value = "工作时长（不含午休）")
    private String factWorkTimeTotal = SystemGlobalConstant.EMPTY_DATA;

    @ApiModelProperty(value = "总计")
    private String workTimeTotal = SystemGlobalConstant.EMPTY_DATA;

    @ApiModelProperty(value = "统计详情")
    private List<String> detailDataList;

    @ApiModelProperty(value = "统计详情（分钟）")
    private List<String> detailDataMinutesList;

    @ApiModelProperty(value = "型号工时统计", hidden = true)
    @JsonIgnore
    private Map<Long, Integer> styleTimeMap = new HashMap<>();

    @ApiModelProperty(value = "工作时长总计(为了兼容标题)")
    @JsonIgnore
    private Integer workTimeTempTotal = 0;

    @ApiModelProperty(value = "工作时长（不含午休）(为了兼容标题)")
    @JsonIgnore
    private Integer factWorkTimeTempTotal = 0;

    public WorkUserReportVo(String seqNo, String workTime, String factWorkTimeTotal, String workTimeTotal) {
        this.seqNo = seqNo;
        this.workTime = workTime;
        this.factWorkTimeTotal = factWorkTimeTotal;
        this.workTimeTotal = workTimeTotal;
        this.detailDataList = new ArrayList<>();
        this.detailDataMinutesList = new ArrayList<>();
    }

    public WorkUserReportVo(String seqNo, String workTime) {
        this.seqNo = seqNo;
        this.workTime = workTime;
        this.detailDataList = new ArrayList<>();
        this.detailDataMinutesList = new ArrayList<>();
    }

    public static WorkUserReportVo headerReport() {
        return new WorkUserReportVo("序号", SystemGlobalConstant.EMPTY_DATA, "工作时长（不含午休）", "总计");
    }

    public WorkUserReportVo copyHeaderReport(String userName) {
        WorkUserReportVo workUserReportVo = new WorkUserReportVo(seqNo, userName, factWorkTimeTotal, workTimeTotal);
        workUserReportVo.setDetailDataList(new ArrayList<>(detailDataList));
        workUserReportVo.setDetailDataMinutesList(new ArrayList<>(detailDataMinutesList));
        return workUserReportVo;
    }

    public static WorkUserReportVo userReport(String dataInfo, Integer sort) {
        return new WorkUserReportVo(sort.toString(), dataInfo);
    }

    public void addEmptyData() {
        addData(SystemGlobalConstant.EMPTY_DATA);
    }

    public void addData(String data) {
        detailDataList.add(data);
    }

    public void putTotalInfo(SWorkTimeRecord timeRecord) {
        if (ObjectUtil.isNotNull(timeRecord)) {
            Integer calcTotal = timeRecord.getWorkTime();

            workTimeTempTotal += calcTotal;
            Integer workTime = styleTimeMap.getOrDefault(timeRecord.getStyleId(), 0) + calcTotal;
            styleTimeMap.put(timeRecord.getStyleId(), workTime);
        }
    }

    public void calcWorkTime(Map<Long, Integer> styleSortMap, BDingClockRecord dingClockRecord) {
        workTimeTotal = TimeNumberConverUtil.minutesConvertToHours(workTimeTempTotal).toString();
        factWorkTimeTempTotal = workTimeTempTotal;
        // 20251119临时不减60分钟
/*        if (ObjectUtil.isNotNull(dingClockRecord)
                && dingClockRecord.decrOneHour()) {
            factWorkTimeTempTotal = workTimeTempTotal - 60; // -60分钟
        }*/
        factWorkTimeTotal = TimeNumberConverUtil.minutesConvertToHours(factWorkTimeTempTotal).toString();
        detailDataList = CommonUtil.newArrayList(styleSortMap.size(), SystemGlobalConstant.EMPTY_DATA);
        detailDataMinutesList = CommonUtil.newArrayList(styleSortMap.size(), SystemGlobalConstant.EMPTY_DATA);
        // 发生工时，进行转换
        if (workTimeTempTotal > 0) {
            styleTimeMap.forEach((styleId, time) -> {
                if (styleSortMap.containsKey(styleId)) {
                    int idx = styleSortMap.get(styleId);
                    detailDataList.set(idx, String.valueOf(TimeNumberConverUtil.minutesConvertToHours(time)));
                    detailDataMinutesList.set(idx, String.valueOf(time));
                }
            });
        }
    }

    public void addLineEmptyData(WorkUserReportVo userReportVo) {
        detailDataList.forEach(item -> {
            userReportVo.addData(SystemGlobalConstant.EMPTY_DATA);
        });
        detailDataMinutesList.forEach(item -> {
            userReportVo.addData(SystemGlobalConstant.EMPTY_DATA);
        });
    }
}
