package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BAlnesOrbitChange;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.ht.cloud.service.IBAlnesOrbitChangeService;
import com.ht.cloud.utils.orbit.OrbitUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Commit;
import org.springframework.test.context.ActiveProfiles;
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
 * 2. 已执行 doc/sql/b_alnes_orbit_change_pg.sql 建表；b_alnes_mean_orbit 表已存在
 * 3. 上一圈平根由用例自己造数（{@link #saveMeanOrbit}），无需从生产同步
 * 4. 若本地没起 Nacos/注册中心，靠下面 properties 关闭注册即可；Redis 只在连接时才需要
 * </pre>
 */
@Slf4j
@ActiveProfiles("sat")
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

    /**
     * 上一圈（前一自然日末圈）平根的星上时间，需早于 {@link #meanOrbit(double, double)} 的 2026-10-19 00:13:48
     */
    private static final LocalDateTime PREV_CIRCLE_AT = LocalDateTime.of(2026, 10, 18, 22, 40, 0);

    /**
     * 生产首圈回放时本地造的“上一圈”轨道高度，单位 km
     */
    private static final double PRODUCTION_PREV_CIRCLE_HEIGHT = 880.0;

   /* @Autowired
    private IBAlnesOrbitChangeService orbitChangeService;

    @Autowired
    private IBAlnesMeanOrbitService meanOrbitService;

   *//* @BeforeEach
    void cleanUp() {
        orbitChangeService.remove(Wrappers.<BAlnesOrbitChange>lambdaQuery()
                .eq(BAlnesOrbitChange::getSatelliteId, TEST_SATELLITE_ID));
        meanOrbitService.remove(Wrappers.<BAlnesMeanOrbit>lambdaQuery()
                .eq(BAlnesMeanOrbit::getSatelliteId, TEST_SATELLITE_ID));
    }
*//*
    @Test
    @DisplayName("今日首圈-无历史记录：插入一条，变化量为空")
    void insertWhenNoHistory() {
        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), null, null);

        assertNotNull(result.getId());
        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved, "记录未落库");
        assertNull(saved.getLastMeanOrbitId());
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
    @DisplayName("有上一圈平根：变化量 = 当前高度 - 上一圈高度")
    void calcChangeWithPrevCircleOrbit() {
        BAlnesMeanOrbit prevOrbit = saveMeanOrbit(TEST_SATELLITE_ID, 880.0, PREV_CIRCLE_AT);

        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), null, null);

        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved);
        assertEquals(prevOrbit.getId(), saved.getLastMeanOrbitId());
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
        assertNull(updated.getLastMeanOrbitId());
        assertNull(updated.getLastOrbitHeight());
        assertNull(updated.getOrbitHeightChange());
    }

    @Test
    @DisplayName("本表历史首圈记录不参与基线：只按上一圈平根计算")
    void ignoreOrbitChangeHistoryAsBaseline() {
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        // 本表昨日首圈记录（880.0）不应再作为基线
        orbitChangeService.save(new BAlnesOrbitChange()
                .setSatelliteId(TEST_SATELLITE_ID)
                .setGenerateAt(yesterday)
                .setCurrentOrbitHeight(880.0)
                .setPerigeeHeight(878.34)
                .setApogeeHeight(880.73)
                .setApogeePerigeeDiff(2.39)
                .setCreateAt(yesterday));
        // 上一圈平根高度 870.0
        BAlnesMeanOrbit prevOrbit = saveMeanOrbit(TEST_SATELLITE_ID, 870.0, PREV_CIRCLE_AT);

        BAlnesOrbitChange result = orbitChangeService.recordFirstCircleChange(
                meanOrbit(7257.674726, 0.000165), null, null);

        BAlnesOrbitChange saved = orbitChangeService.getById(result.getId());
        assertNotNull(saved);
        assertEquals(prevOrbit.getId(), saved.getLastMeanOrbitId());
        assertEquals(870.0, saved.getLastOrbitHeight(), 1e-9);
        // 879.537726 - 870.0 = 9.537726
        assertEquals(9.53773, saved.getOrbitHeightChange(), 1e-9);
    }

    *//**
     * 用生产真实首圈数据落一条真实记录到本地表。
     *
     * <p>类上的 @Transactional 依然生效，但本方法标了 @Commit，用例结束会真正提交，因此能在客户端看到数据。</p>
     *
     * <p>清理（按需执行）：</p>
     * <pre>
     * DELETE FROM b_alnes_orbit_change
     *  WHERE satellite_id = 2001841183828410370
     *    AND generate_at &gt;= CURRENT_DATE;
     * DELETE FROM b_alnes_mean_orbit
     *  WHERE satellite_id = 2001841183828410370
     *    AND satellite_at = '2026-10-18 22:13:48';
     * </pre>
     *//*
    @Test
    @Commit
    @DisplayName("生产真实首圈数据落库（提交，不回滚，可在客户端核对）")
    void persistProductionFirstCircleRecord() {
        BAlnesMeanOrbit productionOrbit = loadProductionMeanOrbit();
        log.info("开始回放生产首圈数据 satelliteId={} satelliteAt={} a={} e={}",
                productionOrbit.getSatelliteId(), productionOrbit.getSatelliteAt(),
                productionOrbit.getSemiMajorAxis(), productionOrbit.getEccentricity());

        // 本地通常没有该星的历史平根，先造一条“上一圈”数据，基线才可算；
        // 本方法 @Commit，重复运行前先按同一星上时间清掉上次的造数
        LocalDateTime prevCircleAt = productionOrbit.getSatelliteAt().minusHours(2);
        meanOrbitService.remove(Wrappers.<BAlnesMeanOrbit>lambdaQuery()
                .eq(BAlnesMeanOrbit::getSatelliteId, productionOrbit.getSatelliteId())
                .eq(BAlnesMeanOrbit::getSatelliteAt, prevCircleAt));
        BAlnesMeanOrbit prevOrbit = saveMeanOrbit(productionOrbit.getSatelliteId(),
                PRODUCTION_PREV_CIRCLE_HEIGHT, prevCircleAt);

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

        // 基线取“当前圈次之前的最近一条平根”：本地没有该星历史时为本次造的上一圈数据，
        // 若本地已导入更近的历史平根则以那条为准（避免误报）
        BAlnesMeanOrbit expectedBaseline = meanOrbitService.getLastMeanOrbitBefore(
                productionOrbit.getSatelliteId(), productionOrbit.getSatelliteAt());
        assertNotNull(expectedBaseline, "本地没有可用的上一圈平根");
        assertEquals(expectedBaseline.getId(), saved.getLastMeanOrbitId());
        assertEquals(expectedBaseline.getSemiMajorAxis() - OrbitUtil.RE, saved.getLastOrbitHeight(), 1e-5);
        // 879.537726 - 上一高度
        assertEquals(879.53773 - saved.getLastOrbitHeight(), saved.getOrbitHeightChange(), 1e-5);

        log.info("已提交首圈记录 id={} satelliteId={} 当前高度={} 上一高度={} 变化量={}，基线取{}平根[{}]",
                saved.getId(), saved.getSatelliteId(), saved.getCurrentOrbitHeight(),
                saved.getLastOrbitHeight(), saved.getOrbitHeightChange(),
                prevOrbit.getId().equals(expectedBaseline.getId()) ? "本地造数的上一圈" : "本地已有的最近一圈",
                expectedBaseline.getId());
    }

    *//**
     * 生产首圈夹具由下面的 SQL 直接生成，见 src/test/resources/fixtures/first-circle-mean-orbit.json
     *//*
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

    *//**
     * 落一条“上一圈”平根：由轨道高度反推半长轴
     *//*
    private BAlnesMeanOrbit saveMeanOrbit(Long satelliteId, double orbitHeight, LocalDateTime satelliteAt) {
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setSatelliteId(satelliteId);
        meanOrbit.setSemiMajorAxis(orbitHeight + OrbitUtil.RE);
        meanOrbit.setEccentricity(0.000165);
        meanOrbit.setSatelliteAt(satelliteAt);
        meanOrbit.setSatelliteStartAt(satelliteAt.minusMinutes(10));
        meanOrbit.setCreateAt(LocalDateTime.now());
        meanOrbitService.save(meanOrbit);
        return meanOrbit;
    }*/
}
