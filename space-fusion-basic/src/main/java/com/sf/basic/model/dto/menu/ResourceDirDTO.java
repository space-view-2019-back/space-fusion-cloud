package com.sf.basic.model.dto.menu;

import com.sf.basic.model.entity.SResource;
import com.sf.basic.model.enums.LayoutTypeEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceDirDTO {

    private Long id;

    /**
     * 父级ID
     */
    private Long parentId;

    /**
     * 菜单名称
     */
    @NotBlank
    private String name;

    /**
     * 菜单显示顺序
     */
    @NotNull
    @Min(value = 1, message = "顺序最小为1")
    private Integer sort;

    /**
     * 菜单icon
     */
    @NotBlank
    private String icon;

    /**
     * 描述
     */
    @NotBlank
    private String description;

    /**
     * 菜单状态，true-启用 false-停用
     */
    @NotNull
    private Boolean status;

    /**
     * 系统类型
     */
    @NotNull
    private Long systemId;

    /**
     * 布局类型
     */
    private LayoutTypeEnum layoutType;

    public SResource tranEty() {
        SResource sResource = new SResource(id, parentId, name, icon, sort, status, description, systemId);
        if(Objects.nonNull(layoutType)){
            sResource.setLayoutType(layoutType);
        }
        return sResource;
    }

}
