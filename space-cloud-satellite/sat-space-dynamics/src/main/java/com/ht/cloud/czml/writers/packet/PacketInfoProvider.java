package com.ht.cloud.czml.writers.packet;

import java.util.Date;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
public interface PacketInfoProvider {
    String getWriteId();

    String getWriteVersion();

    String getWriteDescriptionProperty();

    Date getStartAvailability();

    Date getEndAvailability();
}
