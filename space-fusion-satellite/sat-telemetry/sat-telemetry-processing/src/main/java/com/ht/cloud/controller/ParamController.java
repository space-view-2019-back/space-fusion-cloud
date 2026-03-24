package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.intg.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.model.enums.SyncTypeEnum;
import com.ht.cloud.service.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.Sm4Util;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 遥测参数接口
 */
@Slf4j
@RestController
@RequestMapping("/param")
@SatPermission(apiDesc = "遥测参数接口", satellite = true)
public class ParamController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBPackageService packageService;

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBCurvePointService curvePointService;

    @Autowired
    private IBCurveService curveService;

    @Autowired
    private IBTemperatureService temperatureService;

    /**
     * 同步遥测参数解析
     *
     * @param aesData 加密数据
     * @return
     */
    @SatPermission(apiDesc = "同步遥测参数解析",type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/syncParam")
    public CommonResponse<?> syncParam(@RequestParam("data") String aesData) {
        String data = Sm4Util.decrypt(aesData);
        if (StrUtil.isEmpty(data)) {
            return CommonResponse.error("数据错误");
        }
        SyncSatelliteBo syncSatelliteBo = JacksonUtil.parseObject(data, SyncSatelliteBo.class);
        log.info("收到遥测参数同步请求：{}", syncSatelliteBo.getSatelliteName());
        BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getId).eq(BSatellite::getCnName, syncSatelliteBo.getSatelliteName()).one();
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("卫星标识不存在");
        }
        List<Long> satelliteIdList = List.of(
                2001841183828410375L,
                2001841183828410374L,
                2001841183828410373L,
                2001841183828410372L,
                2001841183828410371L,
                2001841183828410370L,
                2001841183828410369L,
                2001841183828410368L
        );

        if(!satelliteIdList.contains(satellite.getId()) && !syncSatelliteBo.getSyncType().equals(SyncTypeEnum.PARAM)) {
            log.info("暂不支持：{}", syncSatelliteBo.getSatelliteName());
            throw new InvalidParamException("暂不支持 :"+satellite.getCnName());
        }
        satelliteIdList.forEach(satelliteId -> {
            List<BPackage> updatePackageList = new ArrayList<>();
            List<BParam> updateParamList = new ArrayList<>();
            // 包删除的节点集合
            List<BPackage> removePkgList = new ArrayList<>();
            List<BParam> removeParamList = new ArrayList<>();
            Map<String, BPackage> srcPackageMap = packageService.lambdaQuery().select().eq(BPackage::getSatelliteId, satelliteId).list().stream().collect(Collectors.toMap(BPackage::getPkgCode, e -> e));
            try {
                switch (syncSatelliteBo.getSyncType()) {
                    case SyncTypeEnum.SATELLITE -> {
                        syncPackageInfo(satelliteId, srcPackageMap, syncSatelliteBo, updatePackageList, removePkgList, Boolean.TRUE);
                        syncParamInfo(satelliteId, srcPackageMap, syncSatelliteBo, updateParamList, removeParamList, Boolean.TRUE);
                    }
                    case SyncTypeEnum.PACKAGE_PARAM -> {
                        syncPackageInfo(satelliteId, srcPackageMap, syncSatelliteBo, updatePackageList, removePkgList, Boolean.FALSE);
                        syncParamInfo(satelliteId, srcPackageMap, syncSatelliteBo, updateParamList, removeParamList, Boolean.TRUE);
                    }
                    case SyncTypeEnum.PACKAGE -> {
                        syncPackageInfo(satelliteId, srcPackageMap, syncSatelliteBo, updatePackageList, removePkgList, Boolean.FALSE);
                    }
                    case SyncTypeEnum.PARAM -> {
                        syncParamInfo(satelliteId, srcPackageMap, syncSatelliteBo, updateParamList, removeParamList, Boolean.FALSE);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            // 包更新
            if (CollectionUtil.isNotEmpty(updatePackageList)) {
                log.info("{} 刷新【遥测包】缓存 {}", syncSatelliteBo.getSatelliteName(), updatePackageList.size());
                packageService.saveOrUpdateBatch(updatePackageList);
                CacheManager.refreshPackageCache(satelliteId, updatePackageList);
            }
            if (CollectionUtil.isNotEmpty(removePkgList)) {
                // 删除包下面的数据及缓存
                CacheManager.clearPackageCache(satelliteId, removePkgList);
                // 增加需要清除关联参数的缓存
                List<BParam> joinParamList = paramService.lambdaQuery().select(BParam::getId, BParam::getPkgId, BParam::getSatelliteId, BParam::getParaCode).in(BParam::getPkgId, removePkgList.stream().map(BPackage::getId).collect(Collectors.toList())).list();
                CacheManager.clearParamCache(joinParamList);
                log.info("{} 清除【遥测包】缓存", syncSatelliteBo.getSatelliteName());
            }
            // 参数更新
            if (CollectionUtil.isNotEmpty(updateParamList)) {
                log.info("{} 刷新【遥测参】缓存 {}", syncSatelliteBo.getSatelliteName(), updateParamList.size());
                paramService.removeBatchByIds(updateParamList.stream().map(BParam::getId).collect(Collectors.toList()));
                paramService.saveBatch(updateParamList);
                CacheManager.refreshParamCache(satelliteId, updateParamList);
            }
            if (CollectionUtil.isNotEmpty(removeParamList)) {
                log.info("{} 清除【遥测参】缓存", syncSatelliteBo.getSatelliteName());
                // 清除关联卫星缓存
                CacheManager.clearParamCache(removeParamList);
            }
        });
        log.info("======同步完成===");
        return CommonResponse.success();
    }

    private void syncPackageInfo(Long satelliteId, Map<String, BPackage> srcPackageMap, SyncSatelliteBo syncSatelliteBo, List<BPackage> updatePackageList, List<BPackage> removePackageList, Boolean checkRemove) {
        Map<String, SyncPackageBo> syncPackageMap = syncSatelliteBo.getPackageList().stream().collect(Collectors.toMap(SyncPackageBo::getPkgCode, e -> e));
        // 一体化遥测参包同步，有就修改，没有就新增
        syncPackageMap.forEach((pkgCode, pkgInfo) -> {
            BPackage cachePackage = srcPackageMap.get(pkgCode);
            Long packageId = null;
            if (ObjectUtil.isNotNull(cachePackage)) {
                packageId = cachePackage.getId();
            }
            BPackage addPackage = pkgInfo.transEntity(packageId, satelliteId);
            updatePackageList.add(addPackage);
            srcPackageMap.put(addPackage.getPkgCode(), addPackage);
        });
        // 判断运管需要移除的包
        if (checkRemove) {
            srcPackageMap.forEach((pkgCode, pkgInfo) -> {
                if (!syncPackageMap.containsKey(pkgCode)) {
                    // 删除
                    removePackageList.add(pkgInfo);
                }
            });
        }
    }

    private void syncParamInfo(Long satelliteId, Map<String, BPackage> srcPackageMap, SyncSatelliteBo syncSatelliteBo, List<BParam> updateParamList, List<BParam> removeParamList, Boolean checkRemove) {
        boolean isPkgParam = syncSatelliteBo.getPackageList().size() == 1;
        // 判断一体化的业务逻辑
        Map<String, BParam> srcParamMap = paramService.lambdaQuery().select(BParam::getParaCode, BParam::getId, BParam::getPkgId)
                .eq(BParam::getSatelliteId, satelliteId)
                .like(isPkgParam, BParam::getParaCode, syncSatelliteBo.getPackageList().get(0).getPkgCode())
                .list().stream().collect(Collectors.toMap(BParam::getParaCode, e -> e));

        List<SyncParamBo> syncParamBoList = syncSatelliteBo.getPackageList().stream()
                .filter(item -> CollectionUtil.isNotEmpty(item.getParamList()))
                .flatMap(item -> item.getParamList().stream()).collect(Collectors.toList());

        Map<String, SyncParamBo> syncSatelliteBoMap = syncParamBoList.stream().collect(Collectors.toMap(SyncParamBo::getPC, e -> e));

        // 一体化遥测参数同步，有就修改，没有就新增
        syncSatelliteBoMap.forEach((paramCode, paramInfo) -> {
            BPackage packageInfo = srcPackageMap.get(paramInfo.getPkC());
            if (ObjectUtil.isNull(packageInfo)) {
                throw new InvalidParamException("参数同步：未识别的包代号： " + paramInfo.getPkC());
            }
            BParam cacheParam = srcParamMap.get(paramCode);
            Long paramId = null;
            if (ObjectUtil.isNotNull(cacheParam)) {
                paramId = cacheParam.getId();

            }
            updateParamList.add(paramInfo.transEntity(paramId, satelliteId, packageInfo.getId()));
        });

        if (checkRemove) {
            srcParamMap.forEach((paramCode, paramInfo) -> {
                if (!syncSatelliteBoMap.containsKey(paramCode)) {
                    // 删除
                    removeParamList.add(paramInfo);
                }
            });
        }
        // 校验完后统一处理
        List<String> curveCodeList = new ArrayList<>();
        List<String> tempCodeList = new ArrayList<>();
        List<BCurve> curveList = new ArrayList<>();
        List<BCurvePoint> curvePointList = new ArrayList<>();
        List<BTemperature> temperatures = new ArrayList<>();

        // 清除旧规则
        syncParamBoList.forEach(param -> {
            switch (param.getPI()) {
                case ProcIdTypeEnum.CURVE, ProcIdTypeEnum.COMPLEMENT_CURVE -> {
                    curveCodeList.add(param.getPD());
                    SyncCurveBo syncCurveBo = JacksonUtil.parseObject(param.getHl(), SyncCurveBo.class);
                    BCurve curve = syncCurveBo.tranEny(satelliteId);
                    curveList.add(curve);
                    curve.setCurvePointList(syncCurveBo.getPL().stream().map(item -> item.tranEny(satelliteId, curve.getId())).toList());
                    curvePointList.addAll(curve.getCurvePointList());
                    param.getEntity().setCurve(curve);
                }
                case ProcIdTypeEnum.TEMPERATURE -> {
                    tempCodeList.add(param.getPC());
                    SyncTemperatureBo syncTemperatureBo = JacksonUtil.parseObject(param.getHl(), SyncTemperatureBo.class);
                    BTemperature temperature = syncTemperatureBo.tranEny(satelliteId, param.getPC());
                    temperatures.add(temperature);
                    param.getEntity().setTemperature(temperature);
                }
            }
        });
        if (CollectionUtil.isNotEmpty(curveCodeList)) {
            List<String> cacheCurveList = curveService.lambdaQuery().in(BCurve::getCode, curveCodeList).eq(BCurve::getSatelliteId, satelliteId).list().stream().map(BCurve::getId).collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(cacheCurveList)) {
                curveService.lambdaUpdate().in(BCurve::getId, cacheCurveList).remove();
                curvePointService.lambdaUpdate().in(BCurvePoint::getCurveId, cacheCurveList).remove();
            }
        }
        curveService.saveBatch(curveList);
        curvePointService.saveBatch(curvePointList);
        if (CollectionUtil.isNotEmpty(tempCodeList)) {
            temperatureService.lambdaUpdate().in(BTemperature::getParamCode, tempCodeList).eq(BTemperature::getSatelliteId, satelliteId).remove();
        }
        temperatureService.saveBatch(temperatures);
    }

}
