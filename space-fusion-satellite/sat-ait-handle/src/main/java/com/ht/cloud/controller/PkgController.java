package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.QuerySatellitesDTO;
import com.ht.cloud.model.entity.BParaClass;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSysClass;
import com.ht.cloud.model.entity.GSatelite;
import com.ht.cloud.model.vo.param.PackageGroup;
import com.ht.cloud.model.vo.param.PackageParamGroup;
import com.ht.cloud.model.vo.param.SystemClassGroup;
import com.ht.cloud.service.*;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
@SatPermission(apiDesc = "AIT遥测包")
@RestController
@RequestMapping("/pkg")
public class PkgController {

    @Autowired
    private IGSateliteService sateliteService;

    @Autowired
    private IBSysClassService sysClassService;

    @Autowired
    private IBParaClassService paraClassService;

    @Autowired
    private IBParamService paramService;

    /**
     * 获取参数包分组
     *
     * @param satelliteDTO
     * @return
     */
    @SatPermission(apiDesc = "获取参数包分组")
    @PostMapping(value = "/paramGroup")
    public CommonResponse<List<SystemClassGroup>> paramGroup(@RequestBody @Valid QuerySatellitesDTO satelliteDTO) {

        List<GSatelite> sateliteList = sateliteService.lambdaQuery().in(GSatelite::getSateliteGuid, satelliteDTO.getSatelliteIds()).list();
        if (sateliteList.size() != satelliteDTO.getSatelliteIds().size()) {
            return CommonResponse.errorID();
        }
        Map<String, List<GSatelite>> sateliteGroupMap = sateliteList.stream().collect(Collectors.groupingBy(GSatelite::getSateliteDbName));

        //        // 使用 Map 便于根据包名去重和聚合
        Map<String, SystemClassGroup> systemClassGroupMap = new LinkedHashMap<>();
        sateliteGroupMap.forEach((dbName, satelites) -> {
            List<BSysClass> sysClassList = ServiceUtil.instance.getAitDynamicDataSourceCache().execute(dbName, () -> sysClassService.lambdaQuery().list());

            sysClassList.forEach(sysClass -> {
                SystemClassGroup systemClassGroup = systemClassGroupMap.computeIfAbsent(sysClass.showCode(),
                        k -> new SystemClassGroup(sysClass.showCode())
                );
                satelites.forEach(satelite -> {
                    // 获取该卫星下的包集合
                    List<BParaClass> pkgList = ServiceUtil.instance.getSatellitePackageMap().get(BParaClass.getPkgKey(sysClass.getGuId(),dbName));
                    if (CollectionUtil.isNotEmpty(pkgList)) {
                        pkgList.forEach(pkg -> {
                            PackageGroup packageGroup = systemClassGroup.addPackage(pkg);
                            String pkgCode =  ServiceUtil.instance.getParamKey(
                                    ServiceUtil.instance.getSatCodeMap().get(satelite.getSateliteGuid())
                                    ,pkg.getClassName());
                            packageGroup.getPkgId().put(satelite.getSateliteGuid(),pkgCode);
                            if(!satelliteDTO.isPkg()){
                                // 获取该包下所有参数
                                List<BParam> paramList = ServiceUtil.instance.getPackageParamMap().get(pkgCode);
                                if (CollectionUtil.isNotEmpty(paramList)) {
                                    paramList.forEach(item->{
                                        packageGroup.addPackageParam(item,pkgCode);
                                    });
                                }
                            }
                        });
                    }
                });
            });
        });
        List<SystemClassGroup> systemClassGroupList = systemClassGroupMap.values().stream().sorted(Comparator.comparing(SystemClassGroup::getSysCode)).toList();
        for (SystemClassGroup systemClassGroup : systemClassGroupList) {
            // 先按参数code（pc）排序，再按参数名称（pn）排序
            systemClassGroup.getPackageGroups().sort(Comparator.comparing(PackageGroup::getPkgCode));
            systemClassGroup.getPackageGroups().forEach(packageGroup -> {
                // 先按参数code（pc）排序，再按参数名称（pn）排序
                packageGroup.getParamList().sort(Comparator.comparing(PackageParamGroup::getPc)
                        .thenComparing(PackageParamGroup::getPn));
            });
        }
        return CommonResponse.success(systemClassGroupList);
    }

}
