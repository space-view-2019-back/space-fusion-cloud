package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * ERP 采购申请单（列表接口 get_obj_view_list / bill_purchaseing_apply，仅表头）
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Data
@TableName("erp_bill_purchaseing_apply")
public class ErpBillPurchaseingApply implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（ERP 数据ID，同 data_id）
     */
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    /**
     * 单据日期（Unix 时间戳/秒）
     */
    @TableField("bill_date")
    private Long billDate;

    /**
     * 单据编号
     */
    @TableField("bill_no")
    private String billNo;

    /**
     * 单据类型
     */
    @TableField("number_rule_type_name")
    private String numberRuleTypeName;

    /**
     * 单据状态
     */
    @TableField("bill_status_name")
    private String billStatusName;

    /**
     * 状态码（Y=已审核，S=审核中）
     */
    @TableField("bill_status")
    private String billStatus;

    /**
     * 采购状态
     */
    @TableField("purchase_status_name")
    private String purchaseStatusName;

    /**
     * 关闭状态
     */
    @TableField("close_status_name")
    private String closeStatusName;

    /**
     * 制单人
     */
    @TableField("builder_name")
    private String builderName;

    /**
     * 申请人
     */
    @TableField("applier_name")
    private String applierName;

    /**
     * 申请部门
     */
    @TableField("apply_dpet_name")
    private String applyDpetName;

    /**
     * 币别
     */
    @TableField("currency_key")
    private String currencyKey;

    /**
     * 打印次数
     */
    @TableField("print_count")
    private Integer printCount;

    /**
     * 已采购数量合计
     */
    @TableField("purchase_qty")
    private BigDecimal purchaseQty;

    /**
     * 申请数量合计
     */
    @TableField("bill_qty")
    private BigDecimal billQty;

    /**
     * 项目名称
     */
    @TableField("ud_97306_project_name")
    private String ud97306ProjectName;

    /**
     * 辅助核算科目
     */
    @TableField("ud_97306_account_name")
    private String ud97306AccountName;

    /**
     * 通用物资（物资 / 外协外购）
     */
    @TableField("ud_97306_tongyongwuzi")
    private String ud97306Tongyongwuzi;

    /**
     * 业务类型
     */
    @TableField("ud_97306_yewuleixing")
    private String ud97306Yewuleixing;

    /**
     * 零星采购
     */
    @TableField("ud_97306_lingxingcaigou")
    private String ud97306Lingxingcaigou;

    /**
     * 研发物资
     */
    @TableField("ud_97306_yanfawuzi")
    private String ud97306Yanfawuzi;

    /**
     * 数据ID
     */
    @TableField("data_id")
    private Long dataId;

    /**
     * 详情视图key
     */
    @TableField("detail_view_key")
    private String detailViewKey;

    /**
     * 对象key
     */
    @TableField("object_key")
    private String objectKey;

    /**
     * 新增视图key
     */
    @TableField("add_view_key")
    private String addViewKey;

    /**
     * 首次入库时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 最近一次更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

}
