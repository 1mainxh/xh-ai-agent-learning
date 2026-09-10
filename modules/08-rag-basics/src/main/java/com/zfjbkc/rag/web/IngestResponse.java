package com.zfjbkc.rag.web;

import java.util.List;

/**
 * 入库结果：切分条数、源文件数与相对路径列表。
 *
 * @param chunkCount  写入向量库的 chunk 数
 * @param sourceFiles 参与入库的 Markdown 文件数
 * @param sources     相对 {@code doc/} 的路径
 */
public record IngestResponse(int chunkCount, int sourceFiles, List<String> sources) {
}
