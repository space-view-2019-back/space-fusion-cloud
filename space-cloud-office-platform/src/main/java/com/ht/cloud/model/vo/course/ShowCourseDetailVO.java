package com.ht.cloud.model.vo.course;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.course.CourseContentDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.BCourse;
import com.ht.cloud.model.entity.RCourseContent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowCourseDetailVO {

    /**
     * 分配给全体员工
     */
    private boolean assignAll;

    /**
     * 授权访问（指定人和部门可见）
     */
    private List<KpiExamPlanRangeInfoDTO> assignInfo;

    /**
     * 课程信息
     */
    private  List<ShowCourseContentVO> courseContentList;

    public ShowCourseDetailVO(List<ShowCourseContentVO> courseContentList) {
        this.courseContentList = courseContentList;
        this.assignInfo = new ArrayList<>();
    }
}
