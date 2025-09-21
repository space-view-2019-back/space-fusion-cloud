package com.ht.cloud.czml.writers.packet;

import cesiumlanguagewriter.CesiumOutputStream;
import cesiumlanguagewriter.CesiumStreamWriter;
import cesiumlanguagewriter.PacketCesiumWriter;
import com.ht.cloud.czml.writers.billboard.BillboardInfoProvider;
import com.ht.cloud.czml.writers.label.LabelInfoProvider;
import com.ht.cloud.czml.writers.path.TlePathInfoProvider;
import com.ht.cloud.czml.writers.position.TlePositionProvider;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
@NoArgsConstructor
public class SatellitePacketWriter implements PacketWriter {
    private String id;
    private LabelInfoProvider labelInfoProvider;
    private BillboardInfoProvider billboardInfoProvider;
    private TlePositionProvider tlePositionProvider;
    private TlePathInfoProvider tlePathInfoProvider;

    @Override
    public void writePacket(CesiumStreamWriter cesiumStreamWriter, CesiumOutputStream cesiumOutputStream) {
        PacketCesiumWriter packetCesiumWriter = cesiumStreamWriter.openPacket(cesiumOutputStream);
        packetCesiumWriter.writeId(this.id);
        if (this.labelInfoProvider != null) {
            this.labelInfoProvider.writeLabel(packetCesiumWriter);
        }

        if (this.billboardInfoProvider != null) {
            this.billboardInfoProvider.writeBillboard(packetCesiumWriter);
        }

        if (this.tlePositionProvider != null) {
            this.tlePositionProvider.writeSatellitePositions(packetCesiumWriter);
        }

        if (this.tlePathInfoProvider != null) {
            this.tlePathInfoProvider.writeSatelliteOrbit(packetCesiumWriter);
        }

        packetCesiumWriter.close();
    }
}