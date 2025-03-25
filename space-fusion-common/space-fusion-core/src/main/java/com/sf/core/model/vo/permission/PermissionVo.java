package com.sf.core.model.vo.permission;

import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class PermissionVo {

    private String path;

    private String description;

    private boolean relatedSatellite;

    private List<PermissionVo> detailList;

    public PermissionVo(String path, String description, boolean relatedSatellite) {
        this.path = path;
        this.description = description;
        this.relatedSatellite = relatedSatellite;
    }

    public PermissionVo(String description, List<PermissionVo> detailList) {
        this.description = description;
        this.path = description;
        this.detailList = detailList;
    }

    public PermissionVo(String path, String description) {
        this.path = path;
        this.description = description;
        this.detailList = new ArrayList<>();
    }

    public PermissionVo(String description) {
        this.path = StrUtil.EMPTY;
        this.description = description;
        this.detailList = new ArrayList<>();
    }

    @Override
    public String toString() {
        return "PermissionVo{" +
                "path='" + path + '\'' +
                ", description='" + description + '\'' +
                ", relatedSatellite=" + relatedSatellite +
                '}';
    }
}
