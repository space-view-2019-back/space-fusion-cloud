package com.ht.cloud.czml.writers.packet;

import cesiumlanguagewriter.CesiumOutputStream;
import cesiumlanguagewriter.CesiumStreamWriter;
import cesiumlanguagewriter.PacketCesiumWriter;
import cesiumlanguagewriter.TimeInterval;
import com.ht.cloud.utils.date.JulianDateUtil;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
public class DocumentPacketWriter implements PacketWriter {
    private PacketInfoProvider packetInfoProvider;

    public DocumentPacketWriter() {
    }

    @Override
    public void writePacket(CesiumStreamWriter cesiumStreamWriter, CesiumOutputStream cesiumOutputStream) {
        PacketCesiumWriter packetCesiumWriter = cesiumStreamWriter.openPacket(cesiumOutputStream);
        packetCesiumWriter.writeId(this.packetInfoProvider.getWriteId());
        packetCesiumWriter.writeVersion(this.packetInfoProvider.getWriteVersion());
        packetCesiumWriter.writeDescriptionProperty(this.packetInfoProvider.getWriteDescriptionProperty());
        packetCesiumWriter.writeAvailability(new TimeInterval(JulianDateUtil.utc8ToJulianDate(this.packetInfoProvider.getStartAvailability()), JulianDateUtil.utc8ToJulianDate(this.packetInfoProvider.getEndAvailability())));
        packetCesiumWriter.close();
    }

    public void setPacketInfoProvider(PacketInfoProvider packetInfoProvider) {
        this.packetInfoProvider = packetInfoProvider;
    }
}
