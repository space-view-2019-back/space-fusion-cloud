package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.CourseContentTypeEnum;
import com.ht.cloud.enums.TransCodingStatusEnum;
import com.ht.cloud.model.vo.file.FileCacheVO;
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
     * 文件存路径【Json List】
     */
    private String storagePath;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 文件名
     */
    private String fileName;


    /**
     * 模块时长（VIDEO为总时长，PPT 为页码）
     */
    private Integer durationSeconds;

    /**
     * 要求的最短观看时长（秒），VIDEO 为具体秒，PPT为页码X5
     */
    private Integer requiredViewSeconds;

    /**
     * '模块类型 (''1: VIDEO'', ''0: PPT'')'
     */
    private CourseContentTypeEnum contentType;

    /**
     * 转码状态
     */
    private TransCodingStatusEnum transCodingStatus;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 内部使用不需要传
     */
    @TableField(exist = false)
    private FileCacheVO fileCache;

    public RCourseContent(Long id,Long courseId, String subTitle,FileCacheVO fileCache) {
        this.id = ObjectUtil.isNull(id)? IdUtil.getSnowflakeNextId() :id;
        this.courseId = courseId;
        this.subTitle = subTitle;
        this.storageName = fileCache.getStorageName();
        this.createdAt = LocalDateTime.now();
        this.fileName = fileCache.getSrcName();
        this.contentType = fileCache.getContentType();
        this.fileCache = fileCache;
        this.transCodingStatus = TransCodingStatusEnum.ING;
    }
}
