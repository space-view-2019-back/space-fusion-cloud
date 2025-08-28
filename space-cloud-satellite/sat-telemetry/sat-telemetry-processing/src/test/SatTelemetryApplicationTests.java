package com.ht.cloud;

import cn.hutool.core.util.ObjectUtil;
import com.github.liaochong.myexcel.core.SaxExcelReader;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.RocketMQGlobalConstant;
import com.ht.cloud.controller.TelemetryFrameController;
import com.ht.cloud.dao.mapper.TDBPackageDataMapper;
import com.ht.cloud.factory.VirtualThreadExecutorSingleton;
import com.ht.cloud.model.bo.FramePlaybackConfig;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.ht.cloud.service.ITDBPackageDataService;
import com.ht.cloud.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.File;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@Slf4j
@ExtendWith(SpringExtension.class)
@TestPropertySource(properties = {
        "consumer.persistence.enabled=false",
        "consumer.processing.enabled=false",
        "startup.ErrorParamFixer.enabled=false",
        "startup.ParamDataPusher.enabled=false",
        "startup.TDengineSetupRunner.enabled=false",
})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatTelemetryProcessingApplicationTests {
    @Autowired
    private TelemetryFrameController telemetryFrameController;

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private ITDBFrameDataService tdFrameDataService;

    @Autowired
    private ITDBPackageDataService tdPackageDataService;

    @Autowired
    private TDBPackageDataMapper tdPackageDataMapper;

    @Test
    public void mockAlnesRealtimeFrameReceive() {
        File file = new File("E:\\分享\\sat140330.csv");

        SaxExcelReader.of(Map.class)
                .sheet(0) // 0代表第一个，如果为0，可省略该操作，也可sheet("名称")读取，.csv文件无效
                .rowFilter(row -> row.getRowNum() > 0) // 如无需过滤，可省略该操作，0代表第一行
                .csvCharset("GBK") // 仅.csv文件有效，设置当前文件的编码，可选，默认为UTF-8
                .ignoreBlankRow() // 是否忽略空行，可选，默认不忽略
                .stopReadingOnBlankRow() // 是否遇到空行则停止读取，可选，默认为否
                .readThen(file, row -> {
                    // Scanner scanner = new Scanner(System.in);
                    // scanner.nextLine();
                    List<String> rawList = ((LinkedHashMap<String, String>) row)
                            .values()
                            .stream()
                            .map(Object::toString)
                            .collect(Collectors.toList());

                    String frame = rawList.get(1).replaceAll("'", "");
                    Long satelliteId = Long.parseLong(rawList.get(7));
                    /* 数据提取 */
                    String pkgCode = frame.substring(0, 4);
                    String pkgLen = frame.substring(4, 8);
                    BPackage pkg = CacheManager.getBPackage(satelliteId, pkgCode);
                    if (pkg != null) {
                        int len = HexUtil.hexToInt(pkgLen); // 信息类型+信息长度+信息时间=80b
                        Integer rightPkgLen = pkg.getPkgLen();
                        if (len == rightPkgLen) {
                            TelemetryFrameDataMessage message = new TelemetryFrameDataMessage();
                            message.setSatelliteId(satelliteId);
                            message.setData(HexUtil.hexToBytes(frame.substring(0, len << 1)));
                            TelemetryParseConfig parseConfig = new TelemetryParseConfig(Long.parseLong(rawList.get(6)), DateUtil.toTimestamp(rawList.get(5).replaceAll("'", ""), "yyyy-MM-dd HH:mm:ss.SSS"), TelemetryParseConfig.DataTypeEnum.REALTIME, false);
                            message.setParseConfig(parseConfig);
                            rocketMQService.syncSendOrderly(RocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG, message);
                        }
                    }
                });
    }

    @Test
    public void sendMsgToTelemetryFrameDataTopic() {
        while (true) {
            log.info("请输入需要发送到topic_telemetry_frame_data_msg的消息：");
            Scanner scanner = new Scanner(System.in);
            String content = scanner.nextLine();
            TelemetryFrameDataMessage frameDataMessage = JacksonUtil.parseObject(content, TelemetryFrameDataMessage.class);
            rocketMQService.syncSendOrderly(RocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG, frameDataMessage);
        }
    }

    @Test
    public void fixBParam() throws InterruptedException {
        List<BParam> params = paramService.lambdaQuery().list();

        AtomicLong count = new AtomicLong(1);
        int paramNum = params.size();
        CountDownLatch countDownLatch = new CountDownLatch(paramNum);
        params.forEach(param -> {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                Integer paraOffset = param.getParaOffset();
                Integer paraLen = param.getParaLen();
                log.info("====当前进度{}/{}", count.getAndIncrement(), paramNum);
                if (ObjectUtil.isNull(param.getParaMask())) {
                    countDownLatch.countDown();
                    return;
                }

                String paraMask = param.getParaMask().replace("0x", "");
                if (paraOffset < 0 || paraLen <= 0 || StrUtil.isEmpty(paraMask)) {
                    countDownLatch.countDown();
                    return;
                }

                /* 校验paraMask长度 */
                boolean errorMask = false;
                int rawValueHexLen = param.getParaLen() << 1;
                if (paraMask.length() != rawValueHexLen) {
                    log.info("{}", param.getParaCode());
                    errorMask = true;
                    paraMask = StrUtil.padPre(paraMask, rawValueHexLen, '0');
                }

                String paraUnit = param.getParaUnit();
                if (ObjectUtil.isNotNull(paraUnit)) {
                    paraUnit = StrUtil.deleteWhitespace(paraUnit);
                    if (StrUtil.isBlank(paraUnit.replaceAll("-", ""))) {
                        paraUnit = null;
                    }
                }

                paramService.lambdaUpdate()
                        .eq(BParam::getId, param.getId())
                        .set(errorMask, BParam::getParaMask, "0x" + paraMask)
                        .set(BParam::getProcDesc, StrUtil.deleteWhitespace(param.getProcDesc()))
                        .set(BParam::getParaUnit, paraUnit)
                        .update();
                countDownLatch.countDown();
            });
        });
        countDownLatch.await();
    }

    @Test
    public void playbackQueryFrames() {
        long satelliteId = 8L;

        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(1514840777177522177L)
                .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                .skipDelayedPackage(false)
                .parseParam(true)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(true)
                .healthCheck(false)
                .pushByWebsocket(true)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                .build();

        List<BFrameData> frameDataList = tdFrameDataService.query(satelliteId, null, TimeTypeEnum.SATELLITE_TIME, false,
                DateUtil.toLocalDateTime("2023-11-14 08:59:06"), DateUtil.toLocalDateTime("2023-11-14 08:59:07"));

        while (true) {
            frameDataList.forEach(frameData -> {
                FramePlaybackConfig config = FramePlaybackConfig.makeStringConfig(satelliteId, ByteUtil.toHex(frameData.getData()), 0, parseConfig);
                telemetryFrameController.playBackByString(config);
            });
            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();
        }
    }

    @Test
    public void playbackSingleFrame() {
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(1514840777177522177L)
                .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                .skipDelayedPackage(false)
                .parseParam(true)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(true)
                .healthCheck(false)
                .pushByWebsocket(true)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                .build();

        Long satelliteId = 8L;
        List<String> frames = new ArrayList<>() {{
            add("1ACFFC1DB5130C8FF6D401142F03F000000A022D00F010020C01000017C25709C522D609D709D509D709D709D709D708D709D689D7191B09D73DD7AF8E47D1C9179BD70F579B2809D70977A937A977E65789D789578957895789576FD709D6FDDBAADB86B99247E8DF96489648964809C3EFD7098F2911570BE524EA9009D50988F622F639F673F62DF42344B5C64AF012063D45B3F910F2FA5F7609D709D709D709D71EF40809FE0A09D709D709D709D709D709D709A37DA3F5C8F6D7A39309D709D709D709D709D709D709D709D73D21A2D7552B0E1D5B118B9EE5FDA29DA29098128F2D5B929ABADE128CF88CDB8621C4A970E53BA7BF3756C0140211A3B72E56C914381152F62EF67309D700B8BE34FB7961A93FE33BD9B0E0045D96CF516B430670C4979DD84FDDBDDB9A3B170DD209B3FFB709E612CE11CC2FF415D716D71ABCB29652D709D713D709D709D709D709D709D709D709D709D709D709D709D7497779957CD709D70953DA7909C42BD57B57EAD010A736C43A58088B09D709D709D70963D6D009944139D50709D709D7360D0DD3367A208B3D8B5676337B937609D709D7B314C0C109D709D7BCE96C8449DDC3DC09D709D709D709D7BC167528487E163A93D709D7449E09D409CBFDA709DDE4D70BD70AD7D1D7BCD737D710176CD71969E922EDDD3B99C2DF12921EC6F9B0F9B009CFF9E309C70837ED088C");
            add("1ACFFC1DB5130C8FF6D501142F03F000000A022D00F010020C0101000EE9D7675829D701A809D7FBBCF9D709C7C5D609E3087050990F17C94509D18945F6D709D7A977E977A9388957095789578957895789B161A30823050705589150993601489648964896D71A32F6D72128805B29D608D680D786DF84D01A459A469B9518A87DAA61B08F518FB00FD608D50977C9D309D73BC309D3EFD709E70C28F628F5D70A28E528F828F3B49CF9FC339761E0881CCAEFCF8D28F2289C28F69D7528F628F5D70A28E528F828F3D72AD72D219DD749EFD5EE511F8F9835D806CCA8E0E2BB7BD55FE051D48F191AC859D802D61AED168403DD158705DC08C833C85ADD03D709D709D709D709D709D709D7C9D709C709B709CBFDA609DD64D70BD709D7D1D7BCD737D706128DD728DB8621DCD7092AE20710D625227BD45AFE5528F0AF25D70EFA6828F0BEB9BF7DD507D710176FD71969E922EDDD3B99C2DF12921EF4F9B0F9B009CFF9E209C70837ED3709B986F709DF76D70925622709D741211AD719B828D709D709D709D708D309D709D70C4A0DCBF65709DD64D70BD708D7D1D7BC9733D3101C89D71949E2DEEDDD290AC2DF11C41DECF9B0F9B00DCFF4D709C70837ED3709B986F709DF76D70925622709D3390089D71ADB86155DD7A0C70B2709D70CD519D7F9C70BDC08D3190089D73D57AF8E47D8C9179BD706579028095635");
            add("1ACFFC1DB5130C8FF6D601142FC3F000000A022D30F010020C0102002709D7A977E977A9388957095789578957895789B109D708230D740558674C993601489648964896D7191B0BD73DD5AE8E47D1C9179BD70F579B2809D70977A937A977E65789D789578957895789576FD709D6FDDB46DB863B1847E8DF96489648964809C3EFD6098FC0A35628FADFEAF709D70989F626F626F672F62CF7D44456C621F02319CD45F6F9BCF2A55F8A09D709D709D709D71EC10816FE0A09D709D709D709D709D709D709A37DA3F5C8F6D7A39309D709D709D709D709D709D709D709D73D21A5D7552B0E1D5D08FF9EF913529DA3EC70128C6803929B2A8C128F30A7DB8621DCA970E53BAFBF3F56C7143D1158B6D456C017D21148F62AF67209D700B9BE35FB7D61AA3EE373D9C7E0045D96CF510443067094979DD84E12BDC19A0C170DD20993FFB709AC09D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D70953DA7809C42BD57B57EAD010A736C43A58088B09D709D709D709CBFDA509DD64D70BD708D7D1D7BCD736D710176ED71969E922EDDD3B98C2DF128504");
            add("1ACFFC1DB5130C8FF6D701142FF3F000000A022EC0F010020C010300074CC03F276E276ED711273FD719D6E933E9D7675829D701A809D7FBBCF9D709C7C5D409E30A7150990F17C94509D18945F6D709D7A977E977A9388957095789578957895789B109D7082305980558E6ED993621489648964896D71A3109D72128805B29D608D680D786DF84D01A459A469B9518A87DAA61B08F518FB00FD608D50977C9D309D73BC3097AFAD709E527F46170AA73AD4A944A09D71095A17FA7CC29DF0BDF008D528622B42B80A7CE29D81BDE53B521BE20E320C309AD67880C3067D70D3108D739D2F628F62A09D4F62909D109D66A402722ED49BF2556D9142C114909D7F64D09D743A9F628F62A09D4F62909D109D609F409F3FF420997312030B6C14046F906FA125E3E2665A60B813E8D0A51C7C2168706DC08C533CA5ADD03CB59DB02D616ED148403DD09D709D709D709D709D709D7091709D719D769D715237AD703BA09D509D5090F096209E809C8EB1609E81CD7095F815F81D70957895F815F015F815709D70985BCE53CE209D709658D5F0CD109B709D709B709B709D109D73DF709E409CDF1B7094F91F79845090F0BCD09CEC9BF09C7B737FC3303E5461C01CC4CC040276E276ED711273ED719D6E933E9D7675829D701A809D7FBBCF9D70D9BC1D709FD2DD7790A09D7A9D790D709D749D609D709D709D709D709ACEA");
        }};

        while (true) {
            for (String frame : frames) {
                FramePlaybackConfig config = FramePlaybackConfig.makeStringConfig(satelliteId, frame, 0, parseConfig);
                telemetryFrameController.playBackByString(config);
            }
            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();
        }
    }

    @Test
    public void playbackOBSDat() {
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(1514840777177522177L)
                .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                .skipDelayedPackage(false)
                .parseParam(true)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(false)
                .healthCheck(false)
                .pushByWebsocket(false)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                .build();
        FramePlaybackConfig config = FramePlaybackConfig.makeOBSDatConfig(8L,
                "data-transmission-output-data",
                "QX1/CAN数据/telemetry_frame/canTelemetryFrame_1512352303003205632_20220415083450_01.dat",
                0, parseConfig);
        telemetryFrameController.playbackObsDat(config);
    }

    @Test
    public void playbackDat() {
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(1719909060907421696L)
                .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                .skipDelayedPackage(false)
                .parseParam(true)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(true)
                .healthCheck(true)
                .pushByWebsocket(false)
                .canFlag(false)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.NO_SEND_HEALTH_MONITOR)
                .build();
        FramePlaybackConfig config = FramePlaybackConfig.makeDatConfig(
                1719910407820042261L,
                "E:\\485_CAN_FRAME_FTP_DFHY-01_108C0001_SC_20241203_000122_00000_1003.dat",
                false,
                0,
                parseConfig
        );
        while (true) {
            telemetryFrameController.playbackByDat(config);
            log.info("数据回放成功！");
            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();
        }
    }

    @Test
    public void playbackByDB() {
        long satelliteId = 19L;
        Long taskId = 1742067073307873281L;
        TimeTypeEnum timeTypeEnum = TimeTypeEnum.SATELLITE_TIME;
        boolean includeCanData = false;
        LocalDateTime startTime = DateUtil.toLocalDateTime("2024-01-02 14:24:16", "yyyy-MM-dd HH:mm:ss");
        LocalDateTime endTime = DateUtil.toLocalDateTime("2024-01-02 14:24:17", "yyyy-MM-dd HH:mm:ss");
        List<BFrameData> frames = this.tdFrameDataService.query(satelliteId, taskId, timeTypeEnum, includeCanData, startTime, endTime);

        while (true) {
            frames.forEach(frame -> {
                TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                        .telemetryPlanId(taskId)
                        .frameInsertTime(frame.getInsertTime())
                        .skipDelayedPackage(false)
                        .parseParam(true)
                        .parseCustomizedParam(false)
                        .sendToHealthCheckQueue(false)
                        .healthCheck(false)
                        .pushByWebsocket(false)
                        .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                        .build();
                FramePlaybackConfig config = FramePlaybackConfig.makeStringConfig(satelliteId, ByteUtil.toHex(frame.getData()), 0, parseConfig);
                telemetryFrameController.playBackByString(config);
                Scanner scanner = new Scanner(System.in);
                scanner.nextLine();
            });
        }
    }
}
