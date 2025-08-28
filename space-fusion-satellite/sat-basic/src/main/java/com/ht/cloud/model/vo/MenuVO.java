package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MenuVO {

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 父级ID
     */
    private Long parentId;

    /**
     * 菜单名称
     */
    private String name;

    /**
     * 菜单URL
     */
    private String url;

    /**
     * 菜单显示顺序
     */
    private Integer sort;

    /**
     * 菜单icon
     */
    private String icon;

    /**
     * 前端是否隐藏，true-隐藏 false-显示
     */
    private Boolean hidden;

    @TableField(exist = false)
    private List<MenuVO> children = new ArrayList<>();

}
