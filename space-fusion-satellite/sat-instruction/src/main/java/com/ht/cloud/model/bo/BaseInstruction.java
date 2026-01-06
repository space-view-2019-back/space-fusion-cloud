package com.ht.cloud.model.bo;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.entity.RDataBlockInstructionCategoryType;
import com.ht.cloud.model.entity.RTemplateBlockCategory;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import com.ht.cloud.model.enums.CustomBlockGenerateFormat;
import com.ht.cloud.model.enums.DataBlockValueType;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 公共指令类
 * @author: JiachengLai
 * @create: 2021-05-09
 **/
public abstract class BaseInstruction {

    /**
     * 生成直接指令
     *
     * @param directIns 直接指令码
     */
    public abstract String generateDirectInstructionFrame(String directIns);

    /**
     * 生成间接指令（遥控注入数据）
     *
     * @param indirectIns 间接指令码
     */
    public abstract String generateIndirectInstructionBlock(String indirectIns);

    /**
     * 生成间接指令（注入数据遥控帧格式）
     *
     * @param indirectIns 间接指令码
     */
    public abstract String generateIndirectInstructionFrame(String indirectIns);

    /**
     * 指令块转指令帧（用于前端页面自定义数据块或数据库中数据块发送）
     *
     * @param data 指令块
     */
    public abstract String generateRemoteControlFrame(String data);

    /**
     * 生成“遥控注入数据”
     *
     * @param channel 虚拟信道识别字(十六进制)
     * @param data    "遥控注入数据"中的数据域（十六进制）
     */
    public abstract String generateInstructionBlock(String channel, String data);

    /**
     * 根据指令模板生成模板指令
     *
     * @param blockCategories 指令模板对应的指令/数据块
     * @param startTime       任务开始时间
     * @param endTime         任务结束时间
     */
    public List<String> generateTemplateInstruction(List<BBlockCategory> blockCategories, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        /* 根据块类型组装指令块或数据块 */
        List<String> templateInstructionList = new ArrayList<>();
        blockCategories.forEach(blockCategory -> {
            BlockCategoryTypeEnum type = blockCategory.getType();
            String instruction;
            switch (type) {
                case INSTRUCTION_BLOCK: { // 程控指令块:
                    List<BInstructionBlockCategoryDetail> categoryDetails = blockCategory.getInstructionBlockCategoryDetailList();
                    categoryDetails.forEach(item -> item.setApplicationId(blockCategory.getApplicationId()));
                    Long applicationId = categoryDetails.getFirst().getApplicationId();
                    String appendColon = ObjectUtil.isNotNull(applicationId) ? (StrUtil.COLON + applicationId) : StrUtil.EMPTY;
                    instruction = (this.generateInstructionBlock(categoryDetails, startTime, endTime, idSelectedOptionMap) + appendColon);
                }
                break;
                case DATA_BLOCK: { // 程控数据块:
                    List<RDataBlockInstructionCategoryType> categoryTypes = blockCategory.getDataBlockInstructionCategoryTypeList();
                    categoryTypes.forEach(item -> item.setApplicationId(blockCategory.getApplicationId()));
                    instruction = this.generateDataBlock(categoryTypes, startTime, endTime, idSelectedOptionMap);
                }
                break;
                default:
                   throw new InvalidParamException("不存在的指令类型！");
            }
            templateInstructionList.add(instruction);
        });
        return templateInstructionList;
    }

    /**
     * 根据指令模板生成模板指令
     *
     * @param templateId 指令模板id
     * @param startTime  任务开始时间
     * @param endTime    任务结束时间
     */
    public List<String> generateTemplateInstruction(Long templateId, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        /* 获取块类型id */
        List<Long> blockCategoryIdList = ServiceUtil.instance.getTemplateBlockCategoryService().lambdaQuery()
                .eq(RTemplateBlockCategory::getInstructionTemplateId, templateId)
                .orderByAsc(RTemplateBlockCategory::getSort).list()
                .stream()
                .map(RTemplateBlockCategory::getBlockCategoryId)
                .collect(Collectors.toList());
        /* 获取对应的块类型，确保数组顺序与blockCategorySort一致 */
        List<BBlockCategory> blockCategories = new ArrayList<>();
        Map<Long, BBlockCategory> idBlockCategoryMap = ServiceUtil.instance.getBlockCategoryService().lambdaQuery().in(BBlockCategory::getId, blockCategoryIdList).list()
                .stream().collect(Collectors.toMap(BBlockCategory::getId, e -> e));
        blockCategoryIdList.forEach(blockCategoryId -> {
            blockCategories.add(idBlockCategoryMap.get(blockCategoryId));
        });
        /* 根据块类型组装指令块或数据块 */
        List<String> templateInstructionList = new ArrayList<>();
        blockCategories.forEach(blockCategory -> {
            Long categoryId = blockCategory.getId();
            String instruction;
            switch (blockCategory.getType()) {
                case INSTRUCTION_BLOCK: // 程控指令块:
                    instruction = this.generateInstructionBlock(categoryId, startTime, endTime, idSelectedOptionMap);
                    break;
                case DATA_BLOCK: // 程控数据块:
                    instruction = this.generateDataBlock(categoryId, startTime, endTime, idSelectedOptionMap);
                    break;
                default:
                   throw new InvalidParamException("不存在的指令类型！");
            }
            templateInstructionList.add(instruction);
        });
        return templateInstructionList;
    }

    /**
     * 根据指令模板和指令配置生成程控指令块（遥控注入数据）
     *
     * @param categoryId          块种类表id
     * @param startTime           任务开始时间
     * @param endTime             任务结束时间
     * @param idSelectedOptionMap key-b_instruction_block_category_detail表id value-用户的选项或输入值
     */
    public String generateInstructionBlock(Long categoryId, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        List<BInstructionBlockCategoryDetail> categoryDetails =
                ServiceUtil.instance.getInstructionBlockCategoryDetailService()
                        .lambdaQuery()
                        .eq(BInstructionBlockCategoryDetail::getCategoryId, categoryId)
                        .orderByAsc(BInstructionBlockCategoryDetail::getOffsetTimeType, BInstructionBlockCategoryDetail::getOffsetTime)
                        .list();

        return this.generateInstructionBlock(categoryDetails, startTime, endTime, idSelectedOptionMap);
    }

    /**
     * 根据指令模板和指令配置生成程控指令块（遥控注入数据）
     *
     * @param categoryDetails     指令块列表
     * @param startTime           任务开始时间
     * @param endTime             任务结束时间
     * @param idSelectedOptionMap key-b_instruction_block_category_detail表id value-用户的选项或输入值
     */
    public abstract String generateInstructionBlock(List<BInstructionBlockCategoryDetail> categoryDetails
            , LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap);

    /**
     * 生成程控数据块（遥控注入数据）
     *
     * @param instructionBlockContents 指令块内容List
     */
    public abstract String generateInstructionBlock(List<InstructionBlockContent> instructionBlockContents);

    /**
     * 根据UploadInstruction生成数据块
     */
    public abstract String generateDataBlock(UploadInstruction instruction);

    /**
     * 生成程控数据块（遥控注入数据）
     *
     * @param categoryId          块种类表id
     * @param startTime           任务开始时间
     * @param endTime             任务结束时间
     * @param idSelectedOptionMap key-b_instruction_block_category_detail表id value-用户的选项或输入值
     */
    public String generateDataBlock(Long categoryId, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        /* 获取数据块类型序列表内容 */
        List<RDataBlockInstructionCategoryType> categoryTypes =
                ServiceUtil.instance.getDataBlockInstructionCategoryTypeService()
                        .lambdaQuery()
                        .eq(RDataBlockInstructionCategoryType::getCategoryId, categoryId)
                        .orderByAsc(RDataBlockInstructionCategoryType::getSort)
                        .list();

        return this.generateDataBlock(categoryTypes, startTime, endTime, idSelectedOptionMap);
    }

    public abstract String generateDataBlock(List<RDataBlockInstructionCategoryType> categoryTypes, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap);

    /**
     * 生成程控数据块（遥控注入数据）
     *
     * @param typeIdContentMap key-typeId,value-对应数据块type内容List
     */
    public abstract String generateDataBlock(Map<Long, List<DataBlockContent>> typeIdContentMap);

    /**
     * 指令块内容内部类
     */
    @Data
    @AllArgsConstructor
    static class InstructionBlockContent {
        /**
         * 时间偏移量
         */
        private Long offsetTime;

        /**
         * 间接指令内容
         */
        private String instructionContent;
    }

    /**
     * 数据块内容内部类
     */
    @Data
    @AllArgsConstructor
    static class DataBlockContent {
        /**
         * 虚拟信道识别字
         */
        private String channelCode;

        /**
         * 时间偏移量
         */
        private Long offsetTime;

        /**
         * 程控数据块内容
         */
        private String content;

        /**
         * 数据块描述，这个字段目前只用在TMP系列的【4.5.4.6 载荷专用加长数据块格式上】，用来区分载荷A、载荷B
         */
        private String desc;

        /**
         * 数据块生成的格式，这个字段目前只用在TMP系列上
         */
        private CustomBlockGenerateFormat generateFormat;

        /**
         * 字段類型，用於數據庫組轉，这个字段目前只用在TMP系列上
         */
        private DataBlockValueType valueType;

        /**
         * 申请ID
         */
        @TableField(exist = false)
        private Long applicationId;

        public DataBlockContent(String channelCode, Long offsetTime, String content) {
            this.channelCode = channelCode;
            this.offsetTime = offsetTime;
            this.content = content;
        }

        public DataBlockContent(String channelCode, Long offsetTime, String content, String desc, CustomBlockGenerateFormat generateFormat) {
            this.channelCode = channelCode;
            this.offsetTime = offsetTime;
            this.content = content;
            this.desc = desc;
            this.generateFormat = generateFormat;
        }

        public DataBlockContent(String content, Long applicationId) {
            this.content = content;
            this.applicationId = applicationId;
        }
    }

}
