package com.sf.biz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.sf.biz.constant.SfBizDictGlobalConstant;
import com.sf.biz.dao.mapper.ErpBillPurchaseingApplyMapper;
import com.sf.biz.dao.mapper.ErpBillStockInPurchaseMapper;
import com.sf.biz.dao.mapper.ErpStockInCostAdjustmentMapper;
import com.sf.biz.model.dto.erp.ErpCookieDTO;
import com.sf.biz.model.dto.erp.ErpCrawlCfgDTO;
import com.sf.biz.model.entity.ErpBillPurchaseingApply;
import com.sf.biz.model.entity.ErpBillStockInPurchase;
import com.sf.biz.model.entity.ErpStockInCostAdjustment;
import com.sf.biz.service.IDCustomDictService;
import com.sf.biz.service.IErpCrawlService;
import com.sf.biz.util.ErpCookieUtil;
import com.sf.biz.util.ErpHttpUtil;
import com.sf.core.factory.ObjectMapperSingleton;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * ERP 单据数据爬取服务实现
 * </p>
 * <p>
 * 认证：先调用内部服务换取 ERP 登录态 Cookie，再携带 Cookie 请求 ERP 单据列表接口
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Slf4j
@Service
public class ErpCrawlServiceImpl implements IErpCrawlService {

    /**
     * ERP 默认服务地址（字典 ERP_CRAWL_CFG 的 baseUrl 未配置时使用）
     */
    private static final String DEFAULT_BASE_URL = "https://10.67.232.19";

    /**
     * 入库成本调整单 列表接口
     */
    private static final String STOCK_IN_COST_ADJUSTMENT_PATH =
            "/erp/ajax/get_obj_view_list/context_company_id:97306/view_type:32/view_key:cftorxhh"
                    + "/object_key:stock_in_cost_adjustment/root_view_key:cftorxhh";

    /**
     * 采购入库单 列表接口
     */
    private static final String BILL_STOCK_IN_PURCHASE_PATH =
            "/erp/ajax/get_obj_view_list/context_company_id:97306/view_type:32/view_key:nbykhpi"
                    + "/object_key:bill_stock_in_purchase/root_view_key:nbykhpi";

    /**
     * 采购申请单 列表接口（返回明细行级数据，表头字段带 header_ 前缀）
     */
    private static final String BILL_PURCHASEING_APPLY_PATH =
            "/erp/ajax/get_obj_view_list/context_company_id:97306/view_type:32/view_key:cyfipyjm"
                    + "/object_key:bill_purchaseing_apply/root_view_key:cyfipyjm";

    /**
     * 每页条数
     */
    private static final int PAGE_SIZE = 200;

    /**
     * 单次爬取最大页数，防止异常分页导致死循环
     */
    private static final int MAX_PAGES = 500;

    /**
     * 采购入库单爬取起始日期距今天的天数
     */
    private static final int CRAWL_START_OFFSET_DAYS = 3;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private ErpStockInCostAdjustmentMapper stockInCostAdjustmentMapper;

    @Autowired
    private ErpBillStockInPurchaseMapper billStockInPurchaseMapper;

    @Autowired
    private ErpBillPurchaseingApplyMapper billPurchaseingApplyMapper;

    @Override
    public void crawlAll() {
        ErpCrawlCfgDTO cfg = loadConfig();
        String cookie = fetchCookie(cfg);
        crawlStockInCostAdjustment(cookie, cfg);
        crawlBillStockInPurchase(cookie, cfg);
        crawlBillPurchaseingApply(cookie, cfg);
    }

    @Override
    public void crawlStockInCostAdjustment() {
        ErpCrawlCfgDTO cfg = loadConfig();
        crawlStockInCostAdjustment(fetchCookie(cfg), cfg);
    }

    @Override
    public void crawlBillStockInPurchase() {
        ErpCrawlCfgDTO cfg = loadConfig();
        crawlBillStockInPurchase(fetchCookie(cfg), cfg);
    }

    @Override
    public void crawlBillPurchaseingApply() {
        ErpCrawlCfgDTO cfg = loadConfig();
        crawlBillPurchaseingApply(fetchCookie(cfg), cfg);
    }

    /**
     * 读取ERP爬取配置（对象类字典）
     *
     * @return 爬取配置
     */
    private ErpCrawlCfgDTO loadConfig() {
        String value = customDictService.getValue(SfBizDictGlobalConstant.ERP_CRAWL_CFG);
        if (StrUtil.isBlank(value)) {
            throw new IllegalStateException("自定义字典[" + SfBizDictGlobalConstant.ERP_CRAWL_CFG + "]未配置，无法执行ERP数据爬取");
        }
        ErpCrawlCfgDTO cfg = JacksonUtil.parseObject(value, ErpCrawlCfgDTO.class);
        if (cfg == null) {
            throw new IllegalStateException("自定义字典[" + SfBizDictGlobalConstant.ERP_CRAWL_CFG + "]格式错误，必须为JSON对象，字典值:" + StrUtil.maxLength(value, 500));
        }
        if (StrUtil.isBlank(cfg.getRequestUrl())) {
            throw new IllegalStateException("自定义字典[" + SfBizDictGlobalConstant.ERP_CRAWL_CFG + "]的requestUrl未配置，无法获取ERP Cookie");
        }
        if (StrUtil.isBlank(cfg.getBaseUrl())) {
            cfg.setBaseUrl(DEFAULT_BASE_URL);
        }
        return cfg;
    }

    /**
     * 调用内部服务换取 ERP 登录态 Cookie
     *
     * @param cfg 爬取配置
     * @return Cookie 报文
     */
    private String fetchCookie(ErpCrawlCfgDTO cfg) {
        String requestUrl = cfg.getRequestUrl();
        String response;
        try {
            response = ErpHttpUtil.postJson(requestUrl, "{}");
        } catch (Exception e) {
            throw new IllegalStateException("请求ERP Cookie失败，地址:" + requestUrl + "，原因:" + e.getMessage(), e);
        }
        ErpCookieDTO cookieDTO = JacksonUtil.parseObject(response, ErpCookieDTO.class);
        if (cookieDTO == null || cookieDTO.getCode() == null || cookieDTO.getCode() != 0) {
            throw new IllegalStateException("获取ERP Cookie失败，地址:" + requestUrl + "，报文:" + StrUtil.maxLength(response, 500));
        }
        if (StrUtil.isBlank(cookieDTO.getData())) {
            throw new IllegalStateException("获取ERP Cookie失败，Cookie为空，地址:" + requestUrl);
        }
        // 内部服务返回的是 Cookie 变更序列，需归一化为最终 Cookie 后再透传给 ERP
        String cookie = ErpCookieUtil.normalize(cookieDTO.getData());
        if (StrUtil.isBlank(cookie)) {
            throw new IllegalStateException("获取ERP Cookie失败，归一化后Cookie为空，地址:" + requestUrl + "，原始报文:" + StrUtil.maxLength(cookieDTO.getData(), 500));
        }
        log.info("获取ERP Cookie成功，地址:{}", requestUrl);
        return cookie;
    }

    /**
     * 爬取入库成本调整单
     *
     * @param cookie 登录态 Cookie
     * @param cfg    爬取配置
     */
    private void crawlStockInCostAdjustment(String cookie, ErpCrawlCfgDTO cfg) {
        long start = System.currentTimeMillis();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("keyword_is_detail", "0");
        List<Map<String, String>> rows = fetchRows(cookie, STOCK_IN_COST_ADJUSTMENT_PATH, form, cfg);
        List<ErpStockInCostAdjustment> list = new ArrayList<>(rows.size());
        for (Map<String, String> row : rows) {
            ErpStockInCostAdjustment entity = toStockInCostAdjustment(row);
            if (entity != null) {
                list.add(entity);
            }
        }
        if (!list.isEmpty()) {
            stockInCostAdjustmentMapper.batchUpsert(list);
        }
        log.info("入库成本调整单爬取完成，接口返回{}条，有效入库{}条，耗时{}ms", rows.size(), list.size(), System.currentTimeMillis() - start);
    }

    /**
     * 爬取采购入库单
     *
     * @param cookie 登录态 Cookie
     * @param cfg    爬取配置
     */
    private void crawlBillStockInPurchase(String cookie, ErpCrawlCfgDTO cfg) {
        long start = System.currentTimeMillis();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("filter", buildBillDateFilter());
        form.put("filter_detail", "{}");
        form.put("keyword_is_detail", "0");
        form.put("sum_col", "[\"bill_qty\",\"bill_amount\",\"tax_bill_amount\",\"no_confirm_amount\"]");
        form.put("show_total", "1");
        List<Map<String, String>> rows = fetchRows(cookie, BILL_STOCK_IN_PURCHASE_PATH, form, cfg);
        List<ErpBillStockInPurchase> list = new ArrayList<>(rows.size());
        for (Map<String, String> row : rows) {
            ErpBillStockInPurchase entity = toBillStockInPurchase(row);
            if (entity != null) {
                list.add(entity);
            }
        }
        if (!list.isEmpty()) {
            billStockInPurchaseMapper.batchUpsert(list);
        }
        log.info("采购入库单爬取完成，接口返回{}条，有效入库{}条，耗时{}ms", rows.size(), list.size(), System.currentTimeMillis() - start);
    }

    /**
     * 爬取采购申请单（列表接口返回明细行级数据，同一单据多行重复返回表头，此处按单据去重后入库）
     *
     * @param cookie 登录态 Cookie
     * @param cfg    爬取配置
     */
    private void crawlBillPurchaseingApply(String cookie, ErpCrawlCfgDTO cfg) {
        long start = System.currentTimeMillis();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("filter", buildBillDateFilter());
        form.put("filter_detail", "{}");
        // 该接口按明细行返回，keyword_is_detail=1
        form.put("keyword_is_detail", "1");
        form.put("sum_col", "{\"entry1\":[\"usually_qty\",\"qty\"]}");
        form.put("show_total", "1");
        List<Map<String, String>> rows = fetchRows(cookie, BILL_PURCHASEING_APPLY_PATH, form, cfg);
        Map<Long, ErpBillPurchaseingApply> billMap = new LinkedHashMap<>();
        for (Map<String, String> row : rows) {
            ErpBillPurchaseingApply entity = toBillPurchaseingApply(row);
            if (entity != null) {
                billMap.putIfAbsent(entity.getId(), entity);
            }
        }
        List<ErpBillPurchaseingApply> list = new ArrayList<>(billMap.values());
        if (!list.isEmpty()) {
            billPurchaseingApplyMapper.batchUpsert(list);
        }
        log.info("采购申请单爬取完成，接口返回{}条明细，有效单据{}条，耗时{}ms", rows.size(), list.size(), System.currentTimeMillis() - start);
    }

    /**
     * 构造单据日期区间过滤条件（默认最近3天）
     *
     * @return 过滤条件报文
     */
    private String buildBillDateFilter() {
        LocalDate today = LocalDate.now();
        String startDate = today.minusYears(CRAWL_START_OFFSET_DAYS).toString();
        String endDate = today.toString();
        return "[{\"val\":[{\"name\":\"bill_date\",\"val\":{\"range\":\"custom\",\"start\":\""
                + startDate + "\",\"end\":\"" + endDate + "\"},\"action\":\"date_range\"}],\"relation\":\"OR\"}]";
    }

    /**
     * 分页拉取列表数据
     *
     * @param cookie 登录态 Cookie
     * @param path   接口路径
     * @param form   基础表单参数
     * @param cfg    爬取配置
     * @return 列表数据
     */
    private List<Map<String, String>> fetchRows(String cookie, String path, Map<String, String> form, ErpCrawlCfgDTO cfg) {
        String url = buildUrl(path, cfg);
        List<Map<String, String>> all = new ArrayList<>();
        int page = 1;
        while (page <= MAX_PAGES) {
            Map<String, String> pageForm = new LinkedHashMap<>(form);
            pageForm.put("page", String.valueOf(page));
            pageForm.put("rows", String.valueOf(PAGE_SIZE));
            String response;
            try {
                response = ErpHttpUtil.postForm(url, pageForm, cookie);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("请求ERP列表接口被中断，地址:" + url, e);
            } catch (Exception e) {
                throw new IllegalStateException("请求ERP列表接口失败，地址:" + url + "，原因:" + e.getMessage(), e);
            }
            JsonNode root;
            try {
                root = ObjectMapperSingleton.getInstance().readTree(response);
            } catch (Exception e) {
                throw new IllegalStateException("解析ERP列表接口报文失败，地址:" + url + "，报文:" + StrUtil.maxLength(response, 500), e);
            }
            // ERP 业务错误（如未登录）返回 ret != 0 且无 rows 数据，需直接抛错，避免静默爬取到 0 条
            JsonNode retNode = root.path("ret");
            if (retNode.isNumber() && retNode.asInt() != 0) {
                throw new IllegalStateException("ERP列表接口返回业务错误，地址:" + url + "，ret:" + retNode.asInt() + "，msg:" + root.path("msg").asText("") + "，报文:" + StrUtil.maxLength(response, 500));
            }
            JsonNode rowsNode = root.path("rows");
            if (rowsNode.isMissingNode() || rowsNode.isNull()) {
                rowsNode = root.path("data").path("rows");
            }
            if (rowsNode.isMissingNode() || rowsNode.isNull()) {
                log.warn("ERP列表接口未返回rows数据，地址:{}，报文:{}", url, StrUtil.maxLength(response, 500));
                break;
            }
            for (JsonNode rowNode : rowsNode) {
                all.add(toRowMap(rowNode));
            }
            if (rowsNode.size() < PAGE_SIZE) {
                break;
            }
            page++;
        }
        return all;
    }

    /**
     * 拼接 ERP 完整请求地址
     *
     * @param path 接口路径
     * @param cfg  爬取配置
     * @return 完整地址
     */
    private String buildUrl(String path, ErpCrawlCfgDTO cfg) {
        String baseUrl = StrUtil.removeSuffix(cfg.getBaseUrl().trim(), "/");
        return baseUrl + path;
    }

    /**
     * 行数据转 Map
     *
     * @param rowNode 行节点
     * @return 行数据
     */
    private Map<String, String> toRowMap(JsonNode rowNode) {
        Map<String, String> row = new LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = rowNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            JsonNode value = field.getValue();
            row.put(field.getKey(), value.isNull() ? null : value.asText());
        }
        return row;
    }

    /**
     * 行数据转入库成本调整单
     *
     * @param row 行数据
     * @return 单据，缺少主键时返回 null
     */
    private ErpStockInCostAdjustment toStockInCostAdjustment(Map<String, String> row) {
        Long id = parseLong(firstNotBlank(row.get("id"), row.get("data_id")));
        if (id == null) {
            log.warn("入库成本调整单缺少数据ID，已跳过");
            return null;
        }
        ErpStockInCostAdjustment entity = new ErpStockInCostAdjustment();
        entity.setId(id);
        entity.setBillNo(row.get("bill_no"));
        entity.setBillAmount(parseDecimal(row.get("bill_amount")));
        entity.setBillDate(parseLong(row.get("bill_date")));
        entity.setBillStatusName(row.get("bill_status_name"));
        entity.setVoucherStatusName(row.get("voucher_status_name"));
        entity.setBuilderName(row.get("builder_name"));
        entity.setBuilderId(parseLong(row.get("builder_id")));
        entity.setStockName(row.get("stock_name"));
        entity.setSourceBillNo(row.get("source_bill_no"));
        entity.setUd97306ProjectName(row.get("ud_97306_project_name"));
        entity.setUd97306XiangmuId(row.get("ud_97306_xiangmu_id"));
        entity.setUd97306AccountName(row.get("ud_97306_account_name"));
        entity.setNote(row.get("note"));
        entity.setPrintCount(parseInteger(row.get("print_count")));
        entity.setBillStatus(row.get("bill_status"));
        entity.setCompanyId(parseLong(row.get("company_id")));
        entity.setDataId(parseLong(row.get("data_id")));
        entity.setAddViewKey(row.get("add_view_key"));
        entity.setViewKey(row.get("view_key"));
        entity.setSourceObjectKey(row.get("source_object_key"));
        entity.setSourceRuleKey(row.get("source_rule_key"));
        entity.setDetailViewKey(row.get("detail_view_key"));
        entity.setObjectKey(row.get("object_key"));
        return entity;
    }

    /**
     * 行数据转采购入库单
     *
     * @param row 行数据
     * @return 单据，缺少主键时返回 null
     */
    private ErpBillStockInPurchase toBillStockInPurchase(Map<String, String> row) {
        Long id = parseLong(firstNotBlank(row.get("id"), row.get("data_id")));
        if (id == null) {
            log.warn("采购入库单缺少数据ID，已跳过");
            return null;
        }
        ErpBillStockInPurchase entity = new ErpBillStockInPurchase();
        entity.setId(id);
        entity.setBillDate(parseLong(row.get("bill_date")));
        entity.setBillNo(row.get("bill_no"));
        entity.setBuilderName(row.get("builder_name"));
        entity.setPurchaserName(row.get("purchaser_name"));
        entity.setBillStatusName(row.get("bill_status_name"));
        entity.setVoucherStatusName(row.get("voucher_status_name"));
        entity.setSupplierName(row.get("supplier_name"));
        entity.setUd97306ProjectName(row.get("ud_97306_project_name"));
        entity.setUd97306XiangmuId(row.get("ud_97306_xiangmu_id"));
        entity.setUd97306AccountName(row.get("ud_97306_account_name"));
        entity.setStockName(row.get("stock_name"));
        entity.setBillQty(parseDecimal(row.get("bill_qty")));
        entity.setUd97306Hongchong(row.get("ud_97306_hongchong"));
        entity.setCurrencyName(row.get("currency_name"));
        entity.setNoConfirmAmount(parseDecimal(row.get("no_confirm_amount")));
        entity.setConfirmAmount(parseDecimal(row.get("confirm_amount")));
        entity.setSourceBillNo(row.get("source_bill_no"));
        entity.setNote(row.get("note"));
        entity.setPrintCount(parseInteger(row.get("print_count")));
        entity.setUd97306AccountNumber(row.get("ud_97306_account_number"));
        entity.setUd97306AccountId(parseLong(row.get("ud_97306_account_id")));
        entity.setUd97306ProjectId(parseLong(row.get("ud_97306_project_id")));
        entity.setUd97306HetongNum(row.get("ud_97306_hetongNum"));
        entity.setDataId(parseLong(row.get("data_id")));
        entity.setDetailViewKey(row.get("detail_view_key"));
        entity.setObjectKey(row.get("object_key"));
        return entity;
    }

    /**
     * 行数据转采购申请单（列表接口按明细行返回，表头字段带 header_ 前缀）
     *
     * @param row 行数据
     * @return 单据，缺少主键时返回 null
     */
    private ErpBillPurchaseingApply toBillPurchaseingApply(Map<String, String> row) {
        Long id = parseLong(firstNotBlank(row.get("header_id"), row.get("data_id")));
        if (id == null) {
            log.warn("采购申请单缺少数据ID，已跳过");
            return null;
        }
        ErpBillPurchaseingApply entity = new ErpBillPurchaseingApply();
        entity.setId(id);
        entity.setBillDate(parseLong(row.get("header_bill_date")));
        entity.setBillNo(row.get("header_bill_no"));
        entity.setNumberRuleTypeName(row.get("header_number_rule_type_name"));
        entity.setBillStatusName(row.get("header_bill_status_name"));
        entity.setBillStatus(row.get("header_bill_status"));
        entity.setPurchaseStatusName(row.get("header_purchase_status_name"));
        entity.setCloseStatusName(row.get("header_close_status_name"));
        entity.setBuilderName(row.get("header_builder_name"));
        entity.setApplierName(row.get("header_applier_name"));
        entity.setApplyDpetName(row.get("header_apply_dpet_name"));
        entity.setCurrencyKey(row.get("header_currency_key"));
        entity.setPrintCount(parseInteger(row.get("header_print_count")));
        entity.setPurchaseQty(parseDecimal(row.get("header_purchase_qty")));
        entity.setBillQty(parseDecimal(row.get("header_bill_qty")));
        entity.setUd97306ProjectName(row.get("header_ud_97306_project_name"));
        entity.setUd97306AccountName(row.get("header_ud_97306_account_name"));
        entity.setUd97306Tongyongwuzi(row.get("header_ud_97306_tongyongwuzi"));
        entity.setUd97306Yewuleixing(row.get("header_ud_97306_yewuleixing"));
        entity.setUd97306Lingxingcaigou(row.get("header_ud_97306_lingxingcaigou"));
        entity.setUd97306Yanfawuzi(row.get("header_ud_97306_yanfawuzi"));
        entity.setDataId(parseLong(firstNotBlank(row.get("header_id"), row.get("data_id"))));
        entity.setDetailViewKey(firstNotBlank(row.get("header_detail_view_key"), row.get("detail_view_key")));
        entity.setObjectKey(firstNotBlank(row.get("header_object_key"), row.get("object_key")));
        entity.setAddViewKey(firstNotBlank(row.get("header_add_view_key"), row.get("add_view_key")));
        return entity;
    }

    private static String firstNotBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private static Long parseLong(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            log.warn("字段值无法解析为数字:{}", value);
            return null;
        }
    }

    private static Integer parseInteger(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("字段值无法解析为整数:{}", value);
            return null;
        }
    }

    private static BigDecimal parseDecimal(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            log.warn("字段值无法解析为金额:{}", value);
            return null;
        }
    }

}
