package com.sf.schedule.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * Wave字典更新DTO
 *
 * @author Wh
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class WaveDictUpdateDTO {

    /**
     * 主键id
     */
    @NotNull(message = "主键id不能为空")
    private Long id;

    /**
     * 系统id
     */
    @NotNull(message = "系统id不能为空")
    private Long systemId;

    /**
     * 服务根路径
     */
    private String servicePath;

    /**
     * 请求接口数组
     */
    @NotEmpty(message = "请求接口数组不能为空")
    @Valid
    private List<ReqUrlItemDTO> reqUrlList;
}

