package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.ht.cloud.dao.mapper.BAlnesOrbitChangeMapper;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BAlnesOrbitChange;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.exception.InvalidParamException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link BAlnesOrbitChangeServiceImpl#recordFirstCircleChange} 单元测试
 *
 * <p>不启动 Spring 容器：只把 MyBatis-Plus 的 baseMapper 换成 Mock，
 * lambdaQuery() 仍走真实链路，最终落到 mapper.selectOne(wrapper)。</p>
 */
@ExtendWith(MockitoExtension.class)
class BAlnesOrbitChangeServiceImplTest {

    private static final long SATELLITE_ID = 12L;
    /**
     * 半长轴 7000km、偏心率 0.001：
     * 当前高度 621.863，近地点 614.863，远地点 628.863
     */
    private static final double SEMI_MAJOR_AXIS = 7000.0;
    private static final double ECCENTRICITY = 0.001;

    /**
     * 生产基线：该星 2026-10-19 之前最近一条 b_alnes_orbit_change 的 current_orbit_height，
     * 请替换为生产实际值（示例值仅用于跑通断言）
     */
    private static final double PRODUCTION_BASELINE_HEIGHT = 880.0;

    /**
     * 当前圈次平根对应的星上时间（见 {@link #meanOrbit()}）
     */
    private static final LocalDateTime ORBIT_AT = LocalDateTime.of(2026, 10, 20, 8, 0, 0);

    /**
     * 上一圈平根ID
     */
    private static final long PREV_ORBIT_ID = 9001L;

    @Mock
    private BAlnesOrbitChangeMapper orbitChangeMapper;

    @Mock
    private IBAlnesMeanOrbitService alnesMeanOrbitService;

    private BAlnesOrbitChangeServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        // lambdaQuery() 的字段解析依赖 MyBatis-Plus 的 TableInfo 缓存，脱离 Spring 启动时需手动初始化
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), BAlnesOrbitChange.class);
    }

    @BeforeEach
    void setUp() {
        service = new BAlnesOrbitChangeServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", orbitChangeMapper);
        ReflectionTestUtils.setField(service, "alnesMeanOrbitService", alnesMeanOrbitService);
    }

    @Test
    @DisplayName("平根轨道为空时抛参数异常，且不落库")
    void throwExceptionWhenMeanOrbitInvalid() {
        assertThrows(InvalidParamException.class, () -> service.recordFirstCircleChange(null, 1L, 2L));

        BAlnesMeanOrbit noSatellite = meanOrbit();
        noSatellite.setSatelliteId(null);
        assertThrows(InvalidParamException.class, () -> service.recordFirstCircleChange(noSatellite, 1L, 2L));

        verifyNoInteractions(orbitChangeMapper);
    }

    @Test
    @DisplayName("首次记录：无上一圈平根时变化量为空，走新增")
    void insertWhenNoHistory() {
        // 上一圈平根不存在，今日也还没有首圈记录
        when(alnesMeanOrbitService.getLastMeanOrbitBefore(SATELLITE_ID, ORBIT_AT)).thenReturn(null);
        when(orbitChangeMapper.selectOne(any())).thenReturn(null);
        when(orbitChangeMapper.insert(any(BAlnesOrbitChange.class))).thenReturn(1);

        LocalDateTime before = LocalDateTime.now();
        BAlnesOrbitChange result = service.recordFirstCircleChange(meanOrbit(), 100L, 200L);
        LocalDateTime after = LocalDateTime.now();

        ArgumentCaptor<BAlnesOrbitChange> captor = ArgumentCaptor.forClass(BAlnesOrbitChange.class);
        verify(orbitChangeMapper).insert(captor.capture());
        verify(orbitChangeMapper, never()).updateById(any(BAlnesOrbitChange.class));
        verify(orbitChangeMapper, times(1)).selectOne(any());

        BAlnesOrbitChange saved = captor.getValue();
        assertSame(saved, result);
        assertEquals(SATELLITE_ID, saved.getSatelliteId().longValue());
        assertEquals(100L, saved.getOrbitCtlId().longValue());
        assertEquals(200L, saved.getTelemetryPlanId().longValue());
        assertEquals(LocalDateTime.of(2026, 10, 20, 8, 0, 0), saved.getSatelliteAt());

        assertNull(saved.getLastMeanOrbitId());
        assertNull(saved.getLastOrbitHeight());
        assertNull(saved.getOrbitHeightChange());

        assertEquals(621.863, saved.getCurrentOrbitHeight(), 1e-9);
        assertEquals(614.863, saved.getPerigeeHeight(), 1e-9);
        assertEquals(628.863, saved.getApogeeHeight(), 1e-9);
        assertEquals(14.0, saved.getApogeePerigeeDiff(), 1e-9);

        assertNotNull(saved.getCreateAt());
        assertEquals(saved.getCreateAt(), saved.getGenerateAt());
        assertFalse(saved.getGenerateAt().isBefore(before) || saved.getGenerateAt().isAfter(after));
    }

    @Test
    @DisplayName("有上一圈平根：计算与上一圈的轨道高度差，走新增")
    void insertWithHeightChangeWhenPrevCircleExists() {
        // 上一圈（前一自然日末圈）高度 622.5，今日首圈高度 621.863
        when(alnesMeanOrbitService.getLastMeanOrbitBefore(SATELLITE_ID, ORBIT_AT))
                .thenReturn(prevCircle(622.5, ORBIT_AT.minusHours(2)));
        // 今日还没有首圈记录
        when(orbitChangeMapper.selectOne(any())).thenReturn(null);
        when(orbitChangeMapper.insert(any(BAlnesOrbitChange.class))).thenReturn(1);

        service.recordFirstCircleChange(meanOrbit(), null, null);

        ArgumentCaptor<BAlnesOrbitChange> captor = ArgumentCaptor.forClass(BAlnesOrbitChange.class);
        verify(orbitChangeMapper).insert(captor.capture());

        BAlnesOrbitChange saved = captor.getValue();
        assertNull(saved.getId());
        assertEquals(PREV_ORBIT_ID, saved.getLastMeanOrbitId().longValue());
        assertEquals(622.5, saved.getLastOrbitHeight(), 1e-9);
        assertEquals(621.863, saved.getCurrentOrbitHeight(), 1e-9);
        // 621.863 - 622.5 = -0.637
        assertEquals(-0.637, saved.getOrbitHeightChange(), 1e-9);
    }

    @Test
    @DisplayName("基线只取上一圈平根，不受本表历史首圈记录影响")
    void baselineComesFromPrevCircleMeanOrbitOnly() {
        // 上一圈高度 620.0：变化量必须按上一圈平根计算
        when(alnesMeanOrbitService.getLastMeanOrbitBefore(SATELLITE_ID, ORBIT_AT))
                .thenReturn(prevCircle(620.0, ORBIT_AT.minusHours(2)));
        // 本表只应查询“今日是否已存在”，不再查询历史首圈记录
        when(orbitChangeMapper.selectOne(any())).thenReturn(null);
        when(orbitChangeMapper.insert(any(BAlnesOrbitChange.class))).thenReturn(1);

        service.recordFirstCircleChange(meanOrbit(), null, null);

        ArgumentCaptor<BAlnesOrbitChange> captor = ArgumentCaptor.forClass(BAlnesOrbitChange.class);
        verify(orbitChangeMapper).insert(captor.capture());
        verify(orbitChangeMapper, times(1)).selectOne(any());
        verify(alnesMeanOrbitService).getLastMeanOrbitBefore(SATELLITE_ID, ORBIT_AT);

        BAlnesOrbitChange saved = captor.getValue();
        assertEquals(PREV_ORBIT_ID, saved.getLastMeanOrbitId().longValue());
        assertEquals(620.0, saved.getLastOrbitHeight(), 1e-9);
        // 621.863 - 620.0 = 1.863
        assertEquals(1.863, saved.getOrbitHeightChange(), 1e-9);
    }

    @Test
    @DisplayName("同日重复触发：覆盖更新当日记录并保留 id 与创建时间")
    void updateWhenTodayRecordExists() {
        LocalDateTime createAt = LocalDateTime.now().minusHours(2);
        BAlnesOrbitChange today = new BAlnesOrbitChange()
                .setId(77L)
                .setSatelliteId(SATELLITE_ID)
                .setGenerateAt(LocalDateTime.now().minusHours(1))
                .setCurrentOrbitHeight(620.0)
                .setCreateAt(createAt);
        // 无上一圈平根，本表查询命中当日已有记录
        when(alnesMeanOrbitService.getLastMeanOrbitBefore(SATELLITE_ID, ORBIT_AT)).thenReturn(null);
        when(orbitChangeMapper.selectOne(any())).thenReturn(today);
        when(orbitChangeMapper.updateById(any(BAlnesOrbitChange.class))).thenReturn(1);

        BAlnesOrbitChange result = service.recordFirstCircleChange(meanOrbit(), 300L, 400L);

        ArgumentCaptor<BAlnesOrbitChange> captor = ArgumentCaptor.forClass(BAlnesOrbitChange.class);
        verify(orbitChangeMapper).updateById(captor.capture());
        verify(orbitChangeMapper, never()).insert(any(BAlnesOrbitChange.class));

        BAlnesOrbitChange updated = captor.getValue();
        assertSame(updated, result);
        assertEquals(77L, updated.getId().longValue());
        assertEquals(createAt, updated.getCreateAt());
        assertEquals(621.863, updated.getCurrentOrbitHeight(), 1e-9);
        assertNull(updated.getLastOrbitHeight());
        assertNull(updated.getOrbitHeightChange());
    }

    @Test
    @DisplayName("生产首圈真实数据回放：a=7257.674726km，e=0.000165")
    void recordFirstCircleChangeWithProductionFixture() {
        BAlnesMeanOrbit productionOrbit = loadMeanOrbitFixture("fixtures/first-circle-mean-orbit.json");
        when(alnesMeanOrbitService.getLastMeanOrbitBefore(productionOrbit.getSatelliteId(), productionOrbit.getSatelliteAt()))
                .thenReturn(prevCircle(PRODUCTION_BASELINE_HEIGHT, productionOrbit.getSatelliteAt().minusHours(2)));
        when(orbitChangeMapper.selectOne(any())).thenReturn(null);
        when(orbitChangeMapper.insert(any(BAlnesOrbitChange.class))).thenReturn(1);

        service.recordFirstCircleChange(productionOrbit, 500L, 600L);

        ArgumentCaptor<BAlnesOrbitChange> captor = ArgumentCaptor.forClass(BAlnesOrbitChange.class);
        verify(orbitChangeMapper).insert(captor.capture());
        BAlnesOrbitChange saved = captor.getValue();

        assertEquals(Long.parseLong("2001841183828410370"), saved.getSatelliteId());
        assertEquals(LocalDateTime.of(2026, 10, 19, 0, 13, 48), saved.getSatelliteAt());

        // 7257.674726 - 6378.137 = 879.537726
        assertEquals(879.53773, saved.getCurrentOrbitHeight(), 1e-9);
        // a*(1-e) - RE = 878.34020967
        assertEquals(878.34021, saved.getPerigeeHeight(), 1e-9);
        // a*(1+e) - RE = 880.73524233
        assertEquals(880.73524, saved.getApogeeHeight(), 1e-9);
        // 2*a*e = 2.39503266
        assertEquals(2.39503, saved.getApogeePerigeeDiff(), 1e-9);

        // 基线 880.0 时的变化量：879.537726 - 880.0 = -0.462274
        assertEquals(880.0, saved.getLastOrbitHeight(), 1e-9);
        assertEquals(-0.46227, saved.getOrbitHeightChange(), 1e-9);
    }

    /**
     * 读取生产导出的首圈平根夹具（JSON 由 pg 的 json_build_object 直接生成）
     */
    private BAlnesMeanOrbit loadMeanOrbitFixture(String classpath) {
        JSONObject fixture = JSONUtil.parseObj(ResourceUtil.readUtf8Str(classpath));
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setSatelliteId(fixture.getLong("satelliteId"));
        meanOrbit.setSemiMajorAxis(fixture.getDouble("semiMajorAxis"));
        meanOrbit.setEccentricity(fixture.getDouble("eccentricity"));
        meanOrbit.setSatelliteAt(LocalDateTimeUtil.parse(fixture.getStr("satelliteAt"), "yyyy-MM-dd HH:mm:ss"));
        return meanOrbit;
    }

    private BAlnesMeanOrbit meanOrbit() {
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setSatelliteId(SATELLITE_ID);
        meanOrbit.setSemiMajorAxis(SEMI_MAJOR_AXIS);
        meanOrbit.setEccentricity(ECCENTRICITY);
        meanOrbit.setSatelliteAt(ORBIT_AT);
        return meanOrbit;
    }

    /**
     * 构造上一圈平根：由轨道高度反推半长轴
     */
    private BAlnesMeanOrbit prevCircle(double orbitHeight, LocalDateTime satelliteAt) {
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setId(PREV_ORBIT_ID);
        meanOrbit.setSatelliteId(SATELLITE_ID);
        meanOrbit.setSemiMajorAxis(orbitHeight + OrbitUtil.RE);
        meanOrbit.setSatelliteAt(satelliteAt);
        return meanOrbit;
    }
}
