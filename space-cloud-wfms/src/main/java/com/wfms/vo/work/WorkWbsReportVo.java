package com.wfms.vo.work;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.util.CommonUtil;
import com.wfms.util.TimeNumberConverUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkWbsReportVo {

    @ApiModelProperty(value = "序号")
    private String seqNo;

    @ApiModelProperty(value = "任务名称")
    private String taskName;

    @ApiModelProperty(value = "专业组集合")
    private List<String> techGroupList = new ArrayList<>();
    ;

    @ApiModelProperty(value = "工作时长总计")
    private String workTimeTotal;

    @ApiModelProperty(value = "统计详情")
    private List<String> detailDataList;

    @ApiModelProperty(value = "子节点详情")
    private List<WorkWbsReportVo> children = new ArrayList<>();

    @ApiModelProperty(value = "用户工时统计", hidden = true)
    @JsonIgnore
    private Map<Long, Integer> userTimeMap = new HashMap<>();

    @ApiModelProperty(value = "专业组集合", hidden = true)
    @JsonIgnore
    private Set<String> techGroupSet = new HashSet<>();

    @ApiModelProperty(value = "工作时长总计(为了兼容标题)")
    @JsonIgnore
    private Integer workTimeTempTotal = 0;

    public WorkWbsReportVo(String taskName, String seqNo) {
        this.seqNo = seqNo;
        this.taskName = taskName;
    }

    public static WorkWbsReportVo headerReport() {
        WorkWbsReportVo reportVo = new WorkWbsReportVo("任务名称", "序号");
        reportVo.setTechGroupList(Arrays.asList("专业组"));
        reportVo.setWorkTimeTotal("合计");
        reportVo.setDetailDataList(new ArrayList<>());
        return reportVo;
    }

    public static WorkWbsReportVo totalReport(BigDecimal total, int emptyTotal) {
        WorkWbsReportVo reportVo = new WorkWbsReportVo("--", "--");
        reportVo.setTechGroupList(Arrays.asList("合计"));
        reportVo.setWorkTimeTotal(total.toString());
        List<String> detailDataList = new ArrayList<>();
        for (int idx = 0; idx < emptyTotal; idx++) {
            detailDataList.add(SystemGlobalConstant.EMPTY_DATA);
        }
        reportVo.setDetailDataList(detailDataList);
        return reportVo;
    }


    public void appendChildren(WorkWbsReportVo reportVo) {
        children.add(reportVo);
    }

    public void putTotalInfo(SWorkTimeRecord timeRecord, String techGroup) {
        if (ObjectUtil.isNotNull(timeRecord)) {
            workTimeTempTotal += timeRecord.getWorkTime();
            Integer workTime = userTimeMap.getOrDefault(timeRecord.getCreateUserId(), 0) + timeRecord.getWorkTime();
            userTimeMap.put(timeRecord.getCreateUserId(), workTime);

        }
        if (StrUtil.isNotBlank(techGroup)) {
            techGroupSet.add(techGroup);
        }
    }

    public void transTechGroup() {
        techGroupList = techGroupSet.stream().sorted().collect(Collectors.toList());
    }

    public void calcWorkTime(Map<Long, Integer> userSortMap) {
        workTimeTotal = TimeNumberConverUtil.minutesConvertToHours(workTimeTempTotal).toString();
        detailDataList = CommonUtil.newArrayList(userSortMap.size(), SystemGlobalConstant.EMPTY_DATA);
        //发生工时，进行转换
        if (workTimeTempTotal > 0) {
            userTimeMap.forEach((userId, time) -> {
                detailDataList.set(userSortMap.get(userId), TimeNumberConverUtil.minutesConvertToHours(time).toString());
            });
        }
    }
}
