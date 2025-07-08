package com.ht.cloud.model.dto.course;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.BCourse;
import com.ht.cloud.model.entity.RCourseContent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SaveCourseDTO {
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
     * 授权访问（指定人和部门可见）
     */
    @NotEmpty
    private List<KpiExamPlanRangeInfoDTO> assignInfo;

    @NotEmpty
    private  List<CourseContentDTO> courseContentList;

    public BCourse transEty(Long updatedBy) {
        BCourse bCourse = new BCourse(id,title,categoryId);
        if(ObjectUtil.isNull(id)){
            bCourse.setId(IdUtil.getSnowflakeNextId());
            bCourse.setCreatedBy(updatedBy);
            this.id = bCourse.getId();
        }
        return bCourse;
    }

    public List<RCourseContent> transEnyList() {
      return   courseContentList.stream().filter(item->ObjectUtil.isNull(item.getSubId())).map(item->item.transEty(id)).toList();
    }
}
