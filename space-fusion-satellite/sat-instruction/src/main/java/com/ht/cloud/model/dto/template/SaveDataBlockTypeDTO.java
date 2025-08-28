package com.ht.cloud.model.dto.template;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.entity.BDataBlockType;
import com.ht.cloud.model.entity.BDataBlockTypeDetail;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;


@Data
@EqualsAndHashCode(callSuper = false)
public class SaveDataBlockTypeDTO {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 类型名称
     */
    @NotBlank
    private String name;

    /**
     * 类型描述
     */
    private String description;

    /**
     * 卫星id，b_satellite表主键
     */
    @NotNull
    private Long satelliteId;

    /**
     * 某一数据块类型中的数据块条内容详情
     */
    @TableField(exist = false)
    private List<SaveDataBlockTypeDetailDTO> dataBlockTypeDetailList;

    public BDataBlockType transEty() {
        Long gid = ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
        return new BDataBlockType(gid, name, description, satelliteId);
    }

    public List<BDataBlockTypeDetail> transListEty() {
        return dataBlockTypeDetailList.stream().map(item -> item.transEty(getId())).toList();
    }

}
