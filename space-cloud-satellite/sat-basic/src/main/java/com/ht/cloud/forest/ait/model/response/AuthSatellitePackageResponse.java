package com.ht.cloud.forest.ait.model.response;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.BPackage;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
public class AuthSatellitePackageResponse {

    private List<PackageData> data;
    private int code;
    private String msg;

    @Data
    // 一级节点
    public static class PackageData {
        private List<PackageData> children;
        private Long id;
        private String label;

        public BPackage transEty(String packageCode,String packageName,String satelliteId) {
            BPackage pkg = new BPackage();
            pkg.setId(IdUtil.getSnowflakeNextId());
            pkg.setPkgCode(packageCode);
            pkg.setPkgDesc(packageName);
            pkg.setPkgFlag(String.valueOf(id));
            pkg.setAitFlag(Boolean.TRUE);
            pkg.setSatelliteId(Long.valueOf(satelliteId));
            return pkg;
        }
    }
} 