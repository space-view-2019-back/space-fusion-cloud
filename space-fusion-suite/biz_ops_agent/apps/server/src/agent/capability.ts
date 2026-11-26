/**
 * 助手能力介绍 + 无意义闲聊识别。
 *
 * 用户输入「111」「222」「你好」这类没有业务指向的话时，
 * 不必走模型与工具链：直接返回一份能力说明，附可提问的示例。
 */

/** 无意义闲聊词表（静态查找表，键为归一化后的小写词）。 */
const CHITCHAT_WORDS: Record<string, true> = {
  // 打招呼
  你好: true,
  您好: true,
  你好吗: true,
  嗨: true,
  哈喽: true,
  hi: true,
  hello: true,
  hey: true,
  早上好: true,
  中午好: true,
  下午好: true,
  晚上好: true,
  // 探询是否有人
  在吗: true,
  在么: true,
  在不在: true,
  有人吗: true,
  // 语气词
  嗯: true,
  嗯嗯: true,
  哦: true,
  哦哦: true,
  啊: true,
  哈: true,
  哈哈: true,
  嘻嘻: true,
  嘿嘿: true,
  呵呵: true,
  // 试探功能
  测试: true,
  test: true,
  试试: true,
  试一下: true,
  你是谁: true,
  你叫什么: true,
  你能做什么: true,
  你能干什么: true,
  你会什么: true,
  你会干什么: true,
  有什么功能: true,
  能干什么: true,
  讲个笑话: true,
  唱歌: true,
  陪我聊天: true,
  聊天: true,
};

/**
 * 整串由同一个短片段重复组成：111 / 222 / aaa / abcabc。
 *
 * 判定边界：
 * - 只对非汉字串生效——中文叠词（每天、看看）是正常表达，不能误判；
 * - 纯数字的多位重复（1212、2020）**不算**闲聊：它们可能是合同编号、
 *   项目编号或金额，误判会让用户拿到能力介绍而不是答案；
 * - 单字符重复（111）与纯字母重复（abcabc）仍视为闲聊。
 */
const REPEATED_SEGMENT = /^(?!.*\p{Script=Han})(.{1,4})\1{1,}$/u;

/** 片段是否允许判为闲聊：单字符，或不含数字的纯字母。 */
function isChitchatSegment(segment: string): boolean {
  if (segment.length === 1) return true;
  return !/\p{N}/u.test(segment);
}

/** 只由标点、符号组成：。。。 / ??? / !!! */
const PUNCTUATION_ONLY = /^[^\p{L}\p{N}]+$/u;

/** 归一化：去掉空白与标点，转小写，只保留字母/数字/汉字。 */
function normalize(input: string): string {
  return input.toLowerCase().replace(/[^\p{L}\p{N}]+/gu, "");
}

/**
 * 判断输入是否属于无意义闲聊。
 *
 * 判定依据（任一命中即算闲聊）：
 *   1. 归一化后为空，或整串只由标点组成；
 *   2. 整串是同一短片段的重复（111 / 222 / abcabc）；
 *   3. 归一化后命中闲聊词表。
 */
export function isChitchat(question: string): boolean {
  const raw = question.trim();
  if (!raw) return true;
  if (PUNCTUATION_ONLY.test(raw)) return true;

  const normalized = normalize(raw);
  if (!normalized) return true;
  if (normalized.length >= 3) {
    const repeated = REPEATED_SEGMENT.exec(normalized);
    if (repeated && isChitchatSegment(repeated[1])) return true;
  }
  return Object.hasOwn(CHITCHAT_WORDS, normalized);
}

/**
 * 能力介绍正文（Markdown）。
 * 内容与后端实际暴露的工具能力保持一致：只读业务数据，不做写入。
 */
export const CAPABILITY_INTRO = [
  "## 我能帮你做什么",
  "",
  "我是**业务运营助手**，只读业务系统的项目与合同数据，不做任何写入。",
  "",
  "- **查项目**：按名称、编号、类型、类别、经费渠道、负责人检索项目，看项目详情与 360 档案",
  "- **查合同**：按名称、编号、对方单位、所属项目检索合同，展开「标的 → 节点 → 付款」结构",
  "- **查节点**：查单个合同节点明细，并扫出逾期未结算的节点",
  "- **出报告**：生成合同逾期巡检报告（Markdown）",
  "- **算账**：对工具返回的金额、天数做求和、分组、排序，不做心算",
  "",
  "试试这样问：",
  "",
  "- 「有哪些立项项目？」",
  "- 「城东仓储这个项目的合同节点进展怎么样？」",
  "- 「列出所有逾期未结算的合同节点」",
  "- 「生成一份逾期巡检报告」",
].join("\n");
