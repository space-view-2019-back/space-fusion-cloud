package com.ht.cloud.utils;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BVoyageData;
import com.ht.cloud.model.entity.BVoyageGpsData;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import dk.tbsalling.aismessages.AISInputStreamReader;
import dk.tbsalling.aismessages.ais.messages.*;
import dk.tbsalling.aismessages.ais.messages.types.AISMessageType;
import dk.tbsalling.aismessages.ais.messages.types.NavigationStatus;
import dk.tbsalling.aismessages.ais.messages.types.ShipType;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Slf4j
public class AisParseUtil {

    private static final DateTimeFormatter aisDataFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static List<AISMessage> parse(String text) {
        List<AISMessage> list = new CopyOnWriteArrayList<>();
        InputStream inputStream = new ByteArrayInputStream(text.getBytes());
        AISInputStreamReader streamReader = new AISInputStreamReader(inputStream, aisMessage -> {
            if (isSuccessAis(aisMessage)) {
                list.add(aisMessage);
            }
        });
        streamReader.run();
        log.info("AIS 提取总量 " + list.size());
        log.info("===============================================");
        Map<AISMessageType, List<AISMessage>> aisMsgGroupMap = list.stream().collect(Collectors.groupingBy(AISMessage::getMessageType));
        aisMsgGroupMap.keySet().stream().sorted().forEach(msgType -> {
            log.info("消息类型#{}，数量#{}", msgType.getCode(), aisMsgGroupMap.get(msgType).size());
        });
        log.info("===============================================");
        return list;
    }


    public static boolean isSuccessAis(AISMessage aisMessage) {
        String mmsi = String.valueOf(aisMessage.getSourceMmsi().getMMSI());
        if (mmsi.length() != 9) {
            return false;
        }
        Integer mmsiMid = Integer.valueOf(mmsi.substring(0, 3));
        if (mmsiMid < 200) {
            return false;
        }
        if (aisMessage instanceof PositionReport) {
            PositionReport positionReport = (PositionReport) aisMessage;
            return isSuccessLatAndLong(positionReport.getLongitude(), positionReport.getLatitude());
        }
        if (aisMessage instanceof LongRangeBroadcastMessage) {
            LongRangeBroadcastMessage positionReport = (LongRangeBroadcastMessage) aisMessage;
            return isSuccessLatAndLong(positionReport.getLongitude(), positionReport.getLatitude());
        }
        if (aisMessage instanceof StandardClassBCSPositionReport) {
            StandardClassBCSPositionReport positionReport = (StandardClassBCSPositionReport) aisMessage;
            return isSuccessLatAndLong(positionReport.getLongitude(), positionReport.getLatitude());
        }
        return true;
    }

    public static boolean isSuccessLatAndLong(Float longitude, Float latitude) {
        if (longitude > 180
                || longitude < -180
                || latitude > 90
                || latitude < -90
        ) {
            return false;
        }
        return true;
    }

    // 获取动态数据对象
    public static BVoyageGpsData getGpsData(AISMessage aisMessage) {
        if (aisMessage instanceof LongRangeBroadcastMessage) {
            return getGpsData((LongRangeBroadcastMessage) aisMessage);
        }
        if (aisMessage instanceof StandardClassBCSPositionReport) {
            return getGpsData((StandardClassBCSPositionReport) aisMessage);
        }
        return getGpsData((PositionReport) aisMessage);
    }

    public static BVoyageGpsData getGpsData(StandardClassBCSPositionReport aisMessage) {
        String mmsi = String.valueOf(aisMessage.getSourceMmsi().getMMSI());
        BVoyageGpsData dynamicData = new BVoyageGpsData();
        dynamicData.setMmsi(mmsi)
                .setLatitude(aisMessage.getLatitude())
                .setLongitude(aisMessage.getLongitude())
                .setTimestamp(LocalDateTimeUtil.of(Instant.ofEpochSecond(aisMessage.getNmeaMessages()[0].getDataLong())))
                .setShipSpeed(aisMessage.getSpeedOverGround())
                .setBowDirection(0F)
                .setGeom(String.format(SatSystemGlobalConstant.GEO_JSON_POINT, aisMessage.getLongitude(), aisMessage.getLatitude()))
                .setMsgType(aisMessage.getMessageType().getCode())
                .setUpdateTime(LocalDateTime.now())
                .setShipStatus(NavigationStatus.Undefined.getCode())
                .setTrackDirection(aisMessage.getCourseOverGround());
        return dynamicData;
    }

    public static BVoyageGpsData getGpsData(LongRangeBroadcastMessage aisMessage) {
        String mmsi = String.valueOf(aisMessage.getSourceMmsi().getMMSI());
        BVoyageGpsData dynamicData = new BVoyageGpsData();
        dynamicData.setMmsi(mmsi)
                .setLatitude(aisMessage.getLatitude())
                .setLongitude(aisMessage.getLongitude())
                .setTimestamp(LocalDateTimeUtil.of(Instant.ofEpochSecond(aisMessage.getNmeaMessages()[0].getDataLong())))
                .setShipSpeed(aisMessage.getSpeedOverGround())
                .setBowDirection(0F)
                .setGeom(String.format(SatSystemGlobalConstant.GEO_JSON_POINT, aisMessage.getLongitude(), aisMessage.getLatitude()))
                .setMsgType(aisMessage.getMessageType().getCode())
                .setUpdateTime(LocalDateTime.now())
                .setShipStatus(aisMessage.getNavigationalStatus().getCode())
                .setTrackDirection(aisMessage.getCourseOverGround());
        return dynamicData;
    }

    public static BVoyageGpsData getGpsData(PositionReport aisMessage) {
        BVoyageGpsData dynamicData = new BVoyageGpsData();
        String mmsi = String.valueOf(aisMessage.getSourceMmsi().getMMSI());
        dynamicData.setMmsi(mmsi)
                .setLatitude(aisMessage.getLatitude())
                .setLongitude(aisMessage.getLongitude())
                .setTimestamp(LocalDateTimeUtil.of(Instant.ofEpochSecond(aisMessage.getNmeaMessages()[0].getDataLong())))
                .setShipSpeed(aisMessage.getSpeedOverGround())
                .setBowDirection(0F)
                .setUpdateTime(LocalDateTime.now())
                .setGeom(String.format(SatSystemGlobalConstant.GEO_JSON_POINT, aisMessage.getLongitude(), aisMessage.getLatitude()))
                .setMsgType(aisMessage.getMessageType().getCode())
                .setShipStatus(aisMessage.getNavigationStatus().getCode())
                .setTrackDirection(aisMessage.getCourseOverGround());
        return dynamicData;
    }


    public static BVoyageData getVoyageData(AISMessage aisMessage) {
        if (aisMessage instanceof ShipAndVoyageData) {
            return getVoyageData((ShipAndVoyageData) aisMessage);
        } else if (aisMessage instanceof ClassBCSStaticDataReport) {
            return getVoyageData((ClassBCSStaticDataReport) aisMessage);
        }
        return null;
    }

    // 获取静态数据对象
    public static BVoyageData getVoyageData(ShipAndVoyageData aisMessage) {
        ShipAndVoyageData shipAndVoyageData = getNormalShipAndVoyageData(aisMessage);
        if (ObjectUtil.isEmpty(shipAndVoyageData)) {
            return null;
        }
        BVoyageData staticData = new BVoyageData();
        if (ObjectUtil.isNull(shipAndVoyageData.getShipType())) {
            staticData.setShipType(ShipType.NotAvailable.getCode());
        } else {
            staticData.setShipType(shipAndVoyageData.getShipType().getCode());
        }
        staticData.setMmsi(String.valueOf(shipAndVoyageData.getSourceMmsi().getMMSI()))
                .setCallSign(shipAndVoyageData.getCallsign())
                .setShipName(shipAndVoyageData.getShipName())
                .setImo(String.valueOf(shipAndVoyageData.getImo().getIMO()))
                .setDraught(shipAndVoyageData.getDraught())
                .setCreateTime(LocalDateTime.now())
                .setWidth(shipAndVoyageData.getToPort() + shipAndVoyageData.getToStarboard())
                .setLength(shipAndVoyageData.getToBow() + shipAndVoyageData.getToStern()).setDestination(shipAndVoyageData.getDestination())
                .setEta(shipAndVoyageData.getEtaAfterReceived().get().format(aisDataFmt))
                .setTimestamp(LocalDateTimeUtil.of(Instant.ofEpochSecond(aisMessage.getNmeaMessages()[0].getDataLong())));
        return staticData;
    }

    public static BVoyageData getVoyageData(ClassBCSStaticDataReport shipAndVoyageData) {
        if (ObjectUtil.isEmpty(shipAndVoyageData)) {
            return null;
        }
        BVoyageData staticData = new BVoyageData();
        if (ObjectUtil.isNull(shipAndVoyageData.getShipType())) {
            staticData.setShipType(ShipType.NotAvailable.getCode());
        } else {
            staticData.setShipType(shipAndVoyageData.getShipType().getCode());
        }
        staticData.setMmsi(String.valueOf(shipAndVoyageData.getSourceMmsi().getMMSI()))
                .setCallSign(shipAndVoyageData.getCallsign())
                .setShipName(shipAndVoyageData.getShipName())
                .setCreateTime(LocalDateTime.now())
                .setWidth(ObjectUtil.hasNull(shipAndVoyageData.getToPort(), shipAndVoyageData.getToStarboard()) ? null : shipAndVoyageData.getToPort() + shipAndVoyageData.getToStarboard())
                .setLength(ObjectUtil.hasNull(shipAndVoyageData.getToBow(), shipAndVoyageData.getToStern()) ? null : shipAndVoyageData.getToBow() + shipAndVoyageData.getToStern())
                .setTimestamp(LocalDateTimeUtil.of(Instant.ofEpochSecond(shipAndVoyageData.getNmeaMessages()[0].getDataLong())));
        return staticData;
    }

    private static ShipAndVoyageData getNormalShipAndVoyageData(ShipAndVoyageData shipAndVoyageData) {
        if (!shipAndVoyageData.getEtaAfterReceived().equals(Optional.empty())) {
            return shipAndVoyageData;
        }
        return null;
    }


    public static void main(String[] args) {
//        for (int code = 0; code < 28; code++) {
//            AisExtractUtil.getQxAisTypeList().add(code);
//        }
        AisExtractUtil.getQxAisTypeList().add(1);
        AisExtractUtil.getQxAisTypeList().add(2);
        AisExtractUtil.getQxAisTypeList().add(3);
        AisExtractUtil.getQxAisTypeList().add(27);
        AisExtractConfig extractConfig = JacksonUtil.parseObject("{\"aisEndMark\":\"7E7E\",\"gnssDate\":\"2017-01-01 08:00:00\",\"dataIdx\":14,\"startIdx\":10,\"satCode\":\"YT0117\"}", AisExtractConfig.class);
        BSatellite satellite = new BSatellite();
        extractConfig.putSatInfo(satellite);
        satellite.setCnName("TTT");
        String hexData = ByteUtil.toHex(FileUtil.readBytes("E:\\data\\" + "YT0117_21551804_SC_20240825_082358_03520_0001_AIS.dat"));
        AisExtractResult extractResult = AisExtractUtil.extAisBinMsg(hexData, extractConfig, Boolean.FALSE);
        AisParseUtil.parse(extractResult.getAisBinData());
    }
}
