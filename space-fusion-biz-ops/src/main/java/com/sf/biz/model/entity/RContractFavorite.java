package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 合同收藏（用户-合同关联表，一个用户可收藏多份合同，一份合同可被多个用户收藏）
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_contract_favorite")
public class RContractFavorite extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 收藏人ID
     * <p>必填；收藏人（当前登录用户）</p>
     */
    private Long userId;

    /**
     * 合同ID
     * <p>必填；关联 b_contracts.id</p>
     */
    private Long contractId;
}
