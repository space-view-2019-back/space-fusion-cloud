package com.ht.cloud.telemetry.frame;

/**
 * @program: sat-manager-cloud
 * @description: 微厘类型的遥测帧
 * @author: JiachengLai
 * @create: 2022-08-25
 **/

import cn.hutool.core.date.TimeInterval;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.telemetry.pkg.RegularTelemetryPackage;
import com.ht.cloud.utils.*;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;

/**
 * 微厘类型的遥测帧 使用此类处理，格式如下：
 * 传输过来的直接就是“平台遥测包”中的“平台遥测信息n”，这里将“平台遥测信息n”作为遥测帧处理
 */
@Slf4j
@Getter
@Setter
public class AlnesTypeTelemetryFrame extends BaseTelemetryFrame {
    private BSatellite.ALNESFrameParseConfig frameParseConfig;      // 解析配置
    private RegularTelemetryPackage regularTelemetryPackage;        // 遥测帧解析出的遥测包

    public AlnesTypeTelemetryFrame(BSatellite satellite, TelemetryParseConfig parseConfig, byte[] frame) {
        super(satellite, parseConfig, frame);
        this.frameParseConfig = satellite.getAlnesFrameParseConfig();
    }

    @Override
    public FrameUnpackResult unpack() throws Exception {
        final TimeInterval timer = new TimeInterval();
        timer.start("遥测解析计时");
        /* 提取遥测包 */
        this.regularTelemetryPackage = extractPackages();

        /* 输出提取出的遥测包 */
        this.printPackage();

        /* 遥测包解析 */
        timer.start("遥测包解析计时");
        List<BPackageData> packageDataList = this.unpackPackages();
        log.info(String.format("遥测包解析:%s ms", timer.intervalMs("遥测包解析计时")));

        /* 生产BFrameData */
        super.setSatelliteTime(packageDataList.get(0).getSatelliteTime());
        FrameUnpackResult frameUnpackResult = new FrameUnpackResult(super.makeBFrameData(), packageDataList);

        /* 日志输出 */
        log.info("遥测帧解析耗时:{}ms", timer.intervalMs("遥测解析计时"));
        return frameUnpackResult;
    }

    /**
     * 从帧数据域里提取遥测包
     * 信息类型(2B)+信息长度(2B)+信息时间(6B)+平台遥测参数组（n，取决于信息长度）
     */
    public RegularTelemetryPackage extractPackages() {
        // 信息类型+信息长度+信息时间=80b
        /* 数据提取 */
        byte[] pkgCode = ByteUtil.subByLength(this.data, 0, 2); // 信息类型，0B~2B
        byte[] pkgLen = ByteUtil.subByLength(this.data, 2, 2); // 信息长度，2B~4B
        byte[] satelliteTimeBytes = ByteUtil.subByLength(this.data, 4, 6); // 信息时间，4B~10B
        byte[] pkgData = ByteUtil.sub(this.data, 10, this.data.length); // 平台遥测参数组10B~10B+信息长度
        int len = ByteUtil.toInt(pkgLen),pkgDataLen =pkgData.length;
        /* 校验数据正确性 */
        Long satelliteId = satellite.getId();
        BPackage pkg = CacheManager.getBPackage(satelliteId, pkgCode);
        if (!validate(pkg, pkgCode, len, pkgDataLen)) {
            return null;
        }
        if( len-10 == pkgDataLen){
            //长度一致，使用旧解析
            this.delayFlag = DelayFlagEnum.REALTIME;
        }else{
            pkgData = ByteUtil.sub(this.data, 10, len);
            //渠道信息 01:S频道, 06:X频道
            String channelData = ByteUtil.toHex(ByteUtil.subByLength(this.data, len, 1)) ,
                    // 00 实时  01延时
                    liveMark = ByteUtil.toHex(ByteUtil.subByLength(this.data, len+1, 1));
            this.delayFlag = "00".equals(liveMark)? DelayFlagEnum.REALTIME:DelayFlagEnum.DELAYED;
            if(parseConfig.getPushByWebsocket()){
                if(StrUtil.isNotBlank(satellite.getPushChannel())){
                    parseConfig.setPushByWebsocket(satellite.getPushChannel().equals(channelData));
                    log.info("渠道 {} 推送 ：{}",channelData,parseConfig.getPushByWebsocket());
                }
            }
        }
        /* 星时解析 */
        this.satelliteTime = parseSatelliteTime(this.satellite, satelliteTimeBytes);
        // 星时校验
        if (this.satelliteTime.toInstant().isAfter(DateUtil.plusDays(this.insertTime, 1).toInstant())) {
            log.error("卫星[{}]星时错误{},已丢弃！", this.satelliteCnName, DateUtil.formatAccurately(satelliteTime));
            return null;
        }

        // 将星时放入缓存
        CacheManager.cacheAlnesSatelliteTime(satelliteId, this.delayFlag, this.satelliteTime);

        // 获取防重复处理过的星上时间
        this.satelliteTime = CacheManager.getAlnesSatelliteTime(satelliteId, this.delayFlag, this.satelliteTime);

        //如果图形数据，直接校验是否正确，便于后面统计
        Boolean valid = packageDataValid(pkgData, pkg);

        // 构造遥测包
        RegularTelemetryPackage telemetryPackage = new RegularTelemetryPackage(
                this.taskId,
                this.satellite, this.insertTime, pkg,
                this.delayFlag, false, valid,
                this.parseConfig.getParseParam(),
                pkgData);

        telemetryPackage.setSatelliteTime(this.satelliteTime);
        return telemetryPackage;
    }

    private Boolean packageDataValid(byte[] pkgData, BPackage pkg) {
        if (StrUtil.isNotBlank(frameParseConfig.getImagePackageFlag())
                && pkg.getPkgFlag().equals(frameParseConfig.getImagePackageFlag())) {
            BParam validParam = CacheManager.getBParam(satelliteId, frameParseConfig.getImageParam());
            String checkSUm = CalculateUtil.getSumForHex(ByteUtil.toHex(ByteUtil.subByLength(pkgData, 0, validParam.getParaOffset())));
            BParamData validData = getFixedData(frameParseConfig.getImageParam(), pkgData);
            return validData.getRawValue().equals(checkSUm);
        }
        return true;
    }

    /**
     * 校验遥测包是否正确
     */
    public boolean validate(BPackage pkg, byte[] pkgCode, int pkgLen, int pkgDataLen) {
        // 校验包类型
        if (pkg == null) {
            log.error("{}包类型({})不存在！", satellite.getCnName(), ByteUtil.toHex(pkgCode));
            return false;
        }
        // 校验包长度
        Integer rightPkgLen = pkg.getPkgLen();
        if (!rightPkgLen.equals(pkgLen)) {
            log.error("{}包类型({})包长度与数据库配置不一致，当前包长度[{}]，数据库配置包长度[{}]！", satellite.getCnName(), pkg.getPkgDesc(), pkgLen, rightPkgLen);
            return false;
        }
        // 校验数据长度
        pkgDataLen = pkgDataLen + 10; // 信息类型+信息长度+信息时间=80b，信息长度包含（信息类型+信息长度+信息时间+信息内容）
        if (pkgDataLen < rightPkgLen) {
            log.error("{}包类型({})数据长度[{}]与包长度[{}]不一致！", this.satellite.getCnName(), pkg.getPkgDesc(), pkgDataLen, rightPkgLen);
            return false;
        }
        return true;
    }

    /**
     * 将信息时间hex转为星时
     *
     * @param satelliteTimeBytes 时间信息（hex）
     */
    public Timestamp parseSatelliteTime(BSatellite satellite, byte[] satelliteTimeBytes) {
        BSatellite.ALNESFrameParseConfig parseConfig = satellite.getAlnesFrameParseConfig();
        LocalDateTime baseTime = parseConfig.getSatelliteTimeBaseTime();
        Matcher matcher = RegexUtil.getMatcher(parseConfig.getSatelliteInfoBinRegex(), ByteUtil.toBin(satelliteTimeBytes));
        matcher.find();
        Long week = HexUtil.binToLong(matcher.group("week"));
        Long second = HexUtil.binToLong(matcher.group("second"));
        Long millionSecond = HexUtil.binToLong(matcher.group("millisecond"));
        LocalDateTime satelliteTime = baseTime.plusWeeks(week)
                .plusSeconds(second)
                .plusNanos(millionSecond * 1000000);
        return DateUtil.toTimestamp(satelliteTime);
    }

    public void printPackage() {
        log.info("卫星[{}]拆包成功，{} 共拆出[{}]个包：{}", this.satelliteCnName, 1, DateUtil.formatAccurately(satelliteTime),
                (this.regularTelemetryPackage.getDelayFlag() == DelayFlagEnum.DELAYED ? "延时" : "实时") + this.regularTelemetryPackage.getPkg().getPkgDesc());
    }

    /**
     * 遥测包解析
     *
     * @return
     */
    @Override
    public List<BPackageData> unpackPackages() {
        /* 定义存储实遥和延遥数据List */
        List<BPackageData> packageDataList = Collections.synchronizedList(new ArrayList<>());
        /* 遥测包解析 */
        try {
            BPackageData unpackedData = this.regularTelemetryPackage.unpack();
            /* 空包直接丢了 */
            if (unpackedData != null) {
                /* 区分实遥延遥包 */
                packageDataList.add(unpackedData);
            }
        } catch (Exception e) {
            log.error("ALNES遥测包解析失败！");
            e.printStackTrace();
        }
        return packageDataList;
    }
}
