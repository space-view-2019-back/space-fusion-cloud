package com.sf.basic.model.dto.menu;

import com.sf.basic.model.entity.SResource;
import com.sf.basic.model.enums.LayoutTypeEnum;
import com.sf.basic.model.enums.ResourceFuncTypeEnum;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceMenuDTO {

    /**
     * 主键-雪花算法
     */
    private Long id;

    /**
     * 父菜单id，默认顶级菜单id为0
     */
    @NotNull
    private Long parentId;

    /**
     * 菜单名称
     */
    @NotBlank
    private String name;

    /**
     * 关联类型
     */
    @NotNull
    private ResourceRelateTypeEnum relatedType;

    /**
     * 菜单icon
     */
    @NotBlank
    private String icon;

    /**
     * 路由路径/外链URL
     */
    @NotBlank
    private String path;

    /**
     * 组件路径(vue页面完整路径，省略.vue后缀)
     */
    @NotBlank
    private String component;

    /**
     * 权限标识，当type=3 时使用，例如user:add
     */
    @NotBlank
    private String permissionCode;

    /**
     * 显示排序
     */
    @NotNull
    private Integer sort;

    /**
     * 布局类型
     */
    @NotNull
    private LayoutTypeEnum layoutType;

    /**
     * 启用状态（true=是；false=否）
     */
    @NotNull
    private Boolean status;

    /**
     * 描述
     */
    @NotBlank
    private String description;

    /**
     * 系统类型
     */
    private Long systemId;

    /**
     * 公用（true=是；false=否），只在type为 0-菜单 时有用
     */
    @NotNull
    private Boolean pubFlag = false;

    /**
     * 功能类型
     */
    @NotNull
    private ResourceFuncTypeEnum funcType;

    public SResource tranEty() {
        SResource resource = new SResource(id, parentId, name, icon, path, component, permissionCode, sort, layoutType, status, relatedType, description, systemId, pubFlag);
        resource.setFuncType(funcType);
        return resource;
    }

}
