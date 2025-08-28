package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.image.QueryParamImageDto;
import com.ht.cloud.model.entity.BParamImage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.service.IBParamImageService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;


/**
 * 参数成像接口
 */
@Slf4j
@RestController
@RequestMapping("paramImage")
public class ParamImageController {


    @Autowired
    private IBParamImageService paramImageService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    /**
     * 获取图片列表数据。
     * <p>
     * 根据查询条件（卫星ID、时间范围等）从数据库中查询符合条件的图片数据，并根据需要进行去重和排序。
     * 如果不需要去重，则返回所有符合条件的图片数据；如果需要去重，则按图片ID分组并只返回每组最新的图片。
     *
     * @param imageDto 查询参数对象，包含卫星ID、时间范围、是否唯一等查询条件。
     * @return CommonResponse<?> 返回查询结果，成功时返回图片列表，失败时返回错误信息。
     */
    @PostMapping("/list")
    public CommonResponse<?> list(@RequestBody @Valid QueryParamImageDto imageDto) {
        List<BParamImage> paramImageList = paramImageService.lambdaQuery().eq(BParamImage::getSatelliteId, imageDto.getSatelliteId())
                .between(BParamImage::getStartTime, imageDto.getStartTime(), imageDto.getEndTime()).orderByDesc(BParamImage::getStartTime)
                .eq(BParamImage::isComplete, Boolean.TRUE)
                .list();
        if (CollectionUtil.isEmpty(paramImageList)) {
            return CommonResponse.success();
        }
        if (!imageDto.isUnique()) {
            setImageInfo(paramImageList);
            return CommonResponse.success(paramImageList);
        }
        List<BParamImage> retParamImageList = new ArrayList<>();
        Map<Integer, List<BParamImage>> imageGroupMap = paramImageList.stream().collect(Collectors.groupingBy(BParamImage::getImageId));
        imageGroupMap.forEach((imageId, curImageList) -> {
            Collections.sort(curImageList, Comparator.comparing(BParamImage::getCreateTime).reversed());
            retParamImageList.add(curImageList.get(0));
        });
        Collections.sort(retParamImageList, Comparator.comparing(BParamImage::getImageTime).reversed());
        setImageInfo(retParamImageList);
        return CommonResponse.success(retParamImageList);
    }

    private void setImageInfo(List<BParamImage> paramImageList) {
        Set<Long> sateIdSet = paramImageList.stream().map(BParamImage::getSatelliteId).collect(Collectors.toSet());
        Set<Long> planIdSet = paramImageList.stream().map(BParamImage::getTelemetryPlanId).collect(Collectors.toSet());

        Map<Long, String> sateNameMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).in(BSatellite::getId, sateIdSet).list().stream()
                .collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));

        Map<Long, String> planCodeMap = telemetryPlanService.lambdaQuery().select(BTelemetryPlan::getId, BTelemetryPlan::getCode).in(BTelemetryPlan::getId, planIdSet).list().stream()
                .collect(Collectors.toMap(BTelemetryPlan::getId, BTelemetryPlan::getCode));
        paramImageList.forEach(item -> {
            item.setSateName(sateNameMap.getOrDefault(item.getSatelliteId(), "未知"));
            item.setPlanCode(planCodeMap.getOrDefault(item.getTelemetryPlanId(), "未知"));
        });
    }

    /**
     * 卫星列表
     *
     * @return
     */
    @GetMapping("/satelliteList")
    public CommonResponse<?> satelliteList() {
        return CommonResponse.success(satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName)
                .like(BSatellite::getFrameParseConfig, "imagePackageFlag").orderByAsc(BSatellite::getCnName).list());
    }

}