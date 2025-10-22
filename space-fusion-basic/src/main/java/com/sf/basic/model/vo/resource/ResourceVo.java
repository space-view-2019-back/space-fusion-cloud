package com.sf.basic.model.vo.resource;


import com.sf.basic.model.entity.SResource;
import com.sf.basic.model.enums.LayoutTypeEnum;
import com.sf.basic.model.enums.SystemIdentityTypeEnum;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.model.enums.ResourceTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class ResourceVo {

    /**
     * 菜单ID
     */
    private Long id;

    /**
     * 菜单名称
     */
    private String name;

    /**
     * 系统类型
     */
    private Long systemId;

    /**
     * 菜单类型
     */
    private ResourceTypeEnum type;

    /**
     * 关联类型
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
     * 布局类型
     */
    private LayoutTypeEnum layoutType;

    /**
     * 公用（true=是；false=否），只在type为1-菜单时有用
     */
    @NotNull
    private Boolean pubFlag = false;

    /**
     * 菜单集合
     */
    private List<ResourceVo> resources;

    /**
     * 按钮集合
     */
    private Map<String, String> buttons;

    /**
     * 平台标识(暂时是低代码平台菜单使用)
     */
    private SystemIdentityTypeEnum systemIdentityType;


    public ResourceVo(String name, Long systemId, ResourceTypeEnum type, ResourceRelateTypeEnum relatedType, String icon, String path, String component, LayoutTypeEnum layoutType) {
        this.name = name;
        this.type = type;
        this.systemId = systemId;
        this.relatedType = relatedType;
        this.icon = icon;
        this.path = path;
        this.component = component;
        this.layoutType = layoutType;
    }

    public static ResourceVo makeDir(SResource res) {
        ResourceVo resourceVo = new ResourceVo(res.getName(), res.getSystemId(), res.getType(), res.getRelatedType(), res.getIcon(), res.getPath(), res.getComponent(), res.getLayoutType());
        resourceVo.setResources(new ArrayList<>());
        return resourceVo;
    }

    public static ResourceVo NULL() {
       return null;
    }

    public static ResourceVo makeMenu(SResource res) {
        ResourceVo resourceVo = new ResourceVo(res.getName(), res.getSystemId(), res.getType(), res.getRelatedType(), res.getIcon(), res.getPath(), res.getComponent(), res.getLayoutType());
        resourceVo.setButtons(new HashMap<>());
        resourceVo.setId(res.getId());
        resourceVo.setPubFlag(res.getPubFlag());
        return resourceVo;
    }

}
