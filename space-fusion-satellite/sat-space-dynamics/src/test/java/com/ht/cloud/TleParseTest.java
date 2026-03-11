package com.ht.cloud;

import com.ht.cloud.model.bo.tle.TleParse;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class TleParseTest {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTleService tleService;

    @Test
    public void testStartParse() {
        // 1. 从数据库取真实数据（推荐，确保数据完整）
        Long satelliteId = 1869660260524318720L; // 替换为你数据库中真实的卫星 ID
        BSatellite satellite = satelliteService.getById(satelliteId);

        // 取该卫星最新的一条 TLE
        BTle bTle = tleService.lambdaQuery()
                .eq(BTle::getSatelliteId, satelliteId)
                .orderByDesc(BTle::getTleTime)
                .last("LIMIT 1")
                .one();

        // 2. 指定起始时间（可选，不传则默认从 TLE 时间后推一小时）
        LocalDateTime startTime = LocalDateTime.of(2026, 3, 6, 9, 0, 0);

        // 3. 构建 TleParse 并执行
        TleParse tleParse = new TleParse(bTle, satellite, startTime);
        tleParse.startParse(); // 内部有 try-catch，失败会打印日志不会抛出
    }
}