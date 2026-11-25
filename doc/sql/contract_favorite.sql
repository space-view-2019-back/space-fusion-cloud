-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.r_contract_favorite   合同收藏（用户-合同关联表）
--
-- 说明：
--   1. 新增表，无历史数据，脚本为纯建表 + 索引 + 注释，可重复执行。
--   2. 主键使用应用侧雪花ID（对应实体 @TableId(type = IdType.ASSIGN_ID)），不使用数据库序列。
--   3. 收藏/取消收藏均为逻辑删除（del_flag 0/1），取消收藏后再次收藏恢复原记录。
--   4. 唯一约束使用「部分唯一索引」：同一用户对同一合同同时只允许一条有效收藏记录；
--      已取消（del_flag = 1）的历史记录不占用唯一约束，避免重复收藏时插入失败。
--   5. 关联关系：contract_id → b_contracts.id，user_id → 用户表 id；
--      数据库层不建跨表外键约束，一致性由 Service 层保证。
--   6. 收藏列表查询「INNER JOIN b_contracts 且 c.del_flag = 0」，
--      合同被删除后其收藏记录不再展示（收藏数据保留，不做物理删除）。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.r_contract_favorite
(
    id          bigint    NOT NULL,
    user_id     bigint    NOT NULL,
    contract_id bigint    NOT NULL,
    created_at  timestamp,
    created_by  bigint,
    updated_at  timestamp,
    updated_by  bigint,
    del_flag    integer   DEFAULT 0,
    CONSTRAINT pk_r_contract_favorite PRIMARY KEY (id)
);

COMMENT ON TABLE  public.r_contract_favorite             IS '合同收藏（用户-合同关联表）';
COMMENT ON COLUMN public.r_contract_favorite.id          IS '主键ID（雪花ID）';
COMMENT ON COLUMN public.r_contract_favorite.user_id     IS '收藏人ID；收藏人（当前登录用户）';
COMMENT ON COLUMN public.r_contract_favorite.contract_id IS '合同ID；关联 b_contracts.id';
COMMENT ON COLUMN public.r_contract_favorite.created_at  IS '收藏时间';
COMMENT ON COLUMN public.r_contract_favorite.created_by  IS '创建人ID';
COMMENT ON COLUMN public.r_contract_favorite.updated_at  IS '更新时间';
COMMENT ON COLUMN public.r_contract_favorite.updated_by  IS '更新人ID';
COMMENT ON COLUMN public.r_contract_favorite.del_flag    IS '删除标识：0-正常（已收藏），1-删除（已取消收藏）';

-- 同一用户对同一合同仅一条有效收藏记录
CREATE UNIQUE INDEX IF NOT EXISTS uk_r_contract_favorite_user_contract
    ON public.r_contract_favorite (user_id, contract_id)
    WHERE del_flag = 0;

-- 我的收藏列表：按用户 + 收藏时间倒序分页
CREATE INDEX IF NOT EXISTS idx_r_contract_favorite_user
    ON public.r_contract_favorite (user_id, created_at DESC);

-- 按合同维度统计/清理（合同删除时排查收藏数据）
CREATE INDEX IF NOT EXISTS idx_r_contract_favorite_contract
    ON public.r_contract_favorite (contract_id);

COMMIT;
