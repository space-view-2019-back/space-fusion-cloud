package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("r_course_content")
public class RCourseContent implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 子标题
     */
    private String subTitle;

    /**
     * 文件存储名
     */
    private String storageName;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;

    public RCourseContent(Long id,Long courseId, String subTitle, String storageName, String fileName) {
        this.id = id;
        this.courseId = courseId;
        this.subTitle = subTitle;
        this.storageName = storageName;
        this.createdAt = LocalDateTime.now();
        this.fileName = fileName;
        this.delFlag = DeleteFlagEnum.NORMAL;
    }
}
