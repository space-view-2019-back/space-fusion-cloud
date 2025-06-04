package com.ht.cloud.util;

import com.alibaba.dashscope.exception.NoSpecialTokenExists;
import com.alibaba.dashscope.exception.UnSupportedSpecialTokenMode;
import com.alibaba.dashscope.tokenizers.Tokenizer;
import com.alibaba.dashscope.tokenizers.TokenizerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @program: space-fusion-cloud
 * @description: Qwen分词器
 * @author: Jason
 * @create: 2025-05-23
 */
public class QwenTokenizerUtil {
    // 获取Qwen分词器单例
    private static final Tokenizer tokenizer = TokenizerFactory.qwen();

    /**
     * 普通文本分词（不含特殊Token）
     * @param text 输入字符串
     * @return Token id 列表
     */
    public static List<Integer> encodeOrdinary(String text) {
        return tokenizer.encodeOrdinary(text);
    }

    /**
     * 特殊Token分词（如<|im_start|>等），mode支持"all"
     * @param text 输入字符串
     * @param mode 特殊Token模式（一般用"all"）
     * @return Token id 列表
     * @throws NoSpecialTokenExists
     * @throws UnSupportedSpecialTokenMode
     */
    public static List<Integer> encode(String text, String mode)
            throws NoSpecialTokenExists, UnSupportedSpecialTokenMode {
        return tokenizer.encode(text, mode);
    }

    /**
     * Token id 列表解码回字符串
     * @param ids Token id 列表
     * @return 解码后的字符串
     */
    public static String decode(List<Integer> ids) {
        return tokenizer.decode(ids);
    }

    /**
     * 将文本分词为真正的词语列表（而非Token ID）
     * @param text 输入字符串
     * @return 词语列表
     */
    public static List<String> tokenizeToWords(String text) {
        List<Integer> tokenIds = encodeOrdinary(text);
        List<String> words = new ArrayList<>();
        
        for (Integer tokenId : tokenIds) {
            // 将单个Token ID解码为对应的词语
            String word = tokenizer.decode(Arrays.asList(tokenId));
            words.add(word);
        }
        
        return words;
    }

    /**
     * 将文本分词为真正的词语列表（支持特殊Token）
     * @param text 输入字符串
     * @param mode 特殊Token模式（一般用"all"）
     * @return 词语列表
     * @throws NoSpecialTokenExists
     * @throws UnSupportedSpecialTokenMode
     */
    public static List<String> tokenizeToWords(String text, String mode) 
            throws NoSpecialTokenExists, UnSupportedSpecialTokenMode {
        List<Integer> tokenIds = encode(text, mode);
        List<String> words = new ArrayList<>();
        
        for (Integer tokenId : tokenIds) {
            // 将单个Token ID解码为对应的词语
            String word = tokenizer.decode(Arrays.asList(tokenId));
            words.add(word);
        }
        
        return words;
    }

    /**
     * 检查解码后字符串是否和原文一致
     * @param original 原始字符串
     * @param ids Token id 列表
     * @return true=一致，false=不一致
     */
    public static boolean checkDecodeConsistency(String original, List<Integer> ids) {
        return original.equals(decode(ids));
    }

    public static class Main {
        public static void main(String[] args) {
            String prompt = "如果现在要你走十万八千里路，需要多长的时间才能到达？ ";
            List<Integer> ids = QwenTokenizerUtil.encodeOrdinary(prompt);
            System.out.println(ids);
            String decoded = QwenTokenizerUtil.decode(ids);
            System.out.println(decoded);
            System.out.println("一致性校验: " + QwenTokenizerUtil.checkDecodeConsistency(prompt, ids));

            String prompt2 = "<|im_start|>system\nYou are a helpful assistant.<|im_end|>\n";
            try {
                List<Integer> ids2 = QwenTokenizerUtil.encode(prompt2, "all");
                System.out.println(ids2);
                String decoded2 = QwenTokenizerUtil.decode(ids2);
                System.out.println(decoded2);
                System.out.println("一致性校验: " + QwenTokenizerUtil.checkDecodeConsistency(prompt2, ids2));
            } catch (NoSpecialTokenExists | UnSupportedSpecialTokenMode e) {
                e.printStackTrace();
            }

            // 演示tokenizeToWords方法的使用
            System.out.println("\n========== tokenizeToWords方法演示 ==========");
            String testText = "职业病防治工作方针";
            System.out.println("测试文本: " + testText);
            
            List<String> wordTokens = QwenTokenizerUtil.tokenizeToWords(testText);
            System.out.println("词语分割结果: " + wordTokens);
            
            List<Integer> tokenIds3 = QwenTokenizerUtil.encodeOrdinary(testText);
            System.out.println("对比Token IDs: " + tokenIds3);
            System.out.println("============================================");
        }
    }

}
