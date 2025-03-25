package com.sf.basic.model.bo.excel;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportExcelConfig {

    /**
     * 导入Excel配置
     */
    @NotEmpty(message = "Excel配置不能为空")
    private List<ImportExcel> excelCfgList;

    /**
     * 请求地址
     */
    @NotBlank(message = "请求地址不能为空")
    private String reqUrl;

    /**
     * 请求参数，JSON字符串
     */
    @NotBlank(message = "请求参数不能为空")
    private String reqPrams;
    /**
     * 文件名
     */
    @NotBlank(message = "文件名不能为空")
    private String fileName;

    /**
     * 是否为按天分页
     */
    private boolean dayPage;

    /**
     * 是否为最后一页
     */
    @JsonIgnore
    private boolean hasData;

}
