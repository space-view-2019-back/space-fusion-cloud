package com.ht.cloud.telemetry.pkg;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.telemetry.param.ProtocolParam;
import com.ht.cloud.utils.ByteUtil;

import com.sf.core.utils.DateUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 北斗短报文提取
 */
@Getter
@Setter
@Slf4j
public class BdsTelemetryPackage extends BaseTelemetryPackage {

    private BPackage pkg;                   // 对应的遥测包
    private List<BParam> params;                // 遥测包对应的遥测参数

    public BdsTelemetryPackage(Long taskId, BSatellite satellite,
                               BPackage pkg, byte[] data) {
        super.taskId = taskId;
        super.satellite = satellite;
        super.insertTime = DateUtil.toTimestamp(LocalDateTime.now());
        this.pkg = pkg;
        this.params = CacheManager.getPkgBParams(pkg.getId());
        super.delayFlag = DelayFlagEnum.REALTIME;
        super.canFlag = false;
        super.data = data;
    }

    public BPackageData unpack() {
        /* 判断遥测包内是否存在遥测参数 */
        List<BParam> bParams = this.getParams();
        if (CollectionUtil.isEmpty(bParams)) {
            log.error("{},无此类型包（{}）参数", this.satellite.getCnName(), this.pkg.getPkgCode());
            return null;
        }
        extractSatelliteTime();
        /*  包数据组装 */
        BPackageData pkgData = new BPackageData(
                this.data,
                this.satelliteTime, this.insertTime,
                this.valid, this.pkg.getId(),
                TelemetryTypeEnum.BDS_REALTIME);
        pkgData.setBPackage(this.pkg);
        /* 遥测包各参数解析 */
        pkgData.setParamDataList(unpackParams(params));
        return pkgData;
    }

    /**
     * 遥测帧拆参
     *
     * @param params 需要解析的遥测参数
     */
    private List<BParamData> unpackParams(List<BParam> params) {
        List<BParamData> paramDataList = new ArrayList<>(params.size());
        for (BParam param : params) {
            Long paramId = param.getId();
            ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(paramId);
            try {
                /* 开始解析参数 */
                BParamData paramData = protocolParam.unpack(
                        super.taskId,
                        this.delayFlag,
                        this.data,
                        this.satelliteTime, this.insertTime);
                if (paramData != null) {
                    paramDataList.add(paramData);
                }
            } catch (Exception e) {
                log.error("{}参数{}解析异常", this.satellite.getCnName(), param.getParaCode());
                e.printStackTrace();
            }
        }
        return paramDataList;
    }

    /**
     * 从固定遥测包提取星时
     */
    private void extractSatelliteTime() {
        /* 获取星时配置 */
        Long satelliteId = satellite.getId();
        BSatellite.RegularFrameParseConfig frameParseConfig = satellite.getRegularFrameParseConfig();
        /* 计算当前星时 */
        BParam secondsParam = CacheManager.getBParam(satelliteId, "BDS001");
        int seconds = ByteUtil.toInt(ByteUtil.subByLength(this.data, secondsParam.getParaOffset(), secondsParam.getParaLen()));
        this.satelliteTime  = new Timestamp(frameParseConfig.getSatelliteTimeBaseTime().getTime() + seconds * 1000L);
    }

}
