package com.ht.cloud.model.dto.ins;

import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.taobao.api.internal.mapping.ApiField;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportInsExcelDTO {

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
    @Pattern(regexp = "([0-9A-Z]{2})+", message = "指令内容错误")
    @ApiField("指令内容")
    private String insContent;

    @NotBlank(message = "启用状态不能为空")
    @ApiField("启用状态")
    private String enable;

    @ApiField("校对人")
    @NotBlank(message = "校对人不能为空")
    private String verifyUser;

    private String applyUser;

    private List<InstructionApplyInfoDTO> verifyInfoList;

    private List<InstructionApplyInfoDTO> applyInfoList;


}
