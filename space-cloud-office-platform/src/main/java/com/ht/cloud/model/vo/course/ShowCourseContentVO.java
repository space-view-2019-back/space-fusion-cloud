package com.ht.cloud.model.vo.course;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.CourseContentTypeEnum;
import com.ht.cloud.model.dto.course.CourseContentDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.BCourse;
import com.ht.cloud.model.entity.RCourseContent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowCourseContentVO {

    /**
     * 数据ID
     */
    private Long subId;


    /**
     * 子标题
     */
    private String subTitle;

    /**
     * 模块时长（VIDEO为总时长，PPT 为页码）
     */
    private Integer durationSeconds = 1;


    /**
     * '模块类型 (''1: VIDEO'', ''0: PPT'')'
     */
    private CourseContentTypeEnum contentType = CourseContentTypeEnum.PPT;

    /**
     * 先文件名
     */
    private String fileKey;


    public ShowCourseContentVO(RCourseContent courseContent,String fileKey) {
        this.subId = courseContent.getCourseId();
        this.fileKey = fileKey;
        this.subTitle = courseContent.getSubTitle();
        this.contentType = courseContent.getContentType();
    }

}
