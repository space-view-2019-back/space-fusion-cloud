package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.unit.QuerySatelliteUnitBo;
import com.ht.cloud.model.bo.unit.SaveSatelliteUnitBo;
import com.ht.cloud.model.bo.unit.ValidSatelliteUnitBo;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BSatelliteUnit;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.model.vo.QueryWatchVo;
import com.ht.cloud.model.vo.unit.SatelliteUnitConfigVo;
import com.ht.cloud.model.vo.unit.SatelliteUnitQueryVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBSatelliteUnitService;
import com.ht.cloud.service.IBWatchRuleService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 卫星组件管理
 */
@Slf4j
@Tag(name = "satelliteUnitController", description = "卫星组件管理相关的接口，包括卫星组件的查询、保存、验证等功能")
@RestController
@RequestMapping("/satelliteUnit")
@SatPermission(satellite = true, apiDesc = "卫星组件管理")
public class SatelliteUnitController {

    @Autowired
    private IBSatelliteUnitService satelliteUnitService;

    @Autowired
    private IBWatchRuleService watchRuleService;

    @Autowired
    private IBSatelliteService satelliteService;


    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 获取部件列表
     */
    @Operation(summary = "获取部件列表", description = "获取卫星部件分组配置列表")
    @PostMapping(value = "/getQueryConfig")
    @SatPermission(satellite = true, apiDesc = "获取部件列表")
    public CommonResponse<SatelliteUnitQueryVo> getQueryConfig() {
        List<VueSelectVO> unitGroupList = new ArrayList<>();
        SatelliteUnitQueryVo queryVo = new SatelliteUnitQueryVo(unitGroupList);
        satelliteUnitService.lambdaQuery().select(BSatelliteUnit::getUnitGroup, BSatelliteUnit::getUnitStyle, BSatelliteUnit::getProviderName).list().stream()
                .collect(Collectors.groupingBy(BSatelliteUnit::getUnitGroup)).forEach((unitGroup, grupList) -> {
                    queryVo.getUnitGroupList().add(unitGroup);
                    VueSelectVO vo = new VueSelectVO(unitGroup);
                    grupList.stream().map(item -> item.providerStyle()).collect(Collectors.toSet()).stream().forEach(providerStyle -> {
                        vo.getChildren().add(new VueSelectVO(providerStyle));
                    });
                    unitGroupList.add(vo);
                });
        return CommonResponse.success(queryVo);
    }

    /**
     * 获取部件统计查询列表
     */
    @Operation(summary = "获取部件统计查询列表", description = "按部件或卫星维度获取部件统计查询下拉结构")
    @SatPermission(satellite = true, apiDesc = "获取部件统计查询列表")
    @PostMapping(value = "/getTotalQueryInfo")
    public CommonResponse<List<VueSelectVO>> getTotalQueryInfo(@RequestParam boolean groupByUnit) {
        List<BSatelliteUnit> satelliteUnitList = satelliteUnitService.lambdaQuery().list();
        Map<Long, String> satNameMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));

        List<VueSelectVO> selectVOS = new ArrayList<>();
        if (groupByUnit) {
            satelliteUnitList.forEach(satelliteUnit -> {
                satelliteUnit.init();
                VueSelectVO unitGroupVO = pubSubVo(satelliteUnit.getUnitGroup(), null);
                VueSelectVO providerStyle = pubSubVo(satelliteUnit.providerStyle(), unitGroupVO);
                satelliteUnit.getUnitPersonList().forEach(item -> {
                    VueSelectVO satVo = pubSubVo(providerStyle.getValue() + StrUtil.COMMA + item.getSatId(), providerStyle);
                    satVo.setLabel(satNameMap.get(item.getSatId()));
                });
                selectVOS.add(unitGroupVO);
            });
        } else {
            Map<String, VueSelectVO> satNameVOMap = new HashMap<>();
            satelliteUnitList.forEach(satelliteUnit -> {
                satelliteUnit.init();
                // 卫星聚合
                satelliteUnit.getUnitPersonList().forEach(item -> {
                    VueSelectVO satNameVO = pubSubVo(satNameVOMap, satNameMap.get(item.getSatId()));
                    VueSelectVO unitGroupVO = pubSubVo(satelliteUnit.getUnitGroup(), satNameVO);
                    VueSelectVO styleVo = pubSubVo(satelliteUnit.providerStyle() + StrUtil.COMMA + item.getSatId(), unitGroupVO);
                    styleVo.setLabel(satelliteUnit.providerStyle());
                });
            });
            selectVOS.addAll(satNameVOMap.values().stream().collect(Collectors.toList()));
        }
        return CommonResponse.success(selectVOS);
    }

    private VueSelectVO pubSubVo(String key, VueSelectVO mainSelectVo) {
        VueSelectVO selectVo = new VueSelectVO(key);
        if (ObjectUtil.isNotNull(mainSelectVo)) {
            if (CollectionUtil.isEmpty(mainSelectVo.getChildren())) {
                mainSelectVo.setChildren(new ArrayList<>());
            }
            if (!mainSelectVo.getChildren().contains(selectVo)) {
                mainSelectVo.getChildren().add(selectVo);
            }
        }
        return selectVo;
    }


    private VueSelectVO pubSubVo(Map<String, VueSelectVO> selectVOMap, String key) {
        VueSelectVO selectVo = selectVOMap.get(key);
        if (ObjectUtil.isNull(selectVo)) {
            selectVo = new VueSelectVO(key);
            selectVo.setChildren(new ArrayList<>());
            selectVOMap.put(key, selectVo);
        }
        return selectVo;
    }


    /**
     * 获取部件获取供应商列表
     *
     * @return
     */
    @Operation(summary = "获取部件供应商列表", description = "获取卫星部件供应商配置列表")
    @SatPermission(satellite = true, apiDesc = "获取部件获取供应商列表")
    @PostMapping(value = "/getProviderConfig")
    public CommonResponse<List<String>> getProviderConfig() {
        SatelliteUnitConfigVo satelliteUnitConfigVo = getSatelliteConfig();
        return CommonResponse.success(satelliteUnitConfigVo.getProviderList());
    }

    private SatelliteUnitConfigVo getSatelliteConfig() {
        return JacksonUtil.parseObject(customDictService.getValue(SatCustomDictGlobalConstant.SATELLITE_UNIT_CONFIG), SatelliteUnitConfigVo.class);
    }

    private void updateSatelliteConfig(SatelliteUnitConfigVo satelliteUnitConfigVo) {
        customDictService.lambdaUpdate().set(DCustomDict::getValue, JacksonUtil.toJsonString(satelliteUnitConfigVo))
                .eq(DCustomDict::getLabel, SatCustomDictGlobalConstant.SATELLITE_UNIT_CONFIG).update();
    }

    /**
     * 校验部件入库条件
     *
     * @return
     */
    @Operation(summary = "校验部件入库条件", description = "校验卫星部件是否存在重复设备信息")
    @PostMapping(value = "/validUnitInfo")
    @SatPermission(satellite = true, apiDesc = "校验部件入库条件")
    public CommonResponse validUnitInfo(@RequestBody @Valid ValidSatelliteUnitBo validSatelliteUnitBo) {
        boolean result = satelliteUnitService.lambdaQuery().ne(ObjectUtil.isNotNull(validSatelliteUnitBo.getId()),
                        BSatelliteUnit::getId, validSatelliteUnitBo.getId())
                .eq(StrUtil.isNotBlank(validSatelliteUnitBo.getUnitStyle()), BSatelliteUnit::getUnitStyle, validSatelliteUnitBo.getUnitStyle())
                .eq(StrUtil.isNotBlank(validSatelliteUnitBo.getProviderName()), BSatelliteUnit::getProviderName, validSatelliteUnitBo.getProviderName())
                .eq(StrUtil.isNotBlank(validSatelliteUnitBo.getDevice()), BSatelliteUnit::getDevice, validSatelliteUnitBo.getDevice())
                .count() > 0;
        if (result) {
            return CommonResponse.success();
        }
        return CommonResponse.error("存在相同的设备信息");
    }

    /**
     * saveSatelliteUnit
     *
     * @param saveSatelliteUnitBo
     * @return
     */
    @Operation(summary = "保存部件信息", description = "新增或更新卫星部件信息")
    @PostMapping(value = "/saveSatelliteUnit")
    @SatPermission(satellite = true, apiDesc = "保存部件信息")
    public CommonResponse saveSatelliteUnit(@Valid @RequestBody SaveSatelliteUnitBo saveSatelliteUnitBo) {
        if (CollectionUtil.isEmpty(saveSatelliteUnitBo.getUnitPersonList())) {
            return CommonResponse.error("部件负责人存必填");
        }
        BSatelliteUnit satelliteUnit = saveSatelliteUnitBo.transEty();
        Long loginId = SatStpUtil.getLoginId();
        if (ObjectUtil.isNotNull(saveSatelliteUnitBo.getId())) {
            if (ObjectUtil.isNull(satelliteUnitService.getById(saveSatelliteUnitBo.getId()))) {
                return CommonResponse.error("ID不存在");
            }
            satelliteUnit.setUpdateUserId(loginId);
            satelliteUnit.setUpdateTime(LocalDateTime.now());
        } else {
            satelliteUnit.setCreateUserId(loginId);
            satelliteUnit.setCreateTime(LocalDateTime.now());
        }
        ValidSatelliteUnitBo validSatelliteUnitBo = saveSatelliteUnitBo.transValidEty();
        CommonResponse response = validUnitInfo(validSatelliteUnitBo);
        if (response.isStatus()) {
            return response;
        }
        satelliteUnitService.saveOrUpdate(satelliteUnit);
        boolean updateConfig = false;
        SatelliteUnitConfigVo satelliteUnitConfigVo = getSatelliteConfig();
        if (!satelliteUnitConfigVo.getUnitGroupList().contains(satelliteUnit.getUnitGroup())) {
            satelliteUnitConfigVo.getUnitGroupList().add(satelliteUnit.getUnitGroup());
            updateConfig = true;
        }
        if (!satelliteUnitConfigVo.getProviderList().contains(satelliteUnit.getProviderName())) {
            satelliteUnitConfigVo.getProviderList().add(satelliteUnit.getProviderName());
            updateConfig = true;
        }
        if (updateConfig) {
            updateSatelliteConfig(satelliteUnitConfigVo);
        }
        return CommonResponse.success();
    }

    /**
     * 删除部件信息
     *
     * @param dataId
     * @return
     */
    @Operation(summary = "删除部件信息", description = "根据ID删除当前用户创建的卫星部件信息")
    @SatPermission(satellite = true, apiDesc = "删除部件信息")
    @PostMapping(value = "/delete")
    public CommonResponse delete(@RequestParam Long dataId) {
        boolean result = satelliteUnitService.lambdaUpdate().eq(BSatelliteUnit::getId, dataId).eq(BSatelliteUnit::getCreateUserId, StpUtil.getLoginIdAsLong()).remove();
        if (result) {
            return CommonResponse.success();
        }
        return CommonResponse.error("无权限删除");
    }

    /**
     * 查询部件列表
     *
     * @param satelliteUnitBo
     * @return
     */
    @Operation(summary = "查询部件列表", description = "分页查询卫星部件列表")
    @PostMapping(value = "/list")
    @SatPermission(satellite = true, apiDesc = "查询部件列表")
    public CommonResponse<Page<BSatelliteUnit>> list(@RequestBody QuerySatelliteUnitBo satelliteUnitBo) {
        if (StrUtil.isNotBlank(satelliteUnitBo.getUnitGroup())) {
            String[] groupInfo = satelliteUnitBo.getUnitGroup().split("@");
            satelliteUnitBo.setUnitStyle(groupInfo[0]);
            satelliteUnitBo.setProviderName(groupInfo[1]);
            satelliteUnitBo.setUnitGroup(null);
        }
        if (StrUtil.isNotBlank(satelliteUnitBo.getSatelliteId())) {
            satelliteUnitBo.setSatelliteId(String.format(SatSystemGlobalConstant.SQL_LIKE_ONE, satelliteUnitBo.getSatelliteId()));
        }
        return CommonResponse.success(satelliteUnitService.listPage(satelliteUnitBo));
    }


    /**
     * 查询部件授权信息
     *
     * @param unitId
     * @return
     */
    @Operation(summary = "查询部件授权信息", description = "查询部件关联的监控规则授权信息")
    @SatPermission(satellite = true, apiDesc = "查询部件授权信息")
    @PostMapping(value = "/assignRuleList")
    public CommonResponse<Map<String, List<QueryWatchVo>>> assignRuleList(@RequestParam Long unitId) {
        Map<Long, String> satelliteMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
        Map<String, List<QueryWatchVo>> watchRuleMap = new HashMap<>();
        List<QueryWatchVo> watchRules = watchRuleService.assignRuleList(unitId);
        watchRules.stream().collect(Collectors.groupingBy(QueryWatchVo::getSatelliteId)).forEach((satId, ruleList) -> {
            watchRuleMap.put(satelliteMap.get(satId), ruleList);
        });
        return CommonResponse.success(watchRuleMap);
    }


    /**
     * 获取卫星部件列表
     *
     * @param satelliteId
     * @return
     */
    @Operation(summary = "获取卫星部件列表", description = "根据卫星ID获取其部件分组下拉列表")
    @PostMapping(value = "/getUnitQueryList")
    @SatPermission(satellite = true, apiDesc = "获取卫星部件列表")
    public CommonResponse<List<VueSelectVO>> getUnitQueryList(@RequestParam Long satelliteId) {
        List<VueSelectVO> unitGroupList = new ArrayList<>();
        satelliteUnitService.lambdaQuery().select(BSatelliteUnit::getId, BSatelliteUnit::getUnitGroup, BSatelliteUnit::getUnitStyle, BSatelliteUnit::getProviderName)
                .like(BSatelliteUnit::getUnitPersonInfo, String.format(SatSystemGlobalConstant.SQL_LIKE_ONE, satelliteId))
                .list().stream().collect(Collectors.groupingBy(BSatelliteUnit::getUnitGroup)).forEach((unitGroup, groupList) -> {
                    VueSelectVO vo = new VueSelectVO(unitGroup);
                    groupList.forEach(satelliteUnit -> {
                        VueSelectVO subVo = new VueSelectVO(satelliteUnit.providerStyle());
                        subVo.setValue(String.valueOf(satelliteUnit.getId()));
                        vo.getChildren().add(subVo);
                    });
                    unitGroupList.add(vo);
                });
        return CommonResponse.success(unitGroupList);
    }
}
