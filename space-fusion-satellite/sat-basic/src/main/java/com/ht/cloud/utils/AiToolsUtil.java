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
        String systemMessage = "请根据我提供的表格内容提取参数信息，并生成 JSON 数组。\n" +
                "\n" +
                "表格说明：\n" +
                "1. 表格的第 1 行或第 1-2 行可能是标题行，请自动识别并忽略标题行。\n" +
                "2. 表格字段通常包括：\n" +
                "   - 参数代号\n" +
                "   - 参数名称\n" +
                "   - 正常范围（可能拆分为“上限”和“下限”两列）\n" +
                "   - 遥测值\n" +
                "3. 请逐行提取有效参数，不要提取空行、标题行或说明行。\n" +
                "\n" +
                "JSON 输出格式如下：\n" +
                "\n" +
                "[\n" +
                "  {\n" +
                "    \"code\": \"AA001\",\n" +
                "    \"type\": 1,\n" +
                "    \"rang\": \"1~2\"\n" +
                "  }\n" +
                "]\n" +
                "\n" +
                "字段解释：\n" +
                "- code：参数代号，例如 NS001、NH008、XH054。\n" +
                "- type：参数类型：\n" +
                "  - 1 = 区间类，适用于电压、电流、温度等有上下限范围的数值型参数。\n" +
                "  - 2 = 计数类，适用于次数、计数、数量、累计值等参数。\n" +
                "  - 3 = 状态类，适用于通/断、开/关、主份/备份、A总线/B总线、均衡开/均衡关等离散状态参数。\n" +
                "- rang：正常范围，仅当 type = 1 时填写。\n" +
                "  - 如果表格中正常范围拆分为“上限”和“下限”，请按“下限~上限”的格式输出。\n" +
                "  - 例如：上限为 3.5，下限为 0，则输出 `\"rang\": \"0~3.5\"`。\n" +
                "  - 不要使用遥测值作为 rang。\n" +
                "  - 不需要保留单位，例如 V、A、℃ 不需要写入 rang。\n" +
                "\n" +
                "提取规则：\n" +
                "1. 如果正常范围是明确的数值上下限，则判定为 type = 1，并输出 rang。\n" +
                "2. 如果正常范围或遥测值是状态值，例如“通”“断”“均衡关/均衡开”“A总线”等，则判定为 type = 3，不输出 rang 字段。\n" +
                "3. 如果参数表示计数、次数、数量、累计值等，则判定为 type = 2，不输出 rang 字段。\n" +
                "4. 对于 type = 3 或 type = 2 的参数，不要输出 rang 字段。\n" +
                "5. 输出必须是合法 JSON，不要包含解释文字、Markdown 表格或额外说明。\n" +
                "6. 保持参数在原表格中的顺序。\n" +
                "7. 如果某一行无法判断类型，请优先根据“参数名称”和“正常范围”综合判断。\n" +
                "\n" +
                "请根据以下表格内容生成 JSON：";
        String userMessage ="\n" +
                "序号\t参数名称\t参数代号\t正常值范围\t实际遥测数据\t结论\n" +
                "1\tGNSS模块A工作电流\tNS113\t开机：0.13A~0.22A\t0.1426~0.2044A\t正常\n" +
                "2\tGNSS模块B工作电流\tNS114\t开机：0.13A~0.22A\t0.1563~0.1777A\t正常\n" +
                "3\t定位状态\tBD021\t正常定位\t94.2%时间定位\t正常\n" +
                "4\t通道1信噪比\tBD037\t0~55\t24~48\t正常\n" +
                "5\t通道2信噪比\tBD038\t0~55\t24~48\t正常\n" +
                "6\t通道3信噪比\tBD039\t0~55\t24~48\t正常\n" +
                "7\t通道4信噪比\tBD040\t0~55\t24~47\t正常\n" +
                "8\t通道5信噪比\tBD041\t0~55\t24~48\t正常\n" +
                "9\tGNSSA总通讯错误计数\tXH030\t累加，未大幅跳变\t累加，未大幅跳变\t正常\n" +
                "10\tGNSSB总通讯错误计数\tXH031\t累加，未大幅跳变\t/\t正常\n" +
                "11\tGNSSA电流异常计数\tSM106\t/\t9→10→11\t增加2次\n" +
                "12\tGNSSB电流异常计数\tSM107\t/\t0→0\t正常\n" +
                "13\tGNSSA通信异常计数\tSM124\t/\t0→0\t正常\n" +
                "14\tGNSSB通信异常计数\tSM125\t/\t0→0\t正常\n" +
                "15\tGNSSA定位异常计数\tSM126\t/\t0→0\t正常\n" +
                "16\tGNSSB定位异常计数\tSM127\t/\t0→0\t正常\n" +
                "17\tGNSSA连续定位错误异常计数\tSM128\t/\t0→0\t正常\n" +
                "18\tGNSSB连续定位错误异常计数\tSM129\t/\t0→0\t正常";
        System.out.println(callLAiModel(userMessage,systemMessage));
        log.info("调用结束");
    }

}
