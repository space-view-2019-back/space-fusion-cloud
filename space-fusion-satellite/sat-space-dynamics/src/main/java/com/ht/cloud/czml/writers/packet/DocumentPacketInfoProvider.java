package com.ht.cloud.czml.writers.packet;

import java.util.Date;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
public class DocumentPacketInfoProvider implements PacketInfoProvider {
    private String writeId = "document";
    private String writeVersion = "1.0";
    private String writeDescriptionProperty = "CZML Document";
    private Date startAvailability = new Date();
    private Date endAvailability;

    public DocumentPacketInfoProvider() {
        this.endAvailability = new Date(this.startAvailability.getTime() + 86400000L);
    }

    @Override
    public String getWriteId() {
        return this.writeId;
    }

    public void setWriteId(String writeId) {
        this.writeId = writeId;
    }

    @Override
    public String getWriteVersion() {
        return this.writeVersion;
    }

    public void setWriteVersion(String writeVersion) {
        this.writeVersion = writeVersion;
    }

    @Override
    public String getWriteDescriptionProperty() {
        return this.writeDescriptionProperty;
    }

    public void setWriteDescriptionProperty(String writeDescriptionProperty) {
        this.writeDescriptionProperty = writeDescriptionProperty;
    }

    @Override
    public Date getStartAvailability() {
        return this.startAvailability;
    }

    public void setStartAvailability(Date startAvailability) {
        this.startAvailability = startAvailability;
    }

    @Override
    public Date getEndAvailability() {
        return this.endAvailability;
    }

    public void setEndAvailability(Date endAvailability) {
        this.endAvailability = endAvailability;
    }
}
