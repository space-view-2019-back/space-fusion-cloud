package com.ht.cloud.controller;


import cesiumlanguagewriter.CesiumOutputStream;
import cesiumlanguagewriter.CesiumStreamWriter;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.czml.writers.billboard.SatelliteBillboardInfoProvider;
import com.ht.cloud.czml.writers.label.SatelliteLabelInfoProvider;
import com.ht.cloud.czml.writers.packet.DocumentPacketInfoProvider;
import com.ht.cloud.czml.writers.packet.DocumentPacketWriter;
import com.ht.cloud.czml.writers.packet.SatellitePacketWriter;
import com.ht.cloud.czml.writers.path.TlePathInfoProvider;
import com.ht.cloud.czml.writers.position.TlePositionProvider;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.awt.*;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;


/**
 * 运管大盘CZML
 */
@Tag(name = "cesiumController", description = "Cesium三维可视化相关的接口，用于生成CZML格式的卫星轨道数据")
@SatPermission(apiDesc = "运管大盘CZML", satellite = true)
@Slf4j
@RestController
@RequestMapping("/cesium")
public class CesiumController {

    /**
     * 根据卫星id生成CZML
     */
    @Operation(summary = "生成CZML数据", description = "根据卫星ID生成CZML格式的数据，用于Cesium三维可视化展示")
    @SatPermission(apiDesc = "根据卫星id生成CZML", satellite = true)
    @PostMapping(value = "/getCzmlByCondition")
    public CommonResponse<String> getCzmlByCondition(@RequestBody @Valid QueryAnySatelliteDTO satelliteDTO) {
        LoginUserAuthSatellite authedSatelliteIds = SatStpUtil.authedSatelliteIds(satelliteDTO);

        // 获取所有拥有两行编号的卫星
        List<BSatellite> satellites = CacheManager.satelliteIdToBSatelliteCache
                .values()
                .stream()
                .filter(e -> (!authedSatelliteIds.isCommonUser() || authedSatelliteIds.getSatelliteIds().contains(e.getId()))
                        && StrUtil.isNotEmpty(e.getCatalogNumber()) && e.getStatus())
                .toList();

        // generate values for the next 24 hours
        final int predictionPeriodHours = 24;
        LocalDateTime startTime = LocalDateTime.now();

        // 获取当前时间传入卫星最近的两行数
        List<BTle> tles = satellites.stream()
                .map(satellite -> CacheManager.getClosestTle(satellite.getId(), startTime))
                .filter(Objects::nonNull)
                .toList();

        /* 获得CZML文件 */
        // read file into stream, try-with-resources
        StringWriter stringWriter = new StringWriter();
        CesiumOutputStream cesiumOutputStream = new CesiumOutputStream(stringWriter);
        cesiumOutputStream.setPrettyFormatting(true);
        // writeEndSequence writes a '['
        cesiumOutputStream.writeStartSequence();
        CesiumStreamWriter cesiumStreamWriter = new CesiumStreamWriter();

        // WRITE REQUIRED CZML DOCUMENT PACKET
        DocumentPacketWriter documentPacketWriter = new DocumentPacketWriter();
        documentPacketWriter.setPacketInfoProvider(new DocumentPacketInfoProvider());
        documentPacketWriter.writePacket(cesiumStreamWriter, cesiumOutputStream);

        for (BTle tle : tles) {
            String packetId = tle.getName();// 描述
            String name = tle.getName();// 卫星名称

            // CONFIGURE AND WRITE SATELLITE PACKET
            // Configure Label Writer
            SatelliteLabelInfoProvider satelliteLabelInfoProvider = new SatelliteLabelInfoProvider();
            satelliteLabelInfoProvider.setTextProperty(name);

            // Configure Billboard Writer
            SatelliteBillboardInfoProvider satelliteBillboardInfoProvider = new SatelliteBillboardInfoProvider();

            // Configure Position Writer
            TlePositionProvider tlePositionProvider = new TlePositionProvider();
            tlePositionProvider.setTle(tle);
            tlePositionProvider.setStartTime(startTime);
            tlePositionProvider.setPredictionPeriodHours(predictionPeriodHours);
            tlePositionProvider.setTimeStep(500);

            // Configure Path Writer
            TlePathInfoProvider tlePathInfoProvider = new TlePathInfoProvider();
            tlePathInfoProvider.setTle(tle);
            tlePathInfoProvider.setStartTime(startTime);
            tlePathInfoProvider.setPredictionPeriodHours(predictionPeriodHours);
            tlePathInfoProvider.setWidthProperty(1.2);// 设置卫星轨道宽度
            tlePathInfoProvider.setResolutionProperty(120.0);
            tlePathInfoProvider.setColorProperty(Color.MAGENTA);// 设置卫星轨道颜色
            tlePathInfoProvider.setShowProperty(true);

            // Write Satellite Packet
            SatellitePacketWriter satellitePacketWriter = new SatellitePacketWriter();
            satellitePacketWriter.setId(packetId);
            satellitePacketWriter.setLabelInfoProvider(satelliteLabelInfoProvider);
            satellitePacketWriter.setBillboardInfoProvider(satelliteBillboardInfoProvider);
            satellitePacketWriter.setTlePositionProvider(tlePositionProvider);
            satellitePacketWriter.setTlePathInfoProvider(tlePathInfoProvider);
            satellitePacketWriter.writePacket(cesiumStreamWriter, cesiumOutputStream);
        }
        cesiumOutputStream.writeEndSequence();
        return CommonResponse.success(stringWriter.toString());
    }
}
