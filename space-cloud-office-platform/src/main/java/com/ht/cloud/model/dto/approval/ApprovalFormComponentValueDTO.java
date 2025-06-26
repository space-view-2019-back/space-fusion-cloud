package com.ht.cloud.model.dto.approval;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
/**
 * 表单组件值DTO
 * 代表审批表单中的一个具体组件（如输入框、日期选择器、明细等）。
 */
public class ApprovalFormComponentValueDTO {

    /**
     * 组件的业务别名 (bizAlias)，在表单设计时可设置。
     * 示例: ""
     */
    private String bizAlias;

    /**
     * 组件类型。
     * 常见类型: "TextField", "TextareaField", "DDDateField", "NumberField", "DDSelectField", "TableField" (明细), "DDAttachment" (附件)等。
     * 示例: "TableField"
     */
    private String componentType;

    /**
     * 组件的扩展值，通常为JSON字符串，包含一些附加信息。
     * 例如，对于选项或人员组件，这里可能包含标签、ID等。
     * 示例: "{\"statValue\":[],\"componentName\":\"TableField\"}"
     */
    private String extValue;

    /**
     * 组件的唯一标识ID。
     * 示例: "TableField-JXTO3MYD"
     */
    private String id;

    /**
     * 组件的名称（即表单中显示的标签）。
     * 示例: "培训内容"
     */
    private String name;

    /**
     * 组件的值。
     * 注意：值的格式因组件类型而异。
     * - 文本、日期等: 直接是字符串值。
     * - 明细(TableField)、多选框等: 通常是JSON数组格式的字符串，需要进一步解析。
     * 示例: "[{\"rowValue\":[...],\"rowNumber\":\"...\"}]"
     */
    private String value;
}

