package com.ht.cloud.model.dto.training;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.course.CourseContentDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.BCourse;
import com.ht.cloud.model.entity.RCourseContent;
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
     * 标题
     */
    @NotBlank
    private String title;

    /**
     * 分类ID
     */
    @NotNull
    private Long categoryId;

    /**
     * 更新人
     */
    private Long updatedBy;

    /**
     * 分配给全体员工
     */
    private boolean assignAll;


    /**
     * 培训周期开始时间
     */
    @NotNull(message = "培训周期开始时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 培训周期结束时间
     */
    @NotNull(message = "培训周期结束不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;


    /**
     * 提前XX分钟通知
     */
    @NotNull
    private Integer beforeNotifyMinute;

    /**
     * 授权访问（指定人和部门可见）
     */
    @NotEmpty
    private List<KpiExamPlanRangeInfoDTO> assignInfo;

    @NotEmpty
    private  List<Long> courseList;

    public BCourse transEty(Long updatedBy) {
        BCourse bCourse = new BCourse(id,title,categoryId);
        if(ObjectUtil.isNull(id)){
            bCourse.setId(IdUtil.getSnowflakeNextId());
            bCourse.setCreatedBy(updatedBy);
        }
        return bCourse;
    }

//    public List<RCourseContent> transEnyList() {
//      return   courseContentList.stream().filter(item->ObjectUtil.isNull(item.getSubId())).map(item->item.transEty(id)).toList();
//    }
}
