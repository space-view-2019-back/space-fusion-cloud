package com.ht.cloud.model.dto.template;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;


@Data
public class SaveTemplateBlockCategoryDTO {

    /**
     * 主键-int8雪花算法
     */
    @NotNull
    private Long id;

    /**
     * 块种类排序
     */
    @NotNull
    private Integer sort;

}
