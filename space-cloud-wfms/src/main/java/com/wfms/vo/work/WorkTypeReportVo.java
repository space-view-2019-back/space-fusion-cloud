package com.wfms.vo.work;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.BDingClockRecord;
import com.wfms.entity.SUser;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.util.CommonUtil;
import com.wfms.util.TimeNumberConverUtil;
import com.wfms.vo.userbusiness.UserBasicInfoBusinessVo;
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
public class WorkTypeReportVo {

    @ApiModelProperty(value = "序号")
    private String seqNo;

    @ApiModelProperty(value = "部门")
    private String mainDept;

    @ApiModelProperty(value = "科室")
    private String subDept;

    @ApiModelProperty(value = "专业组")
    private String techGroup;

    @ApiModelProperty(value = "用户名")
    private String userName;

    @ApiModelProperty(value = "工作时长总计")
    private String workTimeTotal;

    @ApiModelProperty(value = "统计详情")
    private List<String> detailDataList;

    @ApiModelProperty(value = "型号工时统计", hidden = true)
    @JsonIgnore
    private Map<Long, Integer> styleTimeMap = new HashMap<>();

    @ApiModelProperty(value = "工作时长总计(为了兼容标题)")
    @JsonIgnore
    private Integer workTimeTempTotal = 0;

    public WorkTypeReportVo(String seqNo, String mainDept, String subDept, String techGroup) {
        this.seqNo = seqNo;
        this.mainDept = mainDept;
        this.subDept = subDept;
        this.techGroup = techGroup;
    }

    public static WorkTypeReportVo headerReport() {
        WorkTypeReportVo reportVo = new WorkTypeReportVo("序号", "部门", "科室", "专业组");
        reportVo.setUserName("姓名");
        reportVo.setWorkTimeTotal("合计");
        reportVo.setDetailDataList(new ArrayList<>());
        return reportVo;
    }

    public static WorkTypeReportVo userReport(String deptInfo, UserBasicInfoBusinessVo user, Integer sort, Map<Long, String> userDeptNamesMap) {
//        String[] deptInfos = deptInfo.split("-");
        WorkTypeReportVo reportVo = new WorkTypeReportVo(sort.toString(), deptInfo, userDeptNamesMap.get(user.getId()), user.getTechGroup());
        reportVo.setUserName(user.getNickname());
        reportVo.setWorkTimeTotal("合计");
        reportVo.setDetailDataList(new ArrayList<>());
        return reportVo;
    }

    public void addEmptyData() {
        addData(SystemGlobalConstant.EMPTY_DATA);
    }

    public void addData(String data) {
        detailDataList.add(data);
    }


    public void putTotalInfo(SWorkTimeRecord timeRecord, BDingClockRecord dingClockRecord) {
        if (ObjectUtil.isNotNull(timeRecord)) {
            Integer calcTotal = timeRecord.getWorkTime();
            // if (ObjectUtil.isNotNull(dingClockRecord)
            //         && dingClockRecord.decrOneHour()
            // ) {
            //     calcTotal -= 1;
            // }
            workTimeTempTotal += calcTotal;
            Integer workTime = styleTimeMap.getOrDefault(timeRecord.getStyleId(), 0) + calcTotal;
            styleTimeMap.put(timeRecord.getStyleId(), workTime);
        }
    }

    public void calcWorkTime(Map<Long, Integer> styleSortMap) {
        workTimeTotal = TimeNumberConverUtil.minutesConvertToHours(workTimeTempTotal).toString();
        detailDataList = CommonUtil.newArrayList(styleSortMap.size(), "--");
        //发生工时，进行转换
        if (workTimeTempTotal > 0) {
            styleTimeMap.forEach((styleId, time) -> {
                if (styleSortMap.containsKey(styleId)) {
                    int idx = styleSortMap.get(styleId);
                    detailDataList.set(idx, String.valueOf(TimeNumberConverUtil.minutesConvertToHours(time)));
                }
            });
        }
    }
}
