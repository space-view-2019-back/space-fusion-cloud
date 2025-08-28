package com.ht.cloud.model.dto.ins;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: 任务数据查询DTO
 * @author: JiachengLai
 * @create: 2022-04-28
 **/

@Data
public class SaveInsGroupDTO {

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 代号
     */
    @NotNull(message = "代号必填")
    private String code;

    /**
     * 名称
     */
    @NotNull(message = "名称必填")
    private String name;

    /**
     * 卫星ID
     */

    @NotNull(message = "卫星ID必填")
    private Long satelliteId;

    /**
     * 描述
     */
    private String description;
}
