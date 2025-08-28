package com.ht.cloud.model.dto.ins;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportInsGroupExcelDTO {

    /**
     * 分组
     */
    @Pattern(regexp = "[0-9A-Z]{1,8}+", message = "指令分组只能包含0-9A-Z")
    @NotBlank(message = "指令分组不能为空")
    private String groupName;

    @NotEmpty(message = "指令列表不能为空")
    private List<ImportInsExcelDTO> insList;

    public ImportInsGroupExcelDTO(String groupName) {
        this.groupName = groupName;
    }
}
