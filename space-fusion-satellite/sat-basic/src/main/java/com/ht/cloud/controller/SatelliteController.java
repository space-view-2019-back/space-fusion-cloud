package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryMenuSatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteListDTO;
import com.ht.cloud.model.dto.satellite.SaveSatelliteVo;
import com.ht.cloud.model.entity.BConstellation;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.SatelliteTaskStageEnum;
import com.ht.cloud.model.vo.SatelliteScreenVo;
import com.ht.cloud.model.vo.SatelliteTotalVo;
import com.ht.cloud.model.vo.satellite.ShowSatelliteVo;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ht.cloud.model.entity.RSatelliteStation;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 卫星接口
 */
@Tag(name = "satelliteController", description = "卫星相关的接口，包括卫星信息查询、更新、状态管理等功能")
@Slf4j
@RestController
@SatPermission(satellite = true, apiDesc = "卫星接口")
@RequestMapping("/satellite")
public class SatelliteController {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBConstellationService constellationService;
    //
    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IRSatelliteStationService satelliteStationService;

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 更新卫星信息
     */
    @Operation(summary = "更新卫星信息", description = "更新卫星信息")
    @PostMapping(value = "/updateSatellite")
    @SatPermission(apiDesc = "更新卫星信息")
    public CommonResponse<String> updateSatellite(@Valid @RequestBody SaveSatelliteVo vo) {
        BSatellite satellite = satelliteService.getById(vo.getId());
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("Id 错误");
        }
        if (SatelliteTaskStageEnum.DEORBITED.equals(vo.getTaskStage())) {
            if (ObjectUtil.isNull(vo.getDeorbitedTime())) {
                return CommonResponse.error("离轨时间不能为空");
            }

        }
        vo.transExp();
        vo.setChiefDesigner(JacksonUtil.toJsonString(vo.getChiefDesignerList()));
        satelliteService.updateSatellite(vo);
        satelliteStationService.lambdaUpdate().eq(RSatelliteStation::getSatelliteId, vo.getId()).remove();
        if (CollectionUtil.isNotEmpty(vo.getStationIdList())) {
            satelliteStationService.saveBatch(vo.getStationIdList().stream().map(item -> {
                RSatelliteStation satelliteStation = new RSatelliteStation();
                satelliteStation.setSatelliteId(vo.getId());
                satelliteStation.setStationId(item);
                satelliteStation.setStatus(Boolean.TRUE);
                return satelliteStation;
            }).collect(Collectors.toList()));
        }
        return CommonResponse.success();
    }

    /**
     * 卫星列表
     */
    @Operation(summary = "卫星列表", description = "查询卫星列表")
    @PostMapping(value = "/list")
    @SatPermission(apiDesc = "卫星列表")
    public CommonResponse<List<ShowSatelliteVo>> list(@RequestBody QuerySatelliteListDTO condition) {
        List<ShowSatelliteVo> showSatelliteVos = satelliteService.getList(condition.getConstellationId(), condition.getCnName());
        if (CollectionUtil.isNotEmpty(showSatelliteVos)) {
            List<Long> satIds = showSatelliteVos.stream().map(ShowSatelliteVo::getId).collect(Collectors.toList());

            Map<Long, List<RSatelliteStation>> satStaGroupMap = satelliteStationService.lambdaQuery().select(RSatelliteStation::getSatelliteId, RSatelliteStation::getStationId).in(RSatelliteStation::getSatelliteId, satIds)
                    .eq(RSatelliteStation::getStatus, Boolean.TRUE).list().stream().collect(Collectors.groupingBy(RSatelliteStation::getSatelliteId));
            showSatelliteVos.forEach(satellite -> {
                satellite.setStationIdList(satStaGroupMap.getOrDefault(satellite.getId(), new ArrayList<>()).stream().map(RSatelliteStation::getStationId).collect(Collectors.toList()));
                satellite.setStationCount(satellite.getStationIdList().size());
                satellite.transExp();
                if (StrUtil.isNotBlank(satellite.getChiefDesigner())) {
                    satellite.setChiefDesignerList(JacksonUtil.jsonToList(satellite.getChiefDesigner(), Long.class));
                }
            });
        }
        return CommonResponse.success(showSatelliteVos);
    }

    /**
     * 更新卫星头像
     */
    @Operation(summary = "更新卫星头像", description = "更新卫星头像")
    @PostMapping("/updateAvatar")
    @SatPermission(apiDesc = "更新卫星头像")
    public CommonResponse<String> updateAvatar(@RequestParam Long satelliteId, @RequestParam MultipartFile file) {
        BSatellite satellite = satelliteService.getById(satelliteId);
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.errorID();
        }
        /* 文件写入  */
        if (ObjectUtil.isNotNull(file)) {
            File tempFile = new File(ServiceUtil.instance.getTempPath()
                    + File.separator + satellite.getEnName() + IdUtil.getSnowflake().nextIdStr() + file.getOriginalFilename());
            try {
                file.transferTo(tempFile);
                log.info("接收成功", file.getOriginalFilename(), tempFile.getPath());
                String bucketFilePath = "space-fusion-satellite/sat-image/" + tempFile.getName();
                String downloadUrl = HWOBSUtil.multipartUpload("qx-common-assets", bucketFilePath, tempFile);
                tempFile.deleteOnExit();
                satelliteService.lambdaUpdate().set(BSatellite::getAvatar, downloadUrl).eq(BSatellite::getId, satelliteId).update();
                return CommonResponse.success(downloadUrl);
            } catch (Exception e) {
                log.error("报告上传失败！", e);
            }
        }
        return CommonResponse.error("上传失败");
    }

    /**
     * 启用/禁用卫星
     */
    @Operation(summary = "启用/禁用卫星", description = "启用/禁用卫星")
    @PostMapping(value = "/toggleSatelliteStatus")
    @SatPermission(apiDesc = "启用/禁用卫星")
    public CommonResponse<?> toggleSatelliteStatus(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        BSatellite satellite = satelliteService.getById(satelliteDTO.getSatelliteId());
        Boolean status = satellite.getStatus();
        satelliteService.lambdaUpdate().set(BSatellite::getStatus, !status).eq(BSatellite::getId, satellite.getId()).update();
        return CommonResponse.success();
    }

    /**
     * 获取卫星指令发送虚拟信道识别字
     */
    @Operation(summary = "获取卫星指令发送虚拟信道识别字", description = "获取卫星指令发送虚拟信道识别字")
    @PostMapping("/getInstructionVirtualChannel")
    @SatPermission(apiDesc = "获取卫星指令发送虚拟信道识别字")
    public CommonResponse<Map<String, String>> getInstructionVirtualChannel(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        BSatellite satellite = this.satelliteService.getById(satelliteDTO.getSatelliteId());
        String instructionVirtualChannel = satellite.getInstructionVirtualChannel();
        return CommonResponse.success(JacksonUtil.jsonToMap(instructionVirtualChannel, String.class, String.class));
    }

    /**
     * 卫星授权分组信息
     */
    @Operation(summary = "卫星授权分组信息", description = "查询卫星授权分组信息")
    @SatPermission(apiDesc = "卫星授权分组信息")
    @PostMapping(value = "/queryAuthedSatellite")
    public CommonResponse<Map<String, List<BSatellite>>> queryAuthedSatellite(@RequestBody @Valid QueryMenuSatelliteDTO menuSatelliteDTO) {
        LoginUserAuthSatellite loginUserAuthSatellite = SatStpUtil.authedSatelliteIds(menuSatelliteDTO);
        if (Integer.valueOf(9).equals(menuSatelliteDTO.getType())) {
            Map<Long, Object> ctlParamCfgMap = JacksonUtil.jsonToMap(customDictService.getValue(SatCustomDictGlobalConstant.ALNES_ORBIT_CTL_CFG), Long.class, Object.class);
            loginUserAuthSatellite.getSatelliteIds().removeIf(satelliteId -> !ctlParamCfgMap.containsKey(satelliteId));
        }
        return CommonResponse.success(satelliteService.queryAuthedSatellite(loginUserAuthSatellite.getSatelliteIds(), menuSatelliteDTO.isManage()));
    }

    /**
     * 卫星上行锁定状态
     */
    @Operation(summary = "卫星上行锁定状态", description = "查询卫星上行锁定状态")
    @SatPermission(apiDesc = "卫星上行锁定状态")
    @GetMapping(value = "/lockStatus")
    public CommonResponse<Boolean> lockStatus(@RequestBody QuerySatelliteDTO satelliteDTO) {
        String redisKey = String.format(SatRedisGlobalConstant.STRING_SMC_SATELLITE_UP_STATUS, satelliteDTO.getSatelliteId());
        return CommonResponse.success(ObjectUtil.isEmpty(redisService.get(redisKey)));
    }

    /**
     * 卫星统计
     */
    @Operation(summary = "卫星统计", description = "查询卫星统计信息")
    @SatPermission(apiDesc = "卫星统计")
    @GetMapping(value = "/totalInfo")
    public CommonResponse<SatelliteTotalVo> totalInfo() {
        List<BSatellite> satelliteList = satelliteService.lambdaQuery()
                .select(BSatellite::getId, BSatellite::getStatus, BSatellite::getConstellationId, BSatellite::getCnName, BSatellite::getLabelName, BSatellite::getLaunchTime, BSatellite::getAvatar, BSatellite::getRetireTime)
                .eq(BSatellite::getManage, Boolean.TRUE)
                .isNotNull(BSatellite::getLaunchTime).list();
        Map<Long, BConstellation> conMap = constellationService.lambdaQuery().in(BConstellation::getId, satelliteList.stream().map(BSatellite::getConstellationId).collect(Collectors.toSet())).list().stream().collect(Collectors.toMap(item -> item.getId(), e -> e));
        List<BSatellite> runSatelliteList = satelliteList.stream()
                .filter(BSatellite::getStatus).toList();
        AtomicLong runTime = new AtomicLong(0),
                totalTime = new AtomicLong(0);
        LocalDateTime now = LocalDateTime.now();
        satelliteList.forEach(satellite -> {
            satellite.setConstellation(conMap.get(satellite.getConstellationId()).getConstellationName());
            if (!satellite.getStatus() && ObjectUtil.isNotEmpty(satellite.getRetireTime())) {
                totalTime.getAndAdd(LocalDateTimeUtil.between(satellite.getLaunchTime(), satellite.getRetireTime(), ChronoUnit.MINUTES));
            } else {
                totalTime.getAndAdd(LocalDateTimeUtil.between(satellite.getLaunchTime(), now, ChronoUnit.MINUTES));
                runTime.getAndAdd(LocalDateTimeUtil.between(satellite.getLaunchTime(), now, ChronoUnit.MINUTES));
            }
        });
        return CommonResponse.success(SatelliteTotalVo.builder()
                .satelliteList(runSatelliteList.stream().filter(item -> StrUtil.isNotEmpty(item.getAvatar())).map(SatelliteScreenVo::tranEty).collect(Collectors.toList()))
                .runCount(runSatelliteList.size())
                .runTime(runTime.get())
                .totalTime(totalTime.get())
                .totalCount(satelliteList.size()).build());
    }

    /**
     * 获取历史在管卫星
     */
    @Operation(summary = "获取历史在管卫星", description = "获取历史在管卫星（包含退役卫星）")
    @PostMapping(value = "/historyMap")
    @SatPermission(apiDesc = "获取历史在管卫星", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Map<Long, String>> historyMap() {
        return CommonResponse.success(satelliteService.getSatelliteMap());
    }

    /**
     * 同批次卫星ID
     */
    @Operation(summary = "同批次卫星ID", description = "查询同批次卫星ID")
    @SatPermission(apiDesc = "同批次卫星ID")
    @PostMapping(value = "/batchSatelliteIds")
    public CommonResponse<List<Long>> batchSatelliteIds(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        BSatellite satellite = satelliteService.getSatellite(satelliteDTO.getSatelliteId());
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.success(Collections.emptyList());
        }
        return CommonResponse.success(satelliteService.lambdaQuery()
                .select(BSatellite::getId)
                .eq(BSatellite::getLaunchTime, satellite.getLaunchTime()).list().stream().map(BSatellite::getId).toList());
    }

}
