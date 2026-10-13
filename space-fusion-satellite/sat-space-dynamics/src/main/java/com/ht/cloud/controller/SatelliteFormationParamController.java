package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.formation.BatchSatelliteFormationParamDTO;
import com.ht.cloud.model.dto.formation.QueryFormationParamListDTO;
import com.ht.cloud.model.dto.formation.QuerySatelliteFormationParamDTO;
import com.ht.cloud.model.dto.formation.SaveSatelliteFormationParamDTO;
import com.ht.cloud.model.entity.BAlnesBasicSatelliteRecord;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BSatelliteFormationParam;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.model.vo.formation.SatelliteFormationParamViewVO;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.ht.cloud.service.IBSatelliteFormationParamService;
import com.ht.cloud.service.IBSatelliteService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 卫星相对参数
 */
@Tag(name = "satelliteFormationParamController", description = "卫星相对参数相关接口，包括增删改查与列表查询")
@Slf4j
@RestController
@RequestMapping("/satelliteFormationParam")
@SatPermission(apiDesc = "卫星构型")
public class SatelliteFormationParamController {

    @Autowired
    private IBSatelliteFormationParamService formationParamService;


    @Autowired
    private IBAlnesMeanOrbitService alnesMeanOrbitService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 卫星构型参数（id 为空为新增，id 不为空为更新）
     */
    @Operation(summary = "卫星构型参数", description = "id 为空为新增，id 不为空为更新")
    @PostMapping("/saveOrUpdate")
    @SatPermission(apiDesc = "新增或修改卫星相对参数")
    public CommonResponse<?> saveOrUpdate(@Valid @RequestBody SaveSatelliteFormationParamDTO dto) {
        BSatelliteFormationParam entity;
        try {
            if ((SatelliteFormationParamTypeEnum.RELATIVE_ARG_OF_LAT.equals(dto.getType())
                    || SatelliteFormationParamTypeEnum.RELATIVE_RAAN.equals(dto.getType()))) {
                if (ObjectUtil.isNull(dto.getRefSatelliteId())) {
                    return CommonResponse.error("refSatelliteId 必须填写");
                } else if (ObjectUtil.isNull(dto.getValue())) {
                    return CommonResponse.error("value 必须填写");
                }
                if (ObjectUtil.isNull(dto.getId())) {
                    //确保唯一性
                    long count = formationParamService.lambdaQuery().eq(BSatelliteFormationParam::getType, dto.getType())
                            .eq(BSatelliteFormationParam::getSatelliteId, dto.getSatelliteId())
                            .eq(BSatelliteFormationParam::getRefSatelliteId, dto.getRefSatelliteId())
                            .count();
                    if (count > 0) {
                        return CommonResponse.error("当前卫星配置已存在");
                    }
                }
            } else {
                if (ObjectUtil.isNull(dto.getId())) {
                    //确保唯一性
                    long count = formationParamService.lambdaQuery().eq(BSatelliteFormationParam::getType, dto.getType())
                            .eq(BSatelliteFormationParam::getSatelliteId, dto.getSatelliteId())
                            .count();
                    if (count > 0) {
                        return CommonResponse.error("当前卫星配置已存在");
                    }
                }

            }
            entity = dto.toEntity();
        } catch (InvalidParamException e) {
            return CommonResponse.error(e.getMessage());
        }
        if (ObjectUtil.isNotNull(dto.getId())) {
            BSatelliteFormationParam existing = formationParamService.getById(dto.getId());
            if (ObjectUtil.isNull(existing)) {
                return CommonResponse.error("记录不存在");
            }
            formationParamService.updateById(entity);
        } else {
            formationParamService.save(entity);
        }
        return CommonResponse.success();
    }


    @Operation(summary = "批量添加卫星相对参数")
    @PostMapping("/batchSave")
    @SatPermission(apiDesc = "批量添加卫星相对参数")
    public CommonResponse<?> batchSave(@Valid @RequestBody BatchSatelliteFormationParamDTO dto) {
        List<SatelliteFormationParamTypeEnum> paramTypeEnums = List.of(SatelliteFormationParamTypeEnum.RELATIVE_ARG_OF_LAT, SatelliteFormationParamTypeEnum.RELATIVE_RAAN);
        if (!paramTypeEnums.contains(dto.getType())) {
            return CommonResponse.error(dto.getType().getDesc() + " ： 不支持批量添加");
        }
        //确保唯一性
        long count = formationParamService.lambdaQuery().eq(BSatelliteFormationParam::getType, dto.getType())
                .eq(!dto.isBasic(), BSatelliteFormationParam::getSatelliteId, dto.getSatelliteId())
                .eq(dto.isBasic(), BSatelliteFormationParam::getRefSatelliteId, dto.getSatelliteId())
                .count();
        if (count > 0) {
            return CommonResponse.error("当前卫星配置已存在");
        }

        List<BSatelliteFormationParam> paramList = formationParamService.lambdaQuery().eq(BSatelliteFormationParam::getType, dto.getType())
                .eq(BSatelliteFormationParam::getType, dto.getType())
                .list();

        Set<Long> satIds = paramList.stream().map(item -> item.batchId(dto.isBasic())).collect(Collectors.toSet());

        List<BSatelliteFormationParam> saveParamList = satIds.stream().map(satId -> {
            BSatelliteFormationParam entity = new BSatelliteFormationParam();
            entity.setId(IdUtil.getSnowflakeNextId());
            if (dto.isBasic()) {
                entity.setSatelliteId(satId);
                entity.setRefSatelliteId(dto.getSatelliteId());
            } else {
                entity.setSatelliteId(dto.getSatelliteId());
                entity.setRefSatelliteId(satId);
            }
            entity.setValue(BigDecimal.ZERO);
            entity.setType(dto.getType());
            return entity;
        }).collect(Collectors.toList());
        formationParamService.saveBatch(saveParamList);
        return CommonResponse.success();
    }


    @Operation(summary = "批量删除卫星相对参数")
    @PostMapping("/batchRemove")
    @SatPermission(apiDesc = "批量删除卫星相对参数")
    public CommonResponse<?> batchRemove(@Valid @RequestBody BatchSatelliteFormationParamDTO dto) {
        List<SatelliteFormationParamTypeEnum> paramTypeEnums = List.of(SatelliteFormationParamTypeEnum.RELATIVE_ARG_OF_LAT, SatelliteFormationParamTypeEnum.RELATIVE_RAAN);
        if (!paramTypeEnums.contains(dto.getType())) {
            return CommonResponse.error(dto.getType().getDesc() + " ： 不支持批量删除");
        }
        formationParamService.lambdaUpdate().eq(BSatelliteFormationParam::getType, dto.getType())
                .eq(BSatelliteFormationParam::getType, dto.getType())
                .eq(!dto.isBasic(), BSatelliteFormationParam::getSatelliteId, dto.getSatelliteId())
                .eq(dto.isBasic(), BSatelliteFormationParam::getRefSatelliteId, dto.getSatelliteId())
                .remove();
        return CommonResponse.success();
    }


    /**
     * 删除
     */
    @Operation(summary = "删除卫星相对参数", description = "根据 id 删除卫星相对参数")
    @PostMapping("/remove")
    @SatPermission(apiDesc = "删除卫星相对参数")
    public CommonResponse<?> remove(@RequestParam Long id) {
        formationParamService.removeById(id);
        return CommonResponse.success();
    }

    /**
     * 备选基准星卫星选择列表
     */
    @Operation(summary = "备选基准星卫星选择列表")
    @GetMapping("/satelliteList")
    @SatPermission(apiDesc = "备选基准星卫星选择列表")
    public CommonResponse<List<BSatellite>> satelliteList() {
        List<BSatellite> satelliteList = formationParamService.satelliteList();
        satelliteList.sort(Comparator.comparing(BSatellite::getLabelName));
        return CommonResponse.success(satelliteList);
    }


    /**
     * 根据 ID 查询
     */
    @Operation(summary = "根据ID查询", description = "根据 id 查询卫星相对参数详情")
    @GetMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询")
    public CommonResponse<BSatelliteFormationParam> getById(@RequestParam Long id) {
        BSatelliteFormationParam entity = formationParamService.getById(id);
        if (ObjectUtil.isNull(entity)) {
            return CommonResponse.error("记录不存在");
        }
        return CommonResponse.success(entity);
    }

    /**
     * 列表查询（不分页）
     */
    @Operation(summary = "列表查询", description = "查询卫星相对参数列表，不分页；Body 可选 satelliteId、refSatelliteId、type 作为条件过滤，不传则查全表")
    @PostMapping("/list")
    @SatPermission(apiDesc = "列表查询")
    public CommonResponse<List<BSatelliteFormationParam>> list(@RequestBody(required = false) @Valid QuerySatelliteFormationParamDTO query) {
        List<BSatelliteFormationParam> list = formationParamService.lambdaQuery()
                .eq(ObjectUtil.isNotNull(query.getSatelliteId()), BSatelliteFormationParam::getSatelliteId, query.getSatelliteId())
                .eq(ObjectUtil.isNotNull(query.getRefSatelliteId()), BSatelliteFormationParam::getRefSatelliteId, query.getRefSatelliteId())
                .eq(ObjectUtil.isNotNull(query.getType()), BSatelliteFormationParam::getType, query.getType())
                .list();
        list.forEach(item -> {
            if (ObjectUtil.isNotNull(item.getType().getJsonCls())) {
                item.setJsonData(JacksonUtil.parseObject(item.getValueJson(), item.getType().getJsonCls()));
            }
            item.setSatelliteName(CacheManager.getSatellite(item.getSatelliteId()).getCnName());
            if (ObjectUtil.isNotNull(item.getRefSatelliteId())) {
                item.setRefSatelliteName(CacheManager.getSatellite(item.getRefSatelliteId()).getCnName());
            }
        });
        if ((SatelliteFormationParamTypeEnum.RELATIVE_ARG_OF_LAT.equals(query.getType())
                || SatelliteFormationParamTypeEnum.RELATIVE_RAAN.equals(query.getType()))) {
            list.sort(Comparator.comparing(BSatelliteFormationParam::getSatelliteName).thenComparing(BSatelliteFormationParam::getRefSatelliteName));
        } else {
            list.sort(Comparator.comparing(BSatelliteFormationParam::getSatelliteName));
        }
        return CommonResponse.success(list);
    }

    @Operation(summary = "构型基础参数", description = "查询构型基础参数列表，不分页；Body 可选 startTime/endTime 按数据更新时间(updateTime)筛选卫星列表，不传则不过滤")
    @PostMapping("/formationParamList")
    @SatPermission(apiDesc = "构型基础参数")
    public CommonResponse<SatelliteFormationParamViewVO> formationParamList(@RequestBody(required = false) QueryFormationParamListDTO query) {
        QueryFormationParamListDTO condition = ObjectUtil.defaultIfNull(query, new QueryFormationParamListDTO());
        return CommonResponse.success(buildMockFormationParam(condition));
    }

    @Operation(summary = "最新的卫星轨道平根")
    @PostMapping("/lastMeanOrbit")
    @SatPermission(apiDesc = "lastMeanOrbit")
    public CommonResponse<BAlnesMeanOrbit> lastMeanOrbit(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getLastMeanOrbitId).eq(BSatellite::getId, satelliteDTO.getSatelliteId())
                .isNotNull(BSatellite::getLastMeanOrbitId).last(SatSystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isNotNull(satellite)) {
            BAlnesMeanOrbit meanOrbit = alnesMeanOrbitService.getById(satellite.getLastMeanOrbitId());
            meanOrbit.transOrbitJson();
            return CommonResponse.success(meanOrbit);

        }
        return CommonResponse.success();
    }


    /**
     * 构建构型基础参数模拟数据
     * <p>可选按数据更新时间筛选：updateTime 对应 b_alnes_mean_orbit.create_at（经 lastMeanOrbitId 关联），
     * 传入 startTime/endTime 后仅保留 updateTime 在范围内的卫星</p>
     */
    private SatelliteFormationParamViewVO buildMockFormationParam(QueryFormationParamListDTO query) {
        List<Long> satelliteIdList = formationParamService.satelliteList().stream().map(BSatellite::getId).toList();
        SatelliteFormationParamViewVO satelliteFormationParamViewVO = new SatelliteFormationParamViewVO();
        satelliteFormationParamViewVO.setSatelliteDetailList(new ArrayList<>());
        if (CollectionUtil.isEmpty(satelliteIdList)) {
            throw new InvalidParamException("未配置[备选基准星]");
        }
        BAlnesBasicSatelliteRecord basicSatelliteRecord = formationParamService.getBasicSatelliteRecord();
        Long basicSatelliteId = -1L;
        boolean hasBasicSatellite = ObjectUtil.isNotNull(basicSatelliteRecord);
        if (hasBasicSatellite) {
            basicSatelliteId = basicSatelliteRecord.getBasicSatelliteId();
        }
        List<BSatellite> satelliteList = satelliteService.lambdaQuery().in(BSatellite::getId, satelliteIdList)
                .select(BSatellite::getLastMeanOrbitId, BSatellite::getId, BSatellite::getCatalogNumber, BSatellite::getCnName, BSatellite::getExpInfo)
                .list();

        Map<Long, BigDecimal> argOfLatMap = formationParamService.lambdaQuery()
                .eq(BSatelliteFormationParam::getRefSatelliteId, basicSatelliteId)
                .in(BSatelliteFormationParam::getSatelliteId, satelliteIdList)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.RELATIVE_ARG_OF_LAT)
                .list().stream().collect(Collectors.toMap(BSatelliteFormationParam::getSatelliteId, BSatelliteFormationParam::getValue));

        Map<Long, BigDecimal> raanMap = formationParamService.lambdaQuery()
                .eq(BSatelliteFormationParam::getRefSatelliteId, basicSatelliteId)
                .in(BSatelliteFormationParam::getSatelliteId, satelliteIdList)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.RELATIVE_RAAN)
                .list().stream().collect(Collectors.toMap(BSatelliteFormationParam::getSatelliteId, BSatelliteFormationParam::getValue));


        Map<Long, String> basicParamMap = formationParamService.lambdaQuery()
                .in(BSatelliteFormationParam::getSatelliteId, satelliteIdList)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_BASIC_PARAM)
                .list().stream().collect(Collectors.toMap(BSatelliteFormationParam::getSatelliteId, BSatelliteFormationParam::getValueJson));


        Map<Long, BSatellite> satelliteMap = satelliteList.stream().collect(Collectors.toMap(BSatellite::getId, Function.identity()));

//        if (hasBasicSatellite) {
//            satelliteMap.get(basicSatelliteId).setLastMeanOrbitId(basicSatelliteRecord.getMeanOrbitId());
//        }



        List<Long> meanOrbitIdList = satelliteList.stream().map(BSatellite::getLastMeanOrbitId).toList();
        Map<Long, BAlnesMeanOrbit> meanOrbitMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(meanOrbitIdList)) {
            meanOrbitMap.putAll(alnesMeanOrbitService.lambdaQuery().in(BAlnesMeanOrbit::getId, meanOrbitIdList)
                    .ge(ObjectUtil.isNotNull(query.getStartTime()), BAlnesMeanOrbit::getCreateAt, query.getStartTime())
                    .le(ObjectUtil.isNotNull(query.getEndTime()), BAlnesMeanOrbit::getCreateAt, query.getEndTime())
                    .list().stream().collect(Collectors.toMap(BAlnesMeanOrbit::getSatelliteId, Function.identity())));
        }
        // 任一时间边界存在即开启按数据更新时间筛选
        boolean filterUpdateTime = ObjectUtil.isNotNull(query.getStartTime()) || ObjectUtil.isNotNull(query.getEndTime());
        BAlnesMeanOrbit emptyOrbit = new BAlnesMeanOrbit();
        if (hasBasicSatellite) {
            SatelliteFormationParamViewVO.BasicSatelliteVO basicSatellite = new SatelliteFormationParamViewVO.BasicSatelliteVO(satelliteMap.get(basicSatelliteId));
            BAlnesMeanOrbit alnesMeanOrbit =  alnesMeanOrbitService.getById(basicSatelliteRecord.getMeanOrbitId());
            basicSatellite.addMeanOrbit(alnesMeanOrbit);
            basicSatellite.addBasicRecord(basicSatelliteRecord);
            satelliteFormationParamViewVO.setBasicSatellite(basicSatellite);
        }

        satelliteIdList.forEach(satelliteId -> {
            BAlnesMeanOrbit meanOrbit = meanOrbitMap.get(satelliteId);
            if (ObjectUtil.isNull(meanOrbit)) {
                if (filterUpdateTime) {
                    // updateTime 不在 [startTime, endTime] 范围内（含无轨道数据），剔除
                    return;
                }
                meanOrbit = emptyOrbit;
            }
            SatelliteFormationParamViewVO.BasicSatelliteDetail detailSatellite = new SatelliteFormationParamViewVO.BasicSatelliteDetail(satelliteMap.get(satelliteId));
            detailSatellite.addMeanOrbit(meanOrbit);
            satelliteFormationParamViewVO.getSatelliteDetailList().add(detailSatellite);
            if (hasBasicSatellite) {
                detailSatellite.setRefArgOfLat(argOfLatMap.get(satelliteId));
                detailSatellite.setRefRaan(raanMap.get(satelliteId));
            }
            detailSatellite.addPlanConfig(basicParamMap.get(satelliteId));
        });
        satelliteFormationParamViewVO.getSatelliteDetailList().sort(Comparator.comparing(SatelliteFormationParamViewVO.BasicSatelliteDetail::getSatelliteName));
        return satelliteFormationParamViewVO;
    }
}
