package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.enums.LayoutTypeEnum;
import com.sf.basic.model.enums.ResourceFuncTypeEnum;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.model.enums.ResourceTypeEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("s_resource")
public class SResource implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 父菜单id，默认顶级菜单id为0
     */
    private Long parentId;

    /**
     * 菜单名称
     */
    private String name;

    /**
     * 菜单类型（ 0-菜单；1-目录；2-外链；3-按钮权限 ）
     */
    private ResourceTypeEnum type;

    /**
     * 关联类型（0:未关联,1-卫星；2-卫星分系统,）
     */
    private ResourceRelateTypeEnum relatedType;

    /**
     * 菜单icon
     */
    private String icon;

    /**
     * 路由路径/外链URL
     */
    private String path;

    /**
     * 组件路径(vue页面完整路径，省略.vue后缀)
     */
    private String component;

    /**
     * 权限标识，当type=3时使用，例如user:add
     */
    private String permissionCode;

    /**
     * 显示排序
     */
    private Integer sort;

    /**
     * 布局类型：0-常规 1- 外链 2- 定制
     */
    private LayoutTypeEnum layoutType = LayoutTypeEnum.NORMAL_LAYOUT;

    /**
     * 系统类型
     */
    private Long systemId;

    /**
     * 启用状态（true=是；false=否）
     */
    private Boolean status = true;


    /**
     * 公用（true=是；false=否），只在type为0-菜单时有用
     */
    private Boolean pubFlag = false;

    /**
     * 功能类型
     */
    private ResourceFuncTypeEnum funcType;

    /**
     * 描述
     */
    private String description;

    public String transPermissionCode(Object satelliteId) {
        return String.format("%s:%s", permissionCode, satelliteId);
    }


    public SResource(Long id, Long parentId, String name, String path, String permissionCode, Integer sort, Boolean status, ResourceRelateTypeEnum relatedType, Long systemId) {
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.path = path;
        this.permissionCode = permissionCode;
        this.sort = sort;
        this.status = status;
        this.type = ResourceTypeEnum.BUTTON;
        this.relatedType = relatedType;
        this.systemId = systemId;

    }


    public SResource(Long parentId, ResourceRelateTypeEnum relatedType, Long systemId) {
        this.parentId = parentId;
        this.name = SystemGlobalConstant.WEB_PAGE_ACCESS;
        this.permissionCode = this.name;
        this.sort = 1;
        this.status = Boolean.TRUE;
        this.type = ResourceTypeEnum.BUTTON;
        this.relatedType = relatedType;
        this.systemId = systemId;
        this.path = JacksonUtil.toJsonString(Collections.emptyList());
    }

    public SResource(Long id, Long parentId, String name, String icon, Integer sort, Boolean status, String description, Long systemId) {
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.icon = icon;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.type = ResourceTypeEnum.DIRECTORY;
        this.relatedType = ResourceRelateTypeEnum.UN_RELATE;
        this.systemId = systemId;
    }

    public SResource(Long id, Long parentId, String name, String icon, String path, String component, String permissionCode, Integer sort, LayoutTypeEnum layoutType, Boolean status, ResourceRelateTypeEnum relatedType
            , String description, Long systemId, Boolean pubFlag) {
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.icon = icon;
        this.path = path;
        this.component = component;
        this.permissionCode = permissionCode;
        this.sort = sort;
        this.layoutType = layoutType;
        this.status = status;
        this.type = ResourceTypeEnum.MENU;
        this.relatedType = relatedType;
        this.description = description;
        this.systemId = systemId;
        this.pubFlag = pubFlag;
    }
}
