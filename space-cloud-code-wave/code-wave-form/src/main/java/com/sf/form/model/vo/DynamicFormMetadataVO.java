package com.sf.form.model.vo;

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
    private String id;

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
     * 表单描述
     */
    private String formDescription;

    /**
     * 表单状态
     * 0-草稿, 1-已发布, 2-已禁用
     */
    private Integer formStatus;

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
     * 根据状态码设置状态文本
     */
    public DynamicFormMetadataVO setFormStatusWithText(Integer status) {
        this.formStatus = status;
        if (status != null) {
            switch (status) {
                case 0:
                    this.formStatusText = "草稿";
                    break;
                case 1:
                    this.formStatusText = "已发布";
                    break;
                case 2:
                    this.formStatusText = "已禁用";
                    break;
                default:
                    this.formStatusText = "未知状态";
                    break;
            }
        }
        return this;
    }
} 