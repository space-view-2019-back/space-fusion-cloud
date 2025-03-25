package com.sf.basic.model.dto.menu;

import com.sf.basic.model.entity.SResource;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceDTO {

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
     * 路由路径/外链URL
     */
    private List<String> apiList;

    /**
     * 权限标识，当type=3时使用，例如user:add
     */
    @NotBlank
    private String permissionCode;

    /**
     * 关联类型
     */
    @NotNull
    private ResourceRelateTypeEnum relatedType;

    /**
     * 显示排序
     */
    @NotNull
    private Integer sort;

    /**
     * 启用状态（true=是；false=否）
     */
    @NotNull
    private Boolean status;

    /**
     * 系统类型
     */
    private Long systemId;


    public SResource tranEty() {
        return new SResource(id, parentId, name, JacksonUtil.toJsonString(apiList), permissionCode, sort, status, relatedType, systemId);
    }

}
