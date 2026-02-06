package com.ht.cloud;

import com.ht.cloud.controller.DataTransmissionController;
import com.ht.cloud.service.IBDataTransmissionFrameConfigService;
import com.ht.cloud.service.IBDataTransmissionTaskService;
import com.ht.cloud.service.IBSatelliteService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatDataTransmissionApplicationTests {
    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBDataTransmissionFrameConfigService dataTransmissionFrameConfigService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private DataTransmissionController dataTransmissionController;

    @Test
    public void extractAisData() throws Exception {

    }

    @Test
    public void test() {

    }

    @Test
    public void testExtractHN2AncillaryData() {

    }

    @Test
    public void handlerDirectory() {


    }

    @Test
    public void fixTransmissionParseConfig() {

    }
}
