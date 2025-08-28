package com.ht.cloud.utils;

import lombok.Data;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: Pseudo-Random Binary Sequence伪随机数二进制序列处理器
 * @author: JiachengLai
 * @create: 2022-09-05
 **/

@Data
public class PRBSHandler {
    /**
     * 多项式
     */
    private String polynomial;

    /**
     * 伪随机数序列长度（bin）
     */
    private Integer seqLen;

    /**
     * 移位寄存器队列
     */
    private LinkedList<Integer> register;

    /**
     * 随机数序列（二进制）
     */
    private StringBuilder randomBinSeq;

    /**
     * 生成Xn需要异或的索引位
     */
    private List<Integer> xorIndexList;

    public static void main(String[] args) {
        LinkedList<Integer> register = new LinkedList<>();
        for (int i = 0; i < 8; i++) {
            register.offer(1);
        }
        new PRBSHandler("x8+x7+x5+x3+1", register).produce(256);
    }

    public PRBSHandler(String polynomial, LinkedList<Integer> register) {
        this.polynomial = polynomial;
        this.register = register;
        this.randomBinSeq = new StringBuilder();
        /* 获取生成Xn需要异或的索引位 */
        List<String> xorIndexList = new LinkedList<>(Arrays.asList(this.polynomial.replaceAll("x", "").split("\\+")));
        this.seqLen = (int) Math.pow(2, Double.parseDouble(xorIndexList.get(0))) - 1; // 伪随机数序列长度=2^n-1
        xorIndexList.remove(xorIndexList.size() - 1);
        xorIndexList.remove(0);
        this.xorIndexList = xorIndexList.stream().map(Integer::parseInt).collect(Collectors.toList());
    }

    /**
     * 生产指令长度随机数序列
     */
    public String produce(Integer len) {
        // this.printRegister();
        for (int i = 0; i < len; i++) {
            /* 取出移位寄存器第一个元素(不删除) */
            Integer poll = register.peekFirst();

            /* 将元素与xorIndexList对应位元素异或 */
            for (Integer xorIndex : xorIndexList) {
                poll ^= register.get(xorIndex);
            }

            /* 将新元素放入寄存器尾 */
            register.addLast(poll);

            /* 弹出队列头部元素并放入随机数序列 */
            randomBinSeq.append(register.pollFirst().toString());
            // this.printRegister();
        }
        // System.out.println(randomBinSeq.toString());
        return randomBinSeq.toString();
    }

    public void printRegister() {
        StringBuilder output = new StringBuilder("[");
        for (int i = register.size() - 1; i >= 0; i--) {
            output.append(" ")
                    .append(register.get(i))
                    .append(" ");
            if (i != 0) {
                output.append(",");
            }
        }
        output.append("]");
        System.out.println(output);
    }
}
