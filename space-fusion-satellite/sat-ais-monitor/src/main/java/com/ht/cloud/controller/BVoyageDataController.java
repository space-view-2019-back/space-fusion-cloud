package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.ship.QueryAisTrack;
import com.ht.cloud.model.dto.ship.QueryShipAreaDto;
import com.ht.cloud.model.entity.BVoyageData;
import com.ht.cloud.model.entity.BVoyagePointData;
import com.ht.cloud.model.vo.GeoJsonVo;
import com.ht.cloud.model.vo.ship.AisTrackVo;
import com.ht.cloud.model.vo.ship.ShipInfoVo;
import com.ht.cloud.model.vo.ship.ShipPointVo;
import com.ht.cloud.service.IBVoyageDataService;
import com.ht.cloud.service.IBVoyageGpsDataService;
import com.ht.cloud.service.IBVoyagePointDataService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@RestController
@RequestMapping("/voyageData")
public class BVoyageDataController {

    @Autowired
    private IBVoyageDataService voyageDataService;

    @Autowired
    private IBVoyagePointDataService voyagePointDataService;

    @Autowired
    private IBVoyageGpsDataService voyageGpsDataService;

    /**
     * 检索船只信息
     *
     * @param item
     * @return
     */
    @PostMapping("queryShip")
    public CommonResponse<List<ShipInfoVo>> queryShip(@RequestParam(value = "item", required = false) String item) {
        return CommonResponse.success(voyageDataService.queryShip(item));
    }

    /**
     * 船只总计
     *
     * @return
     */
    @GetMapping("pointTotal")
    public CommonResponse<?> pointTotal() {
        return CommonResponse.success(voyageDataService.count());
    }

    /**
     * 区域船只
     *
     * @param areaShipDto
     * @return
     */

    @PostMapping("queryArea")
    public CommonResponse<List<ShipPointVo>> queryArea(@RequestBody @Valid QueryShipAreaDto areaShipDto) {
        if (StrUtil.isNotBlank(areaShipDto.getGeom())) {
            GeoJsonVo geoJson = JacksonUtil.parseObject(areaShipDto.getGeom(), GeoJsonVo.class);
            if (ObjectUtil.isNull(geoJson)
                    || null == geoJson.getCoordinates()) {
                return CommonResponse.error("geom 错误！");
            }
        }
        return CommonResponse.success(voyageDataService.queryArea(areaShipDto));
    }


    /**
     * 船只信息
     *
     * @param mmsi
     * @return
     */
    @PostMapping("shipInfo")
    public CommonResponse<BVoyageData> shipInfo(@RequestParam(value = "mmsi", required = false) String mmsi) {
        BVoyageData voyageData = voyageDataService.lambdaQuery().eq(BVoyageData::getMmsi, mmsi).one();
        if (ObjectUtil.isNull(voyageData)) {
            return CommonResponse.error("未匹配到船只");
        }
        BVoyagePointData voyagePointData = voyagePointDataService.lambdaQuery().eq(BVoyagePointData::getMmsi, mmsi).one();
        if (ObjectUtil.isNotNull(voyagePointData)) {
            voyageData.setTimestamp(voyagePointData.getUpdateTime());
        }
        return CommonResponse.success(voyageData);
    }

    /**
     * 单船轨迹查询
     *
     * @param query
     * @return
     */
    @PostMapping("/searchTrack")
    public CommonResponse<List<AisTrackVo>> searchTrack(@Valid @RequestBody QueryAisTrack query) {
        return CommonResponse.success(voyageGpsDataService.searchTrack(query));
    }


    /**
     * 每日统计
     *
     * @param queryDto
     * @return
     */
    @PostMapping("/dayTotal")
    public CommonResponse<List<ShipPointVo>> dayTotal(@RequestBody @Valid QueryDayTotalDto queryDto) {
        return CommonResponse.success(voyageGpsDataService.dayTotal(queryDto));
    }


}
