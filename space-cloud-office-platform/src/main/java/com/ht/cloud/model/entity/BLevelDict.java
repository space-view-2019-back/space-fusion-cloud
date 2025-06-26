package com.ht.cloud.model.entity;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.vo.ld.LevelDictVo;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-05
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_level_dict")
public class BLevelDict implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 字典类型
     */
    private LevelDictTypeEnum dictType;

    /**
     * 父节点
     */
    private Long parentId;

    /**
     * 名称
     */
    private String name;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 层级
     */
    private Integer level;

    /**
     * 层级路径
     */
    private String path;

    /**
     * 描述
     */
    private String description;


    private boolean delete;

    public BLevelDict(Long id, Long parenId, String name,LevelDictTypeEnum dictType,Long loginId,String description) {
        this.id = id;
        this.parentId = parenId;
        this.name = name;
        this.dictType = dictType;
        this.description = description;
        if (ObjectUtil.isNull(id)) {
            createBy = loginId;
            createAt = LocalDateTime.now();
        }
    }

    public LevelDictVo transShow() {
        return new LevelDictVo(id, parentId, name, sort, level, description);
    }
}
