package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;

import com.ht.cloud.enums.TemplateTypeEnum;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_process_template")
public class BProcessTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 系统ID
     */
    private Long systemId;

    /**
     * 系统名称（缓存）
     */
    private String systemName;
    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板类型（各业务类型） 后面用业务ID来代替
     */
    private TemplateTypeEnum type;

    /**
     * 模板类型（各业务类型） 后面用业务ID来代替
     */
    private Integer subType;

    /**
     * b_ding_card_config的卡片ID
     */
    private Long cardId;

    /**
     * 卡片数据
     */
    private String cardData;

    /**
     * 描述
     */
    private String description;
}
