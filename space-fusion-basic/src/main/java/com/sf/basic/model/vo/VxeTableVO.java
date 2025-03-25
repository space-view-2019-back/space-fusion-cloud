package com.sf.basic.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VxeTableVO {

    /**
     * ID
     */
    private String id;

    /**
     * 别名ID，用户申请的时候用
     */
    private String aliasId;

    /**
     * 父级Id
     */
    private String parentId;

    /**
     * 名称
     */
    private String name;

    /**
     * 0 正常 1 添加 2 移除
     */
    private Integer status;

    /**
     * 王森前端判读状态用
     */
    private Integer editStatus = 0;

    /**
     * 是否必填
     */
    private boolean required = false;

    /**
     * 是否为自定义参数
     */
    private boolean customized = false;

    public VxeTableVO(String name, String id) {
        super();
        this.id = id;
        this.name = name;
        this.status = 0;
    }

    public VxeTableVO(String id, String parentId, String name) {
        super();
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.status = 0;
    }

    public VxeTableVO(String id, String parentId, String name, Integer status) {
        super();
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.status = status;
    }

    public VxeTableVO(String id, String aliasId, String parentId, String name, Integer status) {
        super();
        this.id = id;
        this.aliasId = aliasId;
        this.parentId = parentId;
        this.name = name;
        this.status = status;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        VxeTableVO other = (VxeTableVO) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

}
