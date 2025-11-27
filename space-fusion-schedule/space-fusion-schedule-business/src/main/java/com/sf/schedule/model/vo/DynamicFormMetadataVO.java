package com.sf.schedule.model.vo;

import com.sf.form.model.enums.FormStatusEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 动态表单元数据VO
 * 用于返回表单元数据信息给前端
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@Accessors(chain = true)
public class DynamicFormMetadataVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 表单名称
     */
    private String formName;

    /**
     * 表单配置JSON
     */
    private String formConfig;

    /**
     * 动态生成的主表名
     */
    private String mainTableName;

    /**
     * 子表名称列表（JSON数组格式）
     */
    private String subTableNames;

    /**
     * 表单描述
     */
    private String formDescription;

    /**
     * 表单状态
     * DRAFT-草稿, RELEASED-已发布, DISABLED-已禁用
     */
    private FormStatusEnum formStatus;

    /**
     * 表单状态显示文本
     */
    private String formStatusText;

    /**
     * 创建人ID
     */
    private String createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人ID
     */
    private String updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 分组id
     */
    private Long groupId;

    /**
     * 根据状态枚举设置状态文本
     */
    public DynamicFormMetadataVO setFormStatusWithText(FormStatusEnum status) {
        this.formStatus = status;
        if (status != null) {
            this.formStatusText = status.getDesc();
        } else {
            this.formStatusText = "未知状态";
        }
        return this;
    }
} 