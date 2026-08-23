package com.zfjbkc.agent.tool;

import com.alibaba.fastjson2.JSONObject;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 查询当前时间的本地工具。
 */
public final class NowTool implements Tool {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    @Override
    public String name() {
        return "now";
    }

    @Override
    public String description() {
        return "返回当前系统时间。args 可空，或传 timezone（如 Asia/Shanghai）。";
    }

    @Override
    public ToolResult execute(JSONObject args) {
        String zone = args == null ? null : args.getString("timezone");
        ZoneId zoneId;
        try {
            zoneId = (zone == null || zone.isBlank())
                    ? ZoneId.systemDefault()
                    : ZoneId.of(zone.trim());
        } catch (Exception e) {
            return ToolResult.failure("invalid timezone: " + zone);
        }
        String text = ZonedDateTime.now(zoneId).format(FORMATTER);
        return ToolResult.success(text);
    }
}
