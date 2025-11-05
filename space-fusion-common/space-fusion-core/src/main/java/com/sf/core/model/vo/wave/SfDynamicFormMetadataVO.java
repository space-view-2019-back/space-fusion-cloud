package com.sf.core.model.vo.wave;


import com.sf.core.model.enums.wave.SfFormStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 动态表单元数据VO
 * 用于展示表单设计的元数据信息
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class SfDynamicFormMetadataVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 表单名称
     */
    private String formName;

    /**
     * 表单描述
     */
    private String formDescription;

    /**
     * 表单状态
     * DRAFT-0-草稿, RELEASED-1-已发布, DISABLED-2-已禁用
     */
    private SfFormStatusEnum formStatus;

    /**
     * 组id
     */
    private Long groupId;

    /**
     * 系统ID
     */
    private Long systemId;

    /**
     * 删除标记
     * 0-正常, 1-已删除
     */
    private Integer delFlag;

    /**
     * 发起权限配置json
     */
    private String initPermissionInfo;

    /**
     * 管理员权限配置json
     */
    private String adminPermissionInfo;
}

