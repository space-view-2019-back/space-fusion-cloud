package com.ht.cloud.model.dto.training;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.TrainingStatusEnum;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.BTraining;
import com.ht.cloud.model.entity.RTrainingCourse;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SaveTrainingDTO {

    /**
     * 数据ID
     */
    private Long id;

    /**
     * 培训主题
     */
    @NotBlank
    private String title;

    /**
     * 培训分类
     */
    @NotNull
    private Long categoryId;

    /**
     * 培训开始时间
     */
    @NotNull
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime trainStartTime;

    /**
     * 培训结束时间
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime trainEndTime;

    /**
     * 提前XX分钟通知
     */
    @NotNull
    private Integer beforeNotifyMinute;

    /**
     * 授权访问（指定人和部门可见）
     */
    private List<KpiExamPlanRangeInfoDTO> assignInfo;

    /**
     * 选择的课程信息
     */
    @NotEmpty
    private  List<Long> courseList;

    /**
     * 分配给全体员工
     */
    private boolean assignAll;

    /**
     * 更新人
     */
    private Long updatedBy;

    public BTraining transEty(Long updatedBy) {
        BTraining data = new BTraining(id,title,categoryId,trainStartTime,trainEndTime,beforeNotifyMinute);
        if(ObjectUtil.isNull(id)){
            data.setId(IdUtil.getSnowflakeNextId());
            data.setCreatedBy(updatedBy);
            this.id = data.getId();
            data.setStatus(TrainingStatusEnum.UNPUBLISHED);
        }
        data.setAssignInfo(JacksonUtil.toJsonString(assignInfo));
        return data;
    }

    public List<RTrainingCourse> transEnyList() {
      return   courseList.stream().map(cid->new RTrainingCourse(id,cid) ).toList();
    }

}
