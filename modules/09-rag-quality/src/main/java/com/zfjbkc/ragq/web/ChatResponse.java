package com.zfjbkc.ragq.web;

import java.util.List;

/**
 * @param answer    回答
 * @param refused   是否拒答
 * @param mode      检索模式
 * @param citations 引用
 */
public record ChatResponse(String answer, boolean refused, String mode, List<Citation> citations) {

    /**
     * @param source 来源
     * @param score  最终分
     */
    public record Citation(String source, double score) {
    }
}
