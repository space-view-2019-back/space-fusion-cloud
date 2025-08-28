package com.ht.cloud.model.dto.ins;

import com.taobao.api.internal.mapping.ApiField;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportInsExcelTemplateDTO {

    /**
     * 指令类型
     */
    @NotBlank(message = "指令类型不能为空")
    @ApiField("指令类型")
    private String insType;

    /**
     * 代号
     */
    @NotBlank(message = "星上代号不能为空")
    @ApiField("星上代号")
    private String fileCode;

    /**
     * 代号
     */
    @NotBlank(message = "指令代号不能为空")
    @ApiField("指令代号")
    private String insCode;

    /**
     * 名称
     */
    @NotBlank(message = "指令名称不能为空")
    @ApiField("指令名称")
    private String insName;

    /**
     * 指令内容
     */
    @NotBlank(message = "指令内容不能为空")
    @ApiField("指令内容")
    private String insContent;


    @NotBlank(message = "启用状态不能为空")
    @ApiField("启用状态")
    private String enable;

    @NotBlank(message = "校对人不能为空")
    @ApiField("校对人")
    private String verifyUser;


}
