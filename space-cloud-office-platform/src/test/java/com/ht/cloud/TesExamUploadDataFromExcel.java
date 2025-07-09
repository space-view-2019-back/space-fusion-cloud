package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.ht.cloud.enums.ExamQuestionBankDifficultyLevelEnum;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.exam.ExamAnswerEssayDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerFillBlankDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerJudgmentDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerMultipleChoiceDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerSingleChoiceDTO;
import com.ht.cloud.model.dto.exam.ExamQuestionBankImportDTO;
import com.ht.cloud.model.dto.exam.QuestionImportDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionAnswerDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionOptionDTO;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.service.IBExamQuestionService;
import com.ht.cloud.service.IBLevelDictService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ExamAnswerUtil;
import com.ht.cloud.utils.ExcelUtils;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.time.format.DateTimeFormatter;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TesExamUploadDataFromExcel {

    @Autowired
    private IBExamQuestionBankService examQuestionBankService;

    @Autowired
    private IBExamQuestionService examQuestionService;
    
    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 生成题库分类数据
     */
    @Test
    public void testUploadBankCategoryData() {
        // 查询是否已存在题库分类
        List<BLevelDict> existingCategories = levelDictService.lambdaQuery()
                .eq(BLevelDict::getDictType, LevelDictTypeEnum.QUESTION_BANK)
                .eq(BLevelDict::isDelete, false)
                .list();
        
        if (!existingCategories.isEmpty()) {
            log.info("已存在 {} 个题库分类，将跳过已存在的分类", existingCategories.size());
        }
        
        // 创建题库分类数据
        List<String> categoryNames = Arrays.asList(
                "默认分类", 
                "质量类", 
                "安全类", 
                "保密类", 
                "制度类", 
                "静电防护类", 
                "AIT工程部题库",
                "总体设计部题库", 
                "产品中心题库", 
                "其他题库", 
                "新员工公司级题库"
        );
        
        // 题库分类添加时间 (图片中显示的时间)
        Map<String, String> addTimeMap = new HashMap<>();
        addTimeMap.put("默认分类", "2022-04-07 16:28");
        addTimeMap.put("质量类", "2021-07-27 17:25");
        addTimeMap.put("安全类", "2021-08-25 16:00");
        addTimeMap.put("保密类", "2021-08-25 16:01");
        addTimeMap.put("制度类", "2021-08-25 16:01");
        addTimeMap.put("静电防护类", "2021-08-25 16:02");
        addTimeMap.put("AIT工程部题库", "2021-08-25 16:03");
        addTimeMap.put("总体设计部题库", "2021-08-25 16:03");
        addTimeMap.put("产品中心题库", "2021-08-25 16:04");
        addTimeMap.put("其他题库", "2021-08-25 16:04");
        addTimeMap.put("新员工公司级题库", "2022-05-16 16:59");
        
        // 收集已存在的分类名称
        Set<String> existingNames = existingCategories.stream()
                .map(BLevelDict::getName)
                .collect(Collectors.toSet());
        
        // 添加新分类
        List<BLevelDict> newCategories = new ArrayList<>();
        int categoryIndex = 0;
        
        for (String categoryName : categoryNames) {
            if (existingNames.contains(categoryName)) {
                log.info("分类 '{}' 已存在，跳过创建", categoryName);
                continue;
            }
            
            categoryIndex++;
            BLevelDict category = new BLevelDict();
            category.setName(categoryName);
            category.setDictType(LevelDictTypeEnum.QUESTION_BANK);
            category.setParentId(0L); // 顶级分类
            category.setSort(categoryIndex);
            category.setLevel(1); // 一级分类
            category.setDelete(false);
            
            // 设置添加时间
            if (addTimeMap.containsKey(categoryName)) {
                try {
                    LocalDateTime createTime = LocalDateTime.parse(
                            addTimeMap.get(categoryName), 
                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                    );
                    category.setCreateAt(createTime);
                } catch (Exception e) {
                    category.setCreateAt(LocalDateTime.now());
                }
            } else {
                category.setCreateAt(LocalDateTime.now());
            }
            
            // 设置默认创建人ID (实际中应该使用登录用户ID)
            category.setCreateBy(1L);
            
            newCategories.add(category);
        }
        
        // 批量保存分类
        if (!newCategories.isEmpty()) {
            boolean success = levelDictService.saveBatch(newCategories);
            if (success) {
                log.info("成功添加 {} 个题库分类", newCategories.size());
            } else {
                log.error("添加题库分类失败");
            }
        } else {
            log.info("没有新的分类需要添加");
        }
    }

    /**
     * 解析并导入题库数据
     */
    @Test
    public void testUploadBankData() {
        // 指定Excel文件路径
        String filePath = "D:\\upload\\audio\\考试导出\\题库\\题库明细.xlsx";
        File excelFile = new File(filePath);
        
        if (!excelFile.exists()) {
            log.error("Excel文件不存在：{}", filePath);
            return;
        }
        
        try (FileInputStream inputStream = new FileInputStream(excelFile);
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {
            
            // 读取Excel数据
            List<ExamQuestionBankImportDTO> dataList = ExcelUtils.readerSheetData(
                    reader,
                    "题库明细", // 假设数据在Sheet1中，如果不是请修改
                    ExamQuestionBankImportDTO.class
            );
            
            if (CollectionUtil.isEmpty(dataList)) {
                log.error("导入的Excel数据为空");
                return;
            }
            
            log.info("成功读取题库数据，共 {} 条记录", dataList.size());
            
            // 获取题目分类信息
            List<BLevelDict> categoryList = levelDictService.lambdaQuery()
                    .eq(BLevelDict::isDelete, false)
                    .eq(BLevelDict::getDictType, LevelDictTypeEnum.QUESTION_BANK)
                    .list();
            
            // 创建分类名称到ID的映射
            Map<String, Long> categoryMap = new HashMap<>();
            for (BLevelDict category : categoryList) {
                categoryMap.put(category.getName(), category.getId());
            }

            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            // 转换userBasicInfoVoMap获取人名对应的userId
            List<UserBasicInfoVo> userBasicInfoVoList = userBasicInfoVoMap.entrySet().stream().map(entry -> entry.getValue()).collect(Collectors.toList());
            Map<String, UserBasicInfoVo> userNameToIdMap = userBasicInfoVoList.stream().collect(Collectors.toMap(UserBasicInfoVo::getNickname, Function.identity()));
            
            // 转换成实体并保存
            List<BExamQuestionBank> bankList = new ArrayList<>();
            
            for (int i = 0; i < dataList.size(); i++) {
                ExamQuestionBankImportDTO dto = dataList.get(i);
                
                // 数据校验
                if (StrUtil.isBlank(dto.getName())) {
                    log.error("第 {} 行数据题库名称不能为空", i + 2);
                    continue;
                }
                
                // 查找分类ID
                Long categoryId = categoryMap.get(dto.getCategoryName());
                if (categoryId == null) {
                    log.error("第 {} 行数据题目分类 '{}' 不存在", i + 2, dto.getCategoryName());
                    // 使用默认分类或创建新分类
                    if (!categoryList.isEmpty()) {
                        categoryId = categoryList.get(0).getId();
                    } else {
                        log.error("系统中没有可用的题库分类");
                        continue;
                    }
                }
                
                // 检查题库名称是否已存在
                BExamQuestionBank existingBank = examQuestionBankService.lambdaQuery()
                        .eq(BExamQuestionBank::getName, dto.getName())
                        .eq(BExamQuestionBank::getDeleteFlag, false)
                        .one();
                
                if (existingBank != null) {
                    log.warn("题库 '{}' 已存在，将跳过", dto.getName());
                    continue;
                }
                
                // 设置一个默认的创建者ID，在实际应用中这应该是当前登录用户的ID
                Long createUserId = Objects.nonNull(userNameToIdMap.get(dto.getPublisher())) ? userNameToIdMap.get(dto.getPublisher()).getId() : 1L;
                
                // 转换成实体
                BExamQuestionBank bank = dto.transEty(categoryId, createUserId);
                
                // 设置难易程度（示例中设置为一般）
                bank.setDifficultyLevel(ExamQuestionBankDifficultyLevelEnum.COMMONLY_EASY);
                
                bankList.add(bank);
            }
            
            // 批量保存题库
            if (!bankList.isEmpty()) {
                boolean success = examQuestionBankService.saveBatch(bankList);
                if (success) {
                    log.info("成功导入 {} 个题库", bankList.size());
                } else {
                    log.error("保存题库失败");
                }
            } else {
                log.warn("没有有效的题库数据需要导入");
            }
            
        } catch (IOException e) {
            log.error("文件读取失败", e);
        } catch (Exception e) {
            log.error("数据处理异常", e);
        }
    }

    /**
     * 解析并导入考题数据
     */
    @Test
    public void testUploadQuestionData() {
        // 1. 获取数据库中所有题库信息
        List<BExamQuestionBank> bankList = examQuestionBankService.lambdaQuery()
                .eq(BExamQuestionBank::getDeleteFlag, false)
                .list();
        
        if (CollectionUtil.isEmpty(bankList)) {
            log.error("数据库中没有可用的题库信息");
            return;
        }
        
        log.info("获取到 {} 个题库信息", bankList.size());
        
        // 2. 获取D盘中question文件夹下的所有子文件夹
        File questionRootDir = new File("D:\\upload\\audio\\考试导出\\考题");
        if (!questionRootDir.exists() || !questionRootDir.isDirectory()) {
            log.error("题目文件夹不存在：{}", questionRootDir.getAbsolutePath());
            return;
        }
        
        File[] bankDirs = questionRootDir.listFiles(File::isDirectory);
        if (bankDirs == null || bankDirs.length == 0) {
            log.error("题目文件夹下没有子文件夹");
            return;
        }
        
        // 记录处理的题目总数
        int totalQuestions = 0;
        
        // 3. 遍历题库，匹配文件夹并处理题目
        for (BExamQuestionBank bank : bankList) {
            String bankName = bank.getName();
            Long bankId = bank.getId();
            
            // 查找匹配的文件夹
            File matchedDir = null;
            for (File dir : bankDirs) {
                if (dir.getName().equals(bankName)) {
                    matchedDir = dir;
                    break;
                }
            }
            
            if (matchedDir == null) {
                log.warn("未找到与题库 '{}' 匹配的文件夹", bankName);
                continue;
            }
            
            // 获取文件夹中的Excel文件
            File[] excelFiles = matchedDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".xlsx") || name.toLowerCase().endsWith(".xls"));
            if (excelFiles == null || excelFiles.length == 0) {
                log.warn("题库 '{}' 对应的文件夹中没有Excel文件", bankName);
                continue;
            }
            
            // 取第一个Excel文件
            File excelFile = excelFiles[0];
            log.info("处理题库 '{}' 的题目文件：{}", bankName, excelFile.getName());
            
            try (FileInputStream inputStream = new FileInputStream(excelFile);
                 ExcelReader reader = ExcelUtil.getReader(inputStream)) {
                
                // 设置是否跳过空行
                reader.setIgnoreEmptyRow(false);
                
                // 读取题目数据，尝试不同的sheet名称
                List<QuestionImportDTO> questionDataList = null;
                
                // 可能的sheet名称列表
                String[] possibleSheetNames = {"Worksheet","Sheet1", "题目", "题库", bankName};
                
                // 用于存储原始Excel数据
                List<List<Object>> rawExcelData = null;
                Map<Integer, String> headerMap = new HashMap<>();
                
                for (String sheetName : possibleSheetNames) {
                    try {
                        reader.setSheet(sheetName);
                        // 使用原始读取方式，获取所有内容，包括无列名数据
                        List<List<Object>> rawData = reader.read();
                        if (CollectionUtil.isNotEmpty(rawData) && rawData.size() > 1) {
                            // 获取表头
                            List<Object> headerRow = rawData.get(0);
                            // 记录表头中非空列的索引和列名
                            for (int i = 0; i < headerRow.size(); i++) {
                                Object header = headerRow.get(i);
                                if (header != null && !header.toString().trim().isEmpty()) {
                                    headerMap.put(i, header.toString());
                                }
                            }
                                
                            // 保存原始数据，用于后续处理
                            rawExcelData = rawData;
                                
                            // 使用自定义读取方式处理数据
                            log.info("成功从sheet '{}' 读取题目数据，包含表头 {} 列，实际数据 {} 行", 
                                     sheetName, headerMap.size(), rawData.size() - 1);
                                
                            // 使用标准方式读取映射数据
                            questionDataList = ExcelUtils.readerSheetData(reader, sheetName, QuestionImportDTO.class);
                            break;
                        }
                    } catch (Exception e) {
                        // 尝试下一个sheet名称
                        log.debug("无法从sheet '{}' 读取数据: {}", sheetName, e.getMessage());
                    }
                }
                
                if (CollectionUtil.isEmpty(questionDataList) || rawExcelData == null || rawExcelData.size() <= 1) {
                    log.warn("题库 '{}' 的题目数据为空或无法读取", bankName);
                    continue;
                }
                
                log.info("题库 '{}' 共读取到 {} 个题目", bankName, questionDataList.size());
                
                // 转换为题目实体对象
                List<BExamQuestion> examQuestionList = new ArrayList<>();
                
                // 遍历处理每个题目
                for (int rowIndex = 0; rowIndex < questionDataList.size(); rowIndex++) {
                    QuestionImportDTO dto = questionDataList.get(rowIndex);
                    
                    // 获取原始Excel中对应行的数据（注意表头占据第一行，所以索引需要+1）
                    List<Object> rawRowData = null;
                    if (rowIndex + 1 < rawExcelData.size()) {
                        rawRowData = rawExcelData.get(rowIndex + 1);
                    }
                    
                    // 检查是否存在无列名但有数据的单元格
                    boolean hasDataInNoHeaderColumn = false;
                    if (rawRowData != null) {
                        for (int cellIndex = 0; cellIndex < rawRowData.size(); cellIndex++) {
                            // 如果单元格不在有表头的列中，且有内容
                            if (!headerMap.containsKey(cellIndex)) {
                                Object cellValue = rawRowData.get(cellIndex);
                                if (cellValue != null && !cellValue.toString().trim().isEmpty()) {
                                    hasDataInNoHeaderColumn = true;
                                    log.warn("题库 '{}' 中第 {} 行第 {} 列存在无表头数据: {}，将跳过此行", 
                                            bankName, rowIndex + 2, cellIndex + 1, cellValue);
                                    break;
                                }
                            }
                        }
                    }
                    
                    // 如果存在无列名但有数据的单元格，跳过此行
                    if (hasDataInNoHeaderColumn) {
                        continue;
                    }
                    
                    // 数据校验
                    if (StrUtil.isBlank(dto.getTitle()) || dto.getQuestionType() == null) {
                        log.warn("题库 '{}' 中存在无效题目数据，标题或类型为空", bankName);
                        continue;
                    }
                    
                    try {
                        // 创建题目实体
                        BExamQuestion question = new BExamQuestion();
                        question.setBankId(bankId);
                        question.setTitle(dto.getTitle());
                        question.setType(dto.getQuestionType());
                        
                        // 设置分析字段
                        question.setAnalysis(dto.getAnalysis());
                        
                        // 处理选项
                        List<SaveExamQuestionOptionDTO> optionList = new ArrayList<>();
                        processOptions(dto, optionList);
                        question.setOptions(JacksonUtil.toJsonString(optionList));
                        
                        // 处理答案
                        SaveExamQuestionAnswerDTO answerDTO = new SaveExamQuestionAnswerDTO();
                        processAnswer(dto, answerDTO);
                        question.setAnswer(ExamAnswerUtil.makeAnswer(dto.getQuestionType(), answerDTO));
                        
                        // 设置其他属性
                        question.setCreateTime(LocalDateTime.now());
                        question.setUpdateTime(LocalDateTime.now());
                        question.setDeleteFlag(false);
                        // 设置一个默认用户ID，实际应用中应使用当前登录用户的ID
                        question.setCreateUserId(1L);
                        question.setUpdateUserId(1L);
                        
                        examQuestionList.add(question);
                    } catch (Exception e) {
                        log.error("处理题库 '{}' 的题目时发生错误: {}", bankName, e.getMessage());
                    }
                }
                
                // 批量保存题目
                if (CollectionUtil.isNotEmpty(examQuestionList)) {
                    try {
                        boolean success = examQuestionService.saveBatch(examQuestionList);
                        if (success) {
                            log.info("成功导入题库 '{}' 的 {} 个题目", bankName, examQuestionList.size());
                            totalQuestions += examQuestionList.size();
                        } else {
                            log.error("保存题库 '{}' 的题目数据失败", bankName);
                        }
                    } catch (Exception e) {
                        log.error("保存题库 '{}' 的题目数据时发生异常: {}", bankName, e.getMessage());
                    }
                }
                
            } catch (IOException e) {
                log.error("读取题库 '{}' 的Excel文件失败", bankName, e);
            }
        }
        
        log.info("题目导入完成，共导入 {} 个题目", totalQuestions);
    }
    
    /**
     * 处理题目选项
     */
    private void processOptions(QuestionImportDTO dto, List<SaveExamQuestionOptionDTO> optionList) {
        // 处理选项A
        if (StrUtil.isNotBlank(dto.getOptionA())) {
            SaveExamQuestionOptionDTO optionA = new SaveExamQuestionOptionDTO();
            optionA.setKey("A");
            optionA.setValue(dto.getOptionA());
            optionList.add(optionA);
        }

        // 处理选项B
        if (StrUtil.isNotBlank(dto.getOptionB())) {
            SaveExamQuestionOptionDTO optionB = new SaveExamQuestionOptionDTO();
            optionB.setKey("B");
            optionB.setValue(dto.getOptionB());
            optionList.add(optionB);
        }

        // 处理选项C
        if (StrUtil.isNotBlank(dto.getOptionC())) {
            SaveExamQuestionOptionDTO optionC = new SaveExamQuestionOptionDTO();
            optionC.setKey("C");
            optionC.setValue(dto.getOptionC());
            optionList.add(optionC);
        }

        // 处理选项D
        if (StrUtil.isNotBlank(dto.getOptionD())) {
            SaveExamQuestionOptionDTO optionD = new SaveExamQuestionOptionDTO();
            optionD.setKey("D");
            optionD.setValue(dto.getOptionD());
            optionList.add(optionD);
        }

        // 处理选项E
        if (StrUtil.isNotBlank(dto.getOptionE())) {
            SaveExamQuestionOptionDTO optionE = new SaveExamQuestionOptionDTO();
            optionE.setKey("E");
            optionE.setValue(dto.getOptionE());
            optionList.add(optionE);
        }

        // 处理选项F
        if (StrUtil.isNotBlank(dto.getOptionF())) {
            SaveExamQuestionOptionDTO optionF = new SaveExamQuestionOptionDTO();
            optionF.setKey("F");
            optionF.setValue(dto.getOptionF());
            optionList.add(optionF);
        }

        // 处理选项G
        if (StrUtil.isNotBlank(dto.getOptionG())) {
            SaveExamQuestionOptionDTO optionG = new SaveExamQuestionOptionDTO();
            optionG.setKey("G");
            optionG.setValue(dto.getOptionG());
            optionList.add(optionG);
        }

        // 处理选项H
        if (StrUtil.isNotBlank(dto.getOptionH())) {
            SaveExamQuestionOptionDTO optionH = new SaveExamQuestionOptionDTO();
            optionH.setKey("H");
            optionH.setValue(dto.getOptionH());
            optionList.add(optionH);
        }
    }
    
    /**
     * 处理题目答案
     */
    private void processAnswer(QuestionImportDTO dto, SaveExamQuestionAnswerDTO answerDTO) {
        ExamQuestionTypeEnum type = dto.getQuestionType();
        String answer = dto.getAnswer();
        
        if (type == null || StrUtil.isBlank(answer)) {
            return;
        }
        
        switch (type) {
            case SINGLE_CHOICE:
                // 单选题答案，如 "A"
                ExamAnswerSingleChoiceDTO singleChoiceAnswer = new ExamAnswerSingleChoiceDTO();
                singleChoiceAnswer.setAnswer(answer);
                answerDTO.setSingleChoiceAnswer(singleChoiceAnswer);
                break;
            case MULTIPLE_CHOICE:
                // 多选题答案，如 "ABC"
                ExamAnswerMultipleChoiceDTO multipleChoiceAnswer = new ExamAnswerMultipleChoiceDTO();
                List<String> multipleAnswer = new ArrayList<>();
                for (char c : answer.toCharArray()) {
                    multipleAnswer.add(String.valueOf(c));
                }
                multipleChoiceAnswer.setAnswer(multipleAnswer);
                answerDTO.setMultipleChoiceAnswer(multipleChoiceAnswer);
                break;
            case JUDGMENT:
                // 判断题答案，正确或错误
                ExamAnswerJudgmentDTO judgmentAnswer = new ExamAnswerJudgmentDTO();
                if ("A".equals(answer)||"正确".equals(answer) || "√".equals(answer) || "对".equals(answer) || "是".equals(answer) || "1".equals(answer)) {
                    judgmentAnswer.setAnswer("A");
                } else {
                    judgmentAnswer.setAnswer("B");
                }
                answerDTO.setJudgmentAnswer(judgmentAnswer);
                break;
            case FILL_BLANK:
                // 填空题答案，逗号分隔多个答案
                ExamAnswerFillBlankDTO fillBlankAnswer = new ExamAnswerFillBlankDTO();
                fillBlankAnswer.setAnswer(Arrays.asList(answer.split(",")));
                answerDTO.setFillBlankAnswer(fillBlankAnswer);
                break;
            case ESSAY:
                // 问答题答案
                ExamAnswerEssayDTO essayAnswer = new ExamAnswerEssayDTO();
                essayAnswer.setAnswer(answer);
                answerDTO.setEssayAnswer(essayAnswer);
                break;
            default:
                break;
        }
    }
}
