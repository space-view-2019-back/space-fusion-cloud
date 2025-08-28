package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.forest.ait.model.response.AuthSatellitePackageResponse;
import com.ht.cloud.forest.ait.model.response.AuthSatelliteParamResponse;
import com.ht.cloud.forest.ait.model.response.AuthSatelliteResponse;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public class SyncAitBasicDataThread extends Thread {

    @Override
    public void run() {
        if (ServiceUtil.instance.isOpenAit()) {
            log.info("开启AIT基础数据同步");
            ServiceUtil.instance.initAitToken();
            startHandle();
        }
    }

    private void startHandle() {
        syncAitSatellite();

    }

    private void syncAitPackage( Map<Long,List<BSatellite>> satelliteGroupMap ) {
        List<BPackage> packages = new ArrayList<>();
        List<BParam> params = new ArrayList<>();
        satelliteGroupMap.forEach((constellationId,satelliteGroups) -> {
            try {
                String styleId = String.valueOf(constellationId);
                AuthSatellitePackageResponse authSatellitePackageResponse = ServiceUtil.instance.getAitApiClient().getSatellitePackageList(styleId);
                if (CollectionUtil.isNotEmpty(authSatellitePackageResponse.getData())) {
                    satelliteGroups.forEach(satellite->{
                        String satelliteId = String.valueOf(satellite.getId());
                        Map<String, AuthSatellitePackageResponse.PackageData> groupMap = authSatellitePackageResponse.getData().stream().collect(Collectors.toMap(AuthSatellitePackageResponse.PackageData::getLabel, Function.identity()));
                        appendAitPackage(groupMap, "地面", packages,params, styleId,satelliteId);
                        appendAitPackage(groupMap, "星上", packages,params, styleId, satelliteId);
                    });
                }
            } catch (Exception e) {
                log.error("AIT getSatellitePackageList 接口调用失败", e);
            }
        });
        ServiceUtil.instance.getPackageService().lambdaUpdate().eq(BPackage::isAitFlag, Boolean.TRUE).remove();
        ServiceUtil.instance.getParamService().lambdaUpdate().eq(BParam::isAitFlag, Boolean.TRUE).remove();
        ServiceUtil.instance.getPackageService().saveBatch(packages);
        ServiceUtil.instance.getParamService().saveBatch(params);
    }

    private void appendAitPackage(Map<String, AuthSatellitePackageResponse.PackageData> groupMap,String key,
                                  List<BPackage> packages,List<BParam> params,
                                  String styleId, String satelliteId) {
        AuthSatellitePackageResponse.PackageData rootData = groupMap.get(key);
        if (ObjectUtil.isNotNull(rootData) && CollectionUtil.isNotEmpty(rootData.getChildren())) {

            rootData.getChildren().forEach(dataInfo -> {
                List<String> pkgInfos = new ArrayList<>( Arrays.asList(dataInfo.getLabel().split("_")));
                String packageCode = key  +"_"+pkgInfos.getFirst();
                pkgInfos.removeFirst();
                String packageName = StrUtil.join("_", pkgInfos);
                BPackage pkg = dataInfo.transEty(packageCode,packageName,satelliteId);
                packages.add(pkg);
                try {
                    AuthSatelliteParamResponse authSatelliteParamResponse = ServiceUtil.instance.getAitApiClient().getSatelliteParamList(styleId, String.valueOf(dataInfo.getId()), satelliteId);
                    if (CollectionUtil.isNotEmpty(authSatelliteParamResponse.getRows())) {
                        authSatelliteParamResponse.getRows().forEach(paramData -> {
                            params.add(paramData.transEty(satelliteId,pkg.getId()));
                        });
                    }
                } catch (Exception e) {
                    log.error("AIT getSatelliteParamList 接口调用失败", e);
                }
            });
        }
    }

    private void syncAitSatellite() {
        List<BSatellite> satellites = new ArrayList<>();
        List<BConstellation> constellations = new ArrayList<>();
        try {
            AuthSatelliteResponse satelliteResponse = ServiceUtil.instance.getAitApiClient().getSatelliteList();
            satelliteResponse.getRows().forEach(style -> {
                constellations.add(new BConstellation(style.getStyleGuid(), style.getStyleName() + "_AIT"));
                Long styleGuid = style.getStyleGuid();
                appendAitSatellite(satellites, style.getGSateliteList(), styleGuid);
                //如果有卫批次
                if (CollectionUtil.isNotEmpty(style.getGBathCustomList())) {
                    style.getGBathCustomList().forEach(bath -> {
                        appendAitSatellite(satellites, bath.getGSateliteList(), styleGuid);
                    });
                }
            });
            ServiceUtil.instance.getSatelliteService().lambdaUpdate().eq(BSatellite::isAitFlag, Boolean.TRUE).remove();
            ServiceUtil.instance.getConstellationService().lambdaUpdate().eq(BConstellation::isAitFlag, Boolean.TRUE).remove();
            ServiceUtil.instance.getSatelliteService().saveBatch(satellites);
            ServiceUtil.instance.getConstellationService().saveBatch(constellations);
            syncAitPackage(satellites.stream().collect(Collectors.groupingBy(BSatellite::getConstellationId)));
            satellites.forEach(item->{
                ServiceUtil.instance.initSatelliteParamCache(item.getId());
            });
        } catch (Exception e) {
            log.error("AIT getSatelliteList 接口调用失败", e);
        }
    }

    private void appendAitSatellite(List<BSatellite> satellites, List<AuthSatelliteResponse.SatelliteStyle.Satelite> gSateliteList, Long styleGuid) {
        if (CollectionUtil.isNotEmpty(gSateliteList)) {
            gSateliteList.forEach(satellite -> {
                satellites.add(BSatellite.makeAit(satellite.getSateliteGuid(), satellite.getSateliteName(), String.valueOf(satellite.getSateliteSerialnum()), styleGuid));
            });
        }

    }

}
