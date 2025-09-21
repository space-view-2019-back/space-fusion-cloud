package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.UserCourseStatusEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.EnableStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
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
@TableName("b_course")
public class BCourse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 状态
     */
    private EnableStatusEnum status;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;

    /**
     * 创建人
     */
    @TableField(exist = false)
    private UserBasicInfoVo creatInfo;

    /**
     * 学习状态
     */
    @TableField(exist = false)
    private UserCourseStatusEnum studyStatus;


    public BCourse(Long id, String title, Long categoryId) {
        this.id = id;
        this.title = title;
        this.categoryId = categoryId;
        this.createdAt = LocalDateTime.now();
        this.delFlag = DeleteFlagEnum.NORMAL;
        this.status = EnableStatusEnum.ENABLE;
    }

}
