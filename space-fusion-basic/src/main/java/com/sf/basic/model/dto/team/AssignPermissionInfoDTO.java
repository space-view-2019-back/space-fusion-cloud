package com.sf.basic.model.dto.team;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;

import com.sf.basic.model.dto.permission.AuthPermissionDTO;
import com.sf.basic.model.enums.PermissionChangeTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AssignPermissionInfoDTO {

    /**
     * 每颗星的参数列表
     */
    private Map<Long, List<AuthPermissionDTO>> paramMap;

    /**
     * 每颗星的指令列表
     */
    private Map<Long, List<AuthPermissionDTO>> insMap;

    /**
     * 所有星的资源列表
     */
    private List<AuthPermissionDTO> resourceList;


    public PermissionChangeDTO permissionChange() {
        PermissionChangeDTO permissionChangeDTO = new PermissionChangeDTO();
        permissionHandle(permissionChangeDTO, getInsMap());
        permissionHandle(permissionChangeDTO, getParamMap());
        permissionHandle(permissionChangeDTO, getResourceList(), null);
        return permissionChangeDTO;
    }

    private void permissionHandle(PermissionChangeDTO permissionChangeDTO, Map<Long, List<AuthPermissionDTO>> permissionMap) {
        // 判断权限是否有改动
        if (CollectionUtil.isNotEmpty(permissionMap)) {
            permissionMap.forEach((satelliteId, dataList) -> {
                permissionHandle(permissionChangeDTO, dataList, satelliteId);
            });
        }
    }

    private void permissionHandle(PermissionChangeDTO permissionChangeDTO, List<AuthPermissionDTO> dataList, Long satelliteId) {
        permissionChangeDTO.getRemoveList().addAll(dataList.stream().filter(item -> PermissionChangeTypeEnum.REMOVE.equals(item.getChangeType())).map(AuthPermissionDTO::getId).collect(Collectors.toList()));
        permissionChangeDTO.getAddList().addAll(dataList.stream().filter(item -> {
            if (ObjectUtil.isNull(satelliteId)) {
                item.setSatelliteId(null);
                if (item.getDataId().contains("@")) {
                    String[] dataInfo = item.getDataId().split("@");
                    item.setDataId(dataInfo[0]);
                    item.setSatelliteId(Long.valueOf(dataInfo[1]));
                }
            }
            return PermissionChangeTypeEnum.ADD.equals(item.getChangeType());
        }).collect(Collectors.toList()));
    }

}
