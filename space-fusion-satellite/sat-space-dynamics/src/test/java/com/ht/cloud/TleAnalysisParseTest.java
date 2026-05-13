package com.ht.cloud;

import com.ht.cloud.model.bo.tle.EvolutionAnalysisParse;
import com.ht.cloud.model.bo.tle.EvolutionLifeAnalysisParse;
import com.ht.cloud.model.bo.tle.TleParse;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class TleAnalysisParseTest {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTleService tleService;

    @Test
    public void testStartParse() {
        BTle bTle = new BTle();
        bTle.setTleLine1("1 58918U 24024B   26054.87816170  .00009681  00000+0  44422-3 0  9990");
        bTle.setTleLine2("2 58918  97.3189 124.5245 0017869 165.3213 194.8545 15.20480393114125");
        bTle.setTleTime(LocalDateTime.of(2026, 2, 24, 5, 4, 33, 171));
        BSatellite satellite = new BSatellite();
        satellite.setCnName("test");
        satellite.setId(88L);
        List<OrbitEvolutionAnalysisDTO> orbitEvolutionAnalysisDTOS = new EvolutionAnalysisParse(bTle, satellite, AlgorithmCalcTypeEnum.NORMAL).parse();
        log.info("{}", orbitEvolutionAnalysisDTOS);
    }


    @Test
    public void testStartParse62585() {
        BTle bTle = new BTle();
        bTle.setTleLine1("1 62585U 25007L   26053.79132715 -.00000008  00000+0  10989-3 0  9999");
        bTle.setTleLine2("2 62585  54.9907 331.8864 0012326 271.4817  88.4731 13.89899075 58901");
        bTle.setTleTime(LocalDateTime.of(2026, 2, 23, 2, 59, 30, 666));
        BSatellite satellite = new BSatellite();
        satellite.setCnName("test2");
        satellite.setId(88L);
        List<OrbitEvolutionAnalysisDTO> orbitEvolutionAnalysisDTOS = new EvolutionAnalysisParse(bTle, satellite, AlgorithmCalcTypeEnum.NORMAL).parse();
        log.info("{}", orbitEvolutionAnalysisDTOS);
    }


    @Test
    public void testStartParseDongfang() {
        BTle bTle = new BTle();
        bTle.setTleLine1("1 58918U 24024B   26014.93814052  .00003703  00000-0  16897-3 0  9995");
        bTle.setTleLine2("2 58918  97.3278  85.7053 0011054 301.9404  58.0757 15.21174869108059");
        bTle.setTleTime(LocalDateTime.of(2026, 1, 15, 6, 30, 55, 341));
        BSatellite satellite = new BSatellite();
        satellite.setCnName("test");
        satellite.setId(1719910407820042261L);
        List<OrbitEvolutionAnalysisDTO> orbitEvolutionAnalysisDTOS = new EvolutionAnalysisParse(bTle, satellite, AlgorithmCalcTypeEnum.NORMAL).parse();
        log.info("{}", orbitEvolutionAnalysisDTOS);
    }


    @Test
    public void testStartParseMakeData() {
        BTle bTle = new BTle();
        bTle.setTleLine1("1 62584U 25007K   26096.94733963 -.00000053  00000-0  82967-4 0  9991");
        bTle.setTleLine2("2 62584  54.9859 181.6659 0011274 298.1169  61.8647 13.80546812 64891");
        bTle.setTleTime(LocalDateTime.of(2026, 4, 7, 6, 44, 10, 144));
        BSatellite satellite = new BSatellite();
        satellite.setCnName("CS201");
        satellite.setId(1869660260524318720L);
        List<OrbitEvolutionAnalysisDTO> orbitEvolutionAnalysisDTOS = new EvolutionAnalysisParse(bTle, satellite, AlgorithmCalcTypeEnum.NORMAL).parse();
        log.info("{}", orbitEvolutionAnalysisDTOS);
    }

    @Test
    public void testStartParseMakeDataLife() {
        OrbitEvolutionAnalysisDTO orbitEvolutionAnalysisDTOS = new EvolutionLifeAnalysisParse(1719181840624689152L, AlgorithmCalcTypeEnum.NORMAL).parse();
        log.info("{}", orbitEvolutionAnalysisDTOS);
    }
}