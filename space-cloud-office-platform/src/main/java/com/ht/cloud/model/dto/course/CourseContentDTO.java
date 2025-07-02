package com.ht.cloud.model.dto.course;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.RCourseContent;
import com.ht.cloud.model.vo.file.FileCacheVO;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseContentDTO {
    /**
     * 数据ID
     */
    private Long subId;

    /**
     * 附件标题
     */
    @NotBlank
    private String subTitle;

    /**
     * 加密KEY，解析出来是文件的信息
     */
    @NotBlank
    private String fileKey;

    /**
     * 内部使用不需要传
     */
    @JsonIgnore
    private  FileCacheVO fileCache;

    public RCourseContent transEty(Long courseId) {
        return new RCourseContent(subId,courseId,subTitle,fileCache.getStorageName(),fileCache.getSrcName());
    }

}
