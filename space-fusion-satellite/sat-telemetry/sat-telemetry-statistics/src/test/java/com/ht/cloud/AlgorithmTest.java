package com.ht.cloud;


import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;

@Slf4j
@SpringBootTest(classes = SatTelemetryStatisticsApplication.class)
public class AlgorithmTest {

    @Autowired
    private IRAlgorithmSatelliteService algorithmSatelliteService;


    @Test
    public void test(){
        OutsideCallBackParamDataDTO dto = new OutsideCallBackParamDataDTO();
        dto.setSatelliteId(1869660260524318720L);
        algorithmSatelliteService.outsideCallBack(dto);
    }

    @Test
    public void test1(){
        AlgorithmTimerJobParamDataDTO dto = new AlgorithmTimerJobParamDataDTO();
        dto.setSatelliteIdList(Arrays.asList(1869660260524318720L));
        algorithmSatelliteService.timerJobCalculate(dto);
    }

    @Test
    public void test3(){
        AlgorithmTimerJobParamDataDTO dto = new AlgorithmTimerJobParamDataDTO();
        dto.setSatelliteIdList(Arrays.asList(1869660260524318720L));
        algorithmSatelliteService.timerJobCalculate(dto);
    }
}
