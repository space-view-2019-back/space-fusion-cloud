-- ============================================================
-- 首圈轨道变化量（日）统计表
-- 数据库：PostgreSQL
-- 说明：微厘 GNSS TOD 平根计算完成后，判定为“今日首圈入境”时写入
-- ============================================================

CREATE TABLE IF NOT EXISTS b_alnes_orbit_change
(
    id                   BIGINT       NOT NULL,
    satellite_id         BIGINT       NOT NULL,
    telemetry_plan_id    BIGINT,
    orbit_ctl_id         BIGINT,
    generate_at          TIMESTAMP(6) NOT NULL,
    satellite_at         TIMESTAMP(6),
    last_mean_orbit_id   BIGINT,
    last_orbit_height    NUMERIC(14, 5),
    current_orbit_height NUMERIC(14, 5) NOT NULL,
    orbit_height_change  NUMERIC(14, 5),
    perigee_height       NUMERIC(14, 5) NOT NULL,
    apogee_height        NUMERIC(14, 5) NOT NULL,
    apogee_perigee_diff  NUMERIC(14, 5) NOT NULL,
    create_at            TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_b_alnes_orbit_change PRIMARY KEY (id)
);

-- 同一卫星同一自然日只保留一条（幂等兜底）
CREATE UNIQUE INDEX IF NOT EXISTS uk_b_alnes_orbit_change_sat_date
    ON b_alnes_orbit_change (satellite_id, (generate_at::DATE));

-- 按卫星 + 生成日期检索
CREATE INDEX IF NOT EXISTS idx_b_alnes_orbit_change_sat_time
    ON b_alnes_orbit_change (satellite_id, generate_at DESC);


-- ============================================================
-- 以下为追加的注释语句（PostgreSQL 不支持建表时内联 COMMENT）
-- ============================================================

COMMENT ON TABLE b_alnes_orbit_change IS '首圈轨道变化量（日）统计表';

COMMENT ON COLUMN b_alnes_orbit_change.id                   IS '主键ID';
COMMENT ON COLUMN b_alnes_orbit_change.satellite_id         IS '卫星ID';
COMMENT ON COLUMN b_alnes_orbit_change.telemetry_plan_id    IS '遥测圈次ID（首圈入境来源）';
COMMENT ON COLUMN b_alnes_orbit_change.orbit_ctl_id         IS '轨控规划记录ID';
COMMENT ON COLUMN b_alnes_orbit_change.generate_at          IS '生成日期';
COMMENT ON COLUMN b_alnes_orbit_change.satellite_at         IS '平根对应的星上时间';
COMMENT ON COLUMN b_alnes_orbit_change.last_mean_orbit_id   IS '上一圈平根ID（baseline 来源）';
COMMENT ON COLUMN b_alnes_orbit_change.last_orbit_height    IS '上一圈轨道高度，单位km';
COMMENT ON COLUMN b_alnes_orbit_change.current_orbit_height IS '当前轨道高度，单位km';
COMMENT ON COLUMN b_alnes_orbit_change.orbit_height_change  IS '轨道变化量，单位km（当前轨道高度-上一轨道高度）';
COMMENT ON COLUMN b_alnes_orbit_change.perigee_height       IS '近地点高度，单位km';
COMMENT ON COLUMN b_alnes_orbit_change.apogee_height        IS '远地点高度，单位km';
COMMENT ON COLUMN b_alnes_orbit_change.apogee_perigee_diff  IS '远地点高度差，单位km（远地点高度-近地点高度）';
COMMENT ON COLUMN b_alnes_orbit_change.create_at            IS '创建时间';
