package com.ht.cloud.telemetry.frame;



import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.telemetry.pkg.BdsTelemetryPackage;
import com.ht.cloud.utils.ByteUtil;

import com.ht.cloud.utils.ByteXorUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.TimerUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;

/**
 * 北斗短报文处理
 */
@Slf4j
@Getter
@Setter
public class BdsTelemetryFrame extends BaseTelemetryFrame {
    /* 遥测帧内容 */
    private byte[] fixedPackageData;                                // 固定数据域
    private byte[] checksum;                                        // 差错控制域
    private byte[] checkData;                                        // 控制域计算数据

    private Integer firstPackageHeaderPointerIndex;

    public BdsTelemetryFrame(BSatellite satellite, TelemetryParseConfig parseConfig, byte[] frame) {
        super(satellite, parseConfig, frame);
    }

    @Override
    public FrameUnpackResult unpack() throws Exception {
        this.taskId = IdUtil.getSnowflakeNextId();
        this.extract();
        /* 数据解密及校验 */
        this.valid = this.decryptAndVerify();
        if (!this.valid) {
            // 校验不通过，抛弃
            log.error("CRC校验失败");
            return null;
        }
        /* 遥测包解析 */
        TimerUtil.begin("BDS遥测包解析");
        BPackageData packageData = this.unzipFrame().unpack();
        if(ObjectUtil.isNull(packageData)){
            return null;
        }

        setSatelliteTime(packageData.getSatelliteTime());
        TimerUtil.finish("BDS遥测包解析");
        log.info("BDS星上时间 {}", DateUtil.formatAccurately(satelliteTime));
        /* 生产BFrameData */
        return new FrameUnpackResult(super.makeBFrameData(), Arrays.asList(packageData));
    }

    @Override
    public List<BPackageData> unpackPackages() {
        return null;
    }

    /**
     * 遥测帧字段提取
     */
    public void extract() {
        if ( data.length != 78) {
           throw new InvalidParamException("错误的北斗短报文数据");
        }
        fixedPackageData = ByteUtil.subByLength(this.data, 4, 74);
        checksum = ByteUtil.subByLength(this.data, 77, 1);
        checkData = ByteUtil.subByLength(this.data, 0, 77);
    }

    public BFrameData makeBdsBFrameData() {
        return new BFrameData(
                this.satelliteId,
                this.data, this.frameCount, this.valid,
                this.satelliteTime, this.insertTime,
                IdUtil.getSnowflakeNextId(), TelemetryTypeEnum.BDS_REALTIME);
    }



    /**
     * 数据解扰及验证差错控制域
     */
    public Boolean decryptAndVerify() {
        /* 判断数据是否正确 */
        if (this.verifyChecksum()) {
            // 数据正确直接返回
            return true;
        }
        // 确定数据为错误数据
        log.info("{}帧差错控制域错误 {}", this.satelliteCnName, ByteUtil.toHex(this.data));
        return false;
    }

    /**
     * 对比差错控制域是否一致
     */
    public boolean verifyChecksum() {
        return ByteUtil.toInt(checksum) == ByteXorUtil.calculateBdsSignChecksum(checkData);
    }

    /**
     * 遥测帧数据拆分为遥测包
     */
    public BdsTelemetryPackage unzipFrame() {
        BPackage bdsPackage = CacheManager.getBPackage(satelliteId, "BDA6A8");
        return new BdsTelemetryPackage(getTaskId(),satellite,bdsPackage,fixedPackageData);
    }

}
