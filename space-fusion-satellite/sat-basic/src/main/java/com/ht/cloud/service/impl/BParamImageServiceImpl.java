package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BParamImageMapper;
import com.ht.cloud.model.dto.image.QueryParamImageDto;
import com.ht.cloud.model.entity.BParamImage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.service.IBParamImageService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-06-06
 */
@Service
public class BParamImageServiceImpl extends ServiceImpl<BParamImageMapper, BParamImage> implements IBParamImageService {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Override
    public Page<BParamImage> listPage(QueryParamImageDto imageDto) {
        Page<BParamImage> page = page(imageDto, new LambdaQueryWrapper<BParamImage>()
                .in(CollectionUtil.isNotEmpty(imageDto.getSatelliteIds()), BParamImage::getSatelliteId, imageDto.getSatelliteIds())
                .eq(ObjectUtil.isNotNull(imageDto.getImageId()), BParamImage::getImageId, imageDto.getImageId())
                .ge(ObjectUtil.isNotNull(imageDto.getStartTime()), BParamImage::getCreateTime, imageDto.getStartTime())
                .le(ObjectUtil.isNotNull(imageDto.getEndTime()), BParamImage::getCreateTime, imageDto.getEndTime())
                .eq(ObjectUtil.isNotNull(imageDto.getComplete()), BParamImage::isComplete, imageDto.getComplete())
                .orderByDesc(BParamImage::getStartTime));
        if (CollectionUtil.isNotEmpty(page.getRecords())) {
            setImageInfo(page.getRecords());
        }
        return page;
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
}
