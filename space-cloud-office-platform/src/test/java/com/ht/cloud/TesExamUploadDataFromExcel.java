package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.ht.cloud.enums.ExamQuestionBankDifficultyLevelEnum;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.exam.ExamQuestionBankImportDTO;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.service.IBExamQuestionService;
import com.ht.cloud.service.IBLevelDictService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ExcelUtils;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    @Test
    public void testUploadBankData() {
        // 指定Excel文件路径
        String filePath = "D:\\questionBank\\题库明细xlsx.xlsx";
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
                Long createUserId = Objects.nonNull(userNameToIdMap.get(dto.getPublisher())) ? userNameToIdMap.get(dto.getPublisher()).getId() : null;
                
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
}
