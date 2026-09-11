package com.zfjbkc.ragq.web;

import java.util.List;

/**
 * @param chunkCount  chunk 数
 * @param sourceFiles 源文件数
 * @param sources     相对路径
 */
public record IngestResponse(int chunkCount, int sourceFiles, List<String> sources) {
}
