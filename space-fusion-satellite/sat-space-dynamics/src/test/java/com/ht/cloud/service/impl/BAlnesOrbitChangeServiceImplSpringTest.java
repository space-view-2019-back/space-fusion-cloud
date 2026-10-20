package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BAlnesOrbitChange;
import com.ht.cloud.service.IBAlnesOrbitChangeService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Commit;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link BAlnesOrbitChangeServiceImpl#recordFirstCircleChange} 集成测试
 *
 * <p>启动 Spring 容器 + 真实 PostgreSQL，跑通 lambdaQuery()/save()/updateById() 的真实 SQL。
 * 每个用例在事务中执行并回滚，不污染本地库。</p>
 *
 * <p>前置条件：</p>
 * <pre>
 * 1. PostgreSQL 可连（application-local.yml 的 localhost:5432/space_fusion_satellite）
 * 2. 已执行 doc/sql/b_alnes_orbit_change_pg.sql 建表
 * 3. 若本地没起 Nacos/注册中心，靠下面 properties 关闭注册即可；Redis 只在连接时才需要
 * </pre>
 */
@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.cloud.service-registry.auto-registration.enabled=false"
        })
@Transactional
class BAlnesOrbitChangeServiceImplSpringTest {

    /**
     * 专用测试卫星ID：避免命中生产/本地真实数据，且不影响 (satellite_id, generate_at::date) 唯一索引
     */
    private static final Long TEST_SATELLITE_ID = 999_000_000_000_000_001L;

    @Autowired
    private IBAlnesOrbitChangeService orbitChangeService;

    @BeforeEach
    void cleanUp() {
        orbitChangeService.remove(Wrappers.<BAlnesOrbitChange>lambdaQuery()
                .eq(BAlnesOrbitChange::getSatelliteId, TEST_SATELLITE_ID));
    }

    @Test
    @DisplayName("今日首圈-无历史记录：插入一条，变化量为空")
    void insertWhenNoHistory() {
        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), null, null);

        assertNotNull(result.getId());
        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved, "记录未落库");
        assertNull(saved.getLastOrbitHeight());
        assertNull(saved.getOrbitHeightChange());

        // 7257.674726 - 6378.137
        assertEquals(879.53773, saved.getCurrentOrbitHeight(), 1e-9);
        // a*(1-e) - RE
        assertEquals(878.34021, saved.getPerigeeHeight(), 1e-9);
        // a*(1+e) - RE
        assertEquals(880.73524, saved.getApogeeHeight(), 1e-9);
        // 2*a*e
        assertEquals(2.39503, saved.getApogeePerigeeDiff(), 1e-9);

        assertNotNull(saved.getGenerateAt());
        assertNotNull(saved.getCreateAt());
        assertEquals(saved.getGenerateAt(), saved.getCreateAt());
    }

    @Test
    @DisplayName("前一日有记录：变化量 = 当前高度 - 前一日高度")
    void calcChangeWithYesterdayRecord() {
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        orbitChangeService.save(new BAlnesOrbitChange()
                .setSatelliteId(TEST_SATELLITE_ID)
                .setGenerateAt(yesterday)
                .setCurrentOrbitHeight(880.0)
                .setPerigeeHeight(878.34)
                .setApogeeHeight(880.73)
                .setApogeePerigeeDiff(2.39)
                .setCreateAt(yesterday));

        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), null, null);

        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved);
        assertEquals(880.0, saved.getLastOrbitHeight(), 1e-9);
        assertEquals(879.53773, saved.getCurrentOrbitHeight(), 1e-9);
        // 879.537726 - 880.0 = -0.462274
        assertEquals(-0.46227, saved.getOrbitHeightChange(), 1e-9);
    }

    @Test
    @DisplayName("同日重复触发：只保留一条，覆盖更新并保留 id / createAt")
    void updateWhenSameDayRepeated() {
        BAlnesOrbitChange first = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), 1L, 2L);
        LocalDateTime firstCreateAt = orbitChangeService.getById(first.getId()).getCreateAt();
        assertNotNull(firstCreateAt);

        BAlnesOrbitChange second = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7258.0, 0.000165), 3L, 4L);

        assertEquals(first.getId(), second.getId());

        long todayCount = orbitChangeService.lambdaQuery()
                .eq(BAlnesOrbitChange::getSatelliteId, TEST_SATELLITE_ID)
                .count();
        assertEquals(1L, todayCount, "同一卫星同一自然日应只有一条");

        BAlnesOrbitChange updated = orbitChangeService.getById(first.getId());
        assertNotNull(updated);
        assertEquals(firstCreateAt, updated.getCreateAt());
        assertEquals(3L, updated.getOrbitCtlId().longValue());
        assertEquals(4L, updated.getTelemetryPlanId().longValue());
        // 7258.0 - 6378.137
        assertEquals(879.863, updated.getCurrentOrbitHeight(), 1e-9);
        assertNull(updated.getLastOrbitHeight());
        assertNull(updated.getOrbitHeightChange());
    }

    @Test
    @DisplayName("前一日记录与当日记录同时存在：只取前一日作为基线")
    void ignoreSameDayRecordAsBaseline() {
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        orbitChangeService.save(new BAlnesOrbitChange()
                .setSatelliteId(TEST_SATELLITE_ID)
                .setGenerateAt(yesterday)
                .setCurrentOrbitHeight(880.0)
                .setPerigeeHeight(878.34)
                .setApogeeHeight(880.73)
                .setApogeePerigeeDiff(2.39)
                .setCreateAt(yesterday));
        // 当日已有一条（模拟当天先跑过一次）
        orbitChangeService.save(new BAlnesOrbitChange()
                .setSatelliteId(TEST_SATELLITE_ID)
                .setGenerateAt(LocalDateTime.now().minusHours(1))
                .setCurrentOrbitHeight(870.0)
                .setPerigeeHeight(868.0)
                .setApogeeHeight(872.0)
                .setApogeePerigeeDiff(4.0)
                .setCreateAt(LocalDateTime.now().minusHours(1)));

        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), null, null);

        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved);
        // 基线必须是前一天的 880.0，而不是当日的 870.0
        assertEquals(880.0, saved.getLastOrbitHeight(), 1e-9);
        assertEquals(-0.46227, saved.getOrbitHeightChange(), 1e-9);
    }

    /**
     * 用生产真实首圈数据落一条真实记录到本地表。
     *
     * <p>类上的 @Transactional 依然生效，但本方法标了 @Commit，用例结束会真正提交，因此能在客户端看到数据。</p>
     *
     * <p>清理（按需执行）：</p>
     * <pre>
     * DELETE FROM b_alnes_orbit_change
     *  WHERE satellite_id = 2001841183828410370
     *    AND generate_at &gt;= CURRENT_DATE;
     * </pre>
     */
    @Test
    @Commit
    @DisplayName("生产真实首圈数据落库（提交，不回滚，可在客户端核对）")
    void persistProductionFirstCircleRecord() {
        BAlnesMeanOrbit productionOrbit = loadProductionMeanOrbit();
        log.info("开始回放生产首圈数据 satelliteId={} satelliteAt={} a={} e={}",
                productionOrbit.getSatelliteId(), productionOrbit.getSatelliteAt(),
                productionOrbit.getSemiMajorAxis(), productionOrbit.getEccentricity());

        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(productionOrbit, null, null);

        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved, "记录未落库");
        assertEquals(productionOrbit.getSatelliteId(), saved.getSatelliteId());
        assertEquals(productionOrbit.getSatelliteAt(), saved.getSatelliteAt());
        // 7257.674726 - 6378.137
        assertEquals(879.53773, saved.getCurrentOrbitHeight(), 1e-9);
        assertEquals(878.34021, saved.getPerigeeHeight(), 1e-9);
        assertEquals(880.73524, saved.getApogeeHeight(), 1e-9);
        assertEquals(2.39503, saved.getApogeePerigeeDiff(), 1e-9);

        log.info("已提交首圈记录 id={} satelliteId={} 当前高度={} 上一高度={} 变化量={}",
                saved.getId(), saved.getSatelliteId(), saved.getCurrentOrbitHeight(),
                saved.getLastOrbitHeight(), saved.getOrbitHeightChange());
    }

    /**
     * 生产首圈夹具由下面的 SQL 直接生成，见 src/test/resources/fixtures/first-circle-mean-orbit.json
     */
    private BAlnesMeanOrbit loadProductionMeanOrbit() {
        JSONObject fixture = JSONUtil.parseObj(ResourceUtil.readUtf8Str("fixtures/first-circle-mean-orbit.json"));
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setSatelliteId(fixture.getLong("satelliteId"));
        meanOrbit.setSemiMajorAxis(fixture.getDouble("semiMajorAxis"));
        meanOrbit.setEccentricity(fixture.getDouble("eccentricity"));
        meanOrbit.setSatelliteAt(LocalDateTimeUtil.parse(fixture.getStr("satelliteAt"), "yyyy-MM-dd HH:mm:ss"));
        return meanOrbit;
    }

    private BAlnesMeanOrbit meanOrbit(double semiMajorAxis, double eccentricity) {
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setSatelliteId(TEST_SATELLITE_ID);
        meanOrbit.setSemiMajorAxis(semiMajorAxis);
        meanOrbit.setEccentricity(eccentricity);
        meanOrbit.setSatelliteAt(LocalDateTime.of(2026, 10, 19, 0, 13, 48));
        return meanOrbit;
    }
}
