package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 教育信息
 * </p>
 *
 * @author Wh
 * @since 2025-08-13
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_user_info_edu")
public class BUserInfoEdu implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 毕业学校
     */
    private String school;

    /**
     * 最高学位
     */
    private String degree;

    /**
     * 最高学历
     */
    private String education;

    /**
     * 毕业时间
     */
    private LocalDate gradDate;

    /**
     * 专业
     */
    private String major;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 删除标识
     */
    private Boolean deleteFlag;
}
