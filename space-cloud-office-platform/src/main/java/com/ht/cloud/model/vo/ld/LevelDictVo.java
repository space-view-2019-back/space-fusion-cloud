package com.ht.cloud.model.vo.ld;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class LevelDictVo {

    /**
     * ID
     */
    private Long id;
    /**
     * 父节点ID
     */
    @JsonIgnore
    private Long parentId;

    /**
     * 名称
     */
    private String name;


    /**
     * 排序的序号
     */
    private Integer sort;

    /**
     * 层级
     */
    private Integer level;

    /**
     * 路径序号
     */
    private String path;

    /**
     * 描述
     */
    private String description;

    private List<LevelDictVo> children = new ArrayList<>();

    public LevelDictVo(Long id, Long parentId, String name, Integer sort, Integer level, String description) {
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.sort = sort;
        this.level = level;
        this.description = description;
    }
}
