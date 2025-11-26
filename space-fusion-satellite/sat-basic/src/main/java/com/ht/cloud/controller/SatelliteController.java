package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteListDTO;
import com.ht.cloud.model.dto.satellite.SaveSatelliteVo;
import com.ht.cloud.model.entity.BSatellite;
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
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ht.cloud.model.entity.RSatelliteStation;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 卫星接口
 */
@Slf4j
@RestController
@SatPermission(satellite = true, apiDesc = "卫星接口")
@RequestMapping("/satellite")
public class SatelliteController {

    @Autowired
    private IRedisService redisService;
    //
//    @Autowired
//    private IBConstellationService constellationService;
//
    @Autowired
    private IBSatelliteService satelliteService;


    //
//    @Autowired
//    private IBTelemetryPlanService telemetryPlanService;
//
//    @Autowired
//    private IBParamService paramService;
//
//    @Autowired
//    private IBPackageService packageService;
//
    @Autowired
    private IRSatelliteStationService satelliteStationService;


    /**
     * 更新卫星信息
     */
    @PostMapping(value = "/updateSatellite")
    @SatPermission(satellite = true, apiDesc = "更新卫星信息")
    public CommonResponse updateSatellite(@Valid @RequestBody SaveSatelliteVo vo) {
        BSatellite satellite = satelliteService.getById(vo.getId());
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("Id 错误");
        }
        vo.transExp();
        vo.setChiefDesigner(StrUtil.join(StrUtil.COMMA, vo.getChiefDesignerList()));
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
    @PostMapping(value = "/list")
    @SatPermission(satellite = true, apiDesc = "卫星列表")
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
            });
        }
        return CommonResponse.success(showSatelliteVos);
    }

    /**
     * 更新卫星头像
     */
    @PostMapping("/updateAvatar")
    @SatPermission(satellite = true, apiDesc = "更新卫星头像")
    public CommonResponse<String> updateAvatar(@RequestParam Long satelliteId, MultipartFile file) {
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
                String bucketFilePath = "sat-manager/sat-avatar/" + tempFile.getName();
                HWOBSUtil.OBSResult res = HWOBSUtil.multipartUpload("common-assets", bucketFilePath, tempFile);
                String downloadUrl = res.getObjectUrl();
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
    @PostMapping(value = "/toggleSatelliteStatus")
    @SatPermission(satellite = true, apiDesc = "启用/禁用卫星")
    public CommonResponse<?> toggleSatelliteStatus(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        BSatellite satellite = satelliteService.getById(satelliteDTO.getSatelliteId());
        Boolean status = satellite.getStatus();
        satelliteService.lambdaUpdate().set(BSatellite::getStatus, !status).eq(BSatellite::getId, satellite.getId()).update();
        return CommonResponse.success();
    }

    /**
     * 获取卫星指令发送虚拟信道识别字
     */
    @PostMapping("/getInstructionVirtualChannel")
    @SatPermission(satellite = true, apiDesc = "获取卫星指令发送虚拟信道识别字")
    public CommonResponse<Map<String, String>> getInstructionVirtualChannel(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        BSatellite satellite = this.satelliteService.getById(satelliteDTO.getSatelliteId());
        String instructionVirtualChannel = satellite.getInstructionVirtualChannel();
        return CommonResponse.success(JacksonUtil.jsonToMap(instructionVirtualChannel, String.class, String.class));
    }

    /**
     * 卫星授权分组信息
     */
    @SatPermission(apiDesc = "卫星授权分组信息")
    @GetMapping(value = "/queryAuthedSatellite")
    public CommonResponse<Map<String, List<BSatellite>>> queryAuthedSatellite() {
        return CommonResponse.success(satelliteService.authMap(Boolean.FALSE, new ArrayList<>()));
    }

    /**
     * 卫星上行锁定状态
     */
    @SatPermission(apiDesc = "卫星上行锁定状态")
    @GetMapping(value = "/lockStatus")
    public CommonResponse<Boolean> lockStatus(@RequestBody QuerySatelliteDTO satelliteDTO) {
        String redisKey = String.format(RedisGlobalConstant.STRING_SMC_SATELLITE_UP_STATUS, satelliteDTO.getSatelliteId());
        return CommonResponse.success(ObjectUtil.isEmpty(redisService.get(redisKey)));
    }

    /**
     * 卫星统计
     */
    @SatPermission(apiDesc = "卫星统计")
    @GetMapping(value = "/totalInfo")
    public CommonResponse<SatelliteTotalVo> totalInfo(@RequestParam Long menuId) {
        LoginUserAuthSatellite authSatellite = SatStpUtil.authedSatelliteIds(menuId, null);
        List<BSatellite> satelliteList = satelliteService.lambdaQuery()
                .select(BSatellite::getId, BSatellite::getStatus, BSatellite::getConstellationId, BSatellite::getCnName, BSatellite::getLabelName, BSatellite::getLaunchTime, BSatellite::getAvatar, BSatellite::getRetireTime)
                .in(authSatellite.isCommonUser(), BSatellite::getId, authSatellite.getSatelliteIds()).list();

        List<BSatellite> runSatelliteList = satelliteList.stream().filter(item -> item.getStatus()).collect(Collectors.toList());

        AtomicLong runTime = new AtomicLong(0),
                totalTime = new AtomicLong(0);
        LocalDateTime now = LocalDateTime.now();

        satelliteList.forEach(satellite -> {
            if (!satellite.getStatus() && ObjectUtil.isNotEmpty(satellite.getRetireTime())) {
                totalTime.getAndAdd(LocalDateTimeUtil.between(satellite.getLaunchTime(), satellite.getRetireTime(), ChronoUnit.MINUTES));
            } else {
                totalTime.getAndAdd(LocalDateTimeUtil.between(satellite.getLaunchTime(), now, ChronoUnit.MINUTES));
                runTime.getAndAdd(LocalDateTimeUtil.between(satellite.getLaunchTime(), now, ChronoUnit.MINUTES));
            }
        });
        return CommonResponse.success(SatelliteTotalVo.builder()
                .satelliteList(runSatelliteList.stream().filter(item -> StrUtil.isNotEmpty(item.getAvatar())).map(item -> SatelliteScreenVo.tranEty(item)).collect(Collectors.toList()))
                .runCount(runSatelliteList.size())
                .runTime(runTime.get())
                .totalTime(totalTime.get())
                .totalCount(satelliteList.size()).build());
    }

}
