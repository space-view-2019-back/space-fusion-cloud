package com.ht.cloud.utils;


import com.openai.models.*;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

@Slf4j
public class AiToolsUtil {

    private static String MODEL_API_KEY = "sk-2e5068373f8b457eb3f83ffcb566112f";
    private static String MODEL_HTTP_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1";
    private static volatile OpenAIClient client;

    public static String callLAiModel(String userMessage, String systemMessage){
        OpenAIClient client = getOpenAIClient();
        // 创建聊天请求
        ChatCompletionCreateParams chatParams = ChatCompletionCreateParams.builder()
                .addSystemMessage(systemMessage)
                .addUserMessage(userMessage)
                .model("qwen-long")
                .build();
        try {
            log.info("开始调用AI,生成规则JSON");
            ChatCompletion chatCompletion = client.chat().completions().create(chatParams);
            return  chatCompletion.choices().getFirst().message().content().orElse(StrUtil.EMPTY);
        } catch (Exception e) {
            log.error(e.getMessage());
            return StrUtil.EMPTY;
        }finally {
            log.info("调用AI【结束】");
        }
    }

    @NotNull
    private static OpenAIClient getOpenAIClient() {
        if (client == null) {
            synchronized (AiToolsUtil.class) {
                if (client == null) {
                    client = OpenAIOkHttpClient.builder()
                            .apiKey(MODEL_API_KEY)
                            .baseUrl(MODEL_HTTP_URL)
                            .build();
                }
            }
        }
        return client;
    }

    public static void main(String[] args) {
        String systemMessage = "请根据我提供的文本内容，自动提取参数信息，并生成合法 JSON 对象。\n" +
                "\n" +
                "【任务目标】\n" +
                "从文本中的标题、正文说明和表格中提取信息，输出如下 JSON 格式：\n" +
                "\n" +
                "{\n" +
                "  \"title\": \"\",\n" +
                "  \"contentSummary\": \"\",\n" +
                "  \"codeList\": [\n" +
                "    {\n" +
                "      \"paraCode\": \"\",\n" +
                "      \"type\": 1,\n" +
                "      \"rang\": \"\"\n" +
                "    }\n" +
                "  ]\n" +
                "}\n" +
                "\n" +
                "【字段说明】\n" +
                "\n" +
                "1. title\n" +
                "- 提取文本的标题。\n" +
                "- 通常是正文开头带有章节编号的标题，例如“6 热控分系统健康评估”。\n" +
                "- 输出时去掉章节编号，只保留标题正文，例如“热控分系统健康评估”。\n" +
                "\n" +
                "2. contentSummary\n" +
                "- 提取正文摘要。\n" +
                "- 通常取标题之后、表格之前的第二段至第三段说明文字。\n" +
                "- 不要包含表格标题、表头、表格数据。\n" +
                "- 保持原文主要含义，可适当合并为一段。\n" +
                "\n" +
                "3. codeList\n" +
                "- 从表格中逐行提取有效参数。\n" +
                "- 每个参数生成一个对象。\n" +
                "- 保持参数在原表格中的顺序。\n" +
                "\n" +
                "【表格识别规则】\n" +
                "\n" +
                "1. 文本中出现“序号”后的内容通常为表格。\n" +
                "2. 表格第 1 行或第 1-2 行可能是标题行或复合表头，请自动识别并忽略。\n" +
                "3. 不要提取以下内容：\n" +
                "- 空行\n" +
                "- 标题行\n" +
                "- 表头行\n" +
                "- 单位说明行\n" +
                "- 表格说明文字\n" +
                "- 备注性说明行\n" +
                "\n" +
                "【表格字段说明】\n" +
                "\n" +
                "表格字段通常包括但不限于：\n" +
                "- 参数代号\n" +
                "- 参数名称\n" +
                "- 正常范围\n" +
                "- 正常范围上限\n" +
                "- 正常范围下限\n" +
                "- 遥测值\n" +
                "- 状态值\n" +
                "- 结论\n" +
                "- 备注\n" +
                "\n" +
                "其中：\n" +
                "- paraCode：提取参数代号，例如 NS001、NH008、XH054、TA1、TB13。\n" +
                "- type：判断参数类型。\n" +
                "- rang：仅当 type = 1 时输出。\n" +
                "\n" +
                "【参数类型判断规则】\n" +
                "\n" +
                "type 取值规则如下：\n" +
                "\n" +
                "1. type = 1：区间类参数\n" +
                "适用于有明确数值正常范围的参数，例如：\n" +
                "- 电压\n" +
                "- 电流\n" +
                "- 温度\n" +
                "- 压力\n" +
                "- 转速\n" +
                "- 功率\n" +
                "- 频率\n" +
                "- 角度\n" +
                "- 其他具有上下限的连续数值型参数\n" +
                "\n" +
                "判断条件：\n" +
                "- 正常范围为明确数值区间，例如 “-5~+35”、“0～3.5”、“10 ~ +40”。\n" +
                "- 或正常范围拆分为“下限”和“上限”两列。\n" +
                "\n" +
                "输出要求：\n" +
                "- 必须输出 rang 字段。\n" +
                "- rang 格式为：`\"下限~上限\"`。\n" +
                "- 去掉单位，例如 V、A、℃、Hz、rpm 等。\n" +
                "- 去掉正号“+”。\n" +
                "- 去掉多余空格。\n" +
                "- 示例：\n" +
                "  - “-5~+35” 输出 `\"rang\": \"-5~35\"`\n" +
                "  - “10 ~ + 40” 输出 `\"rang\": \"10~40\"`\n" +
                "  - 上限为 3.5、下限为 0，输出 `\"rang\": \"0~3.5\"`\n" +
                "\n" +
                "2. type = 2：计数类参数\n" +
                "适用于次数、计数、数量、累计值等参数，例如：\n" +
                "- 开机次数\n" +
                "- 重启次数\n" +
                "- 故障次数\n" +
                "- 累计时间\n" +
                "- 计数值\n" +
                "- 包计数\n" +
                "- 错误计数\n" +
                "- 数量统计\n" +
                "\n" +
                "输出要求：\n" +
                "- 不输出 rang 字段。\n" +
                "\n" +
                "3. type = 3：状态类参数\n" +
                "适用于离散状态值，例如：\n" +
                "- 通 / 断\n" +
                "- 开 / 关\n" +
                "- 正常 / 异常\n" +
                "- 主份 / 备份\n" +
                "- A总线 / B总线\n" +
                "- 均衡开 / 均衡关\n" +
                "- 工作 / 待机\n" +
                "- 加电 / 断电\n" +
                "- 锁定 / 未锁定\n" +
                "\n" +
                "输出要求：\n" +
                "- 不输出 rang 字段。\n" +
                "\n" +
                "【rang 提取规则】\n" +
                "\n" +
                "1. rang 只能来自“正常范围”“指标范围”“上限/下限”等字段。\n" +
                "2. 不要使用“遥测值”“在轨值”“当前值”“Tmin”“Tmax”等实测数据作为 rang。\n" +
                "3. 如果正常范围拆分为“上限”和“下限”两列，请按“下限~上限”输出。\n" +
                "4. rang 不保留单位。\n" +
                "5. rang 中不要保留正号“+”。\n" +
                "6. rang 中不要保留多余空格。\n" +
                "\n" +
                "【特殊处理规则】\n" +
                "\n" +
                "1. 如果表格中“测点”“参数代号”“遥测代号”等字段存在，应优先作为 code。\n" +
                "2. 如果没有明确“参数代号”字段，但某列值符合代号格式，如 TA1、TB13、NS001、XH054，则将其作为 code。\n" +
                "3. 如果某行无法判断类型，请优先结合“参数名称”和“正常范围”判断。\n" +
                "4. 如果正常范围是明确数值区间，优先判定为 type = 1。\n" +
                "5. 如果正常范围或遥测值明显是状态值，判定为 type = 3。\n" +
                "6. 如果参数名称包含“次数、计数、数量、累计、总数”等，优先判定为 type = 2。\n" +
                "7. 对于 type = 2 或 type = 3，不要输出 rang 字段。\n" +
                "\n" +
                "【输出要求】\n" +
                "\n" +
                "1. 只输出合法 JSON。\n" +
                "2. 不要输出解释文字。\n" +
                "3. 不要输出 Markdown。\n" +
                "4. 不要输出代码块标记。\n" +
                "5. 不要输出表格。\n" +
                "6. JSON 字段名必须使用英文双引号。\n" +
                "7. codeList 中参数顺序必须与原表格顺序一致。\n" +
                "8. 不要添加原文中不存在的参数。\n" +
                "9. 不要遗漏有效参数行。\n" +
                "\n" +
                "【输入文本】\n" +
                "请根据以下文本内容生成 JSON：\n" +
                "<<<<<<<<<<<<\n";
        String userMessage ="6 热控分系统健康评估\n" +
                "热控组件健康状况良好，未发生质量问题。运行期间，整星所有加热回路工作正常，所有遥测温度正常且均满足总体指标要求。热敏电阻和onewire温度传感器是热控组件的测温器件，长期在轨工作，它们的温度变化均匀性和一致性等性能可反映其性能指标；加热器是热控组件用于功耗补偿的器件，可随时开启用来给相应位置加热，其低温控制能力和加热反应能力可反映加热器的性能指标。各温度传感器测温情况见下表，所有设备温度均在指标范围内，热控组件工作状态正常。\n" +
                "表 12 卫星热控组件监视遥测参数表\n" +
                "序号\t设备名称\t温度指标\n" +
                "（℃）\t测点\t在轨温度（℃）\t结论\t备注\n" +
                "\t\t\t\tTmin\tTmax\t\t\n" +
                "1.\t宽幅光机主体安装面1\t-5~+35\tTA1\t7\t13\t正常\t测温\n" +
                "2.\t相机控制器 \t-15~+55\tTA2\t3\t9\t正常\t测温\n" +
                "3.\tAIS接收机 \t-15~+50\tTA3\t11\t17\t正常\t测温\n" +
                "4.\t星敏感器A \t-40~+45\tTA4\t7\t22\t正常\t测温\n" +
                "5.\t太阳敏感器B \t-30~+85\tTA5\t4\t25\t正常\t测温\n" +
                "6.\t磁强计A \t-30~+60\tTA6\t1\t13\t正常\t测温\n" +
                "7.\t单轴陀螺 \t-20~+50\tTA7\t17\t23\t正常\t测温\n" +
                "8.\t动量轮X \t-25~+55\tTA8\t11\t16\t正常\t测温\n" +
                "9.\t动量轮Y \t-25~+55\tTA9\t8\t18\t正常\t测温\n" +
                "10.\t磁力矩器X \t-50 ~ +60\tTA10\t5\t9\t正常\t测温\n" +
                "11.\t磁力矩器Z \t-50 ~ +60\tTA11\t6\t10\t正常\t测温\n" +
                "12.\t锂离子蓄电池组1 \t10 ~ + 40\tTA12\t15\t20\t正常\t测温\n" +
                "13.\t数传相控阵天线安装面 \t-15~+35\tTA13\t-1\t5\t正常\t测温\n" +
                "14.\t宽幅光机主体安装面2\t-5~+35\tTB1\t7\t12\t正常\t测温\n" +
                "15.\t星敏感器B\t-40~+45\tTB2\t5\t21\t正常\t测温\n" +
                "16.\t太阳敏感器A\t-30~+85\tTB3\t4\t26\t正常\t测温\n" +
                "17.\t磁强计B\t-30~+60\tTB4\t4\t13\t正常\t测温\n" +
                "18.\t三轴陀螺\t-20~+45\tTB5\t12\t18\t正常\t测温\n" +
                "19.\t动量轮Z\t-25~+55\tTB6\t9\t20\t正常\t测温\n" +
                "20.\t动量轮S\t-25~+55\tTB7\t13\t17\t正常\t测温\n" +
                "21.\t磁力矩器Y\t-50 ~ +60\tTB8\t10\t17\t正常\t测温\n" +
                "22.\t综合电子\t-15~+50\tTB9\t8\t13\t正常\t测温\n" +
                "23.\t锂离子蓄电池组2\t10 ~ + 40\tTB10\t15\t20\t正常\t测温\n" +
                "24.\t数传一体机\t-15~+50\tTB11\t1\t8\t正常\t测温\n" +
                "25.\t数传相控阵天线1\t-15~+35\tTB12\t-6\t3\t正常\t测温\n" +
                "26.\tX频段测控模块\t-25~+55\tTB13\t13\t24\t正常\t测温";
        System.out.println(callLAiModel(userMessage,systemMessage));
        log.info("调用结束");
    }

}
