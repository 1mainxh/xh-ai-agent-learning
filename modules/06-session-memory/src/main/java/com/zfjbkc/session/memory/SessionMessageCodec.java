package com.zfjbkc.session.memory;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * 将 Spring AI {@link Message} 列表与 JSON 字符串互转，供文件仓库持久化。
 */
public class SessionMessageCodec {

    private static final String FIELD_TYPE = "type";
    private static final String FIELD_TEXT = "text";

    /**
     * 序列化为 JSON 数组，每个元素含 {@code type} 与 {@code text}。
     *
     * @param messages 待序列化的消息列表
     * @return JSON 字符串
     */
    public String toJson(List<Message> messages) {
        JSONArray array = new JSONArray();
        for (Message message : messages) {
            JSONObject obj = new JSONObject();
            obj.put(FIELD_TYPE, message.getMessageType().name());
            obj.put(FIELD_TEXT, message.getText());
            array.add(obj);
        }
        return array.toJSONString();
    }

    /**
     * 从 JSON 数组反序列化为 {@link Message} 列表。
     *
     * @param json JSON 字符串
     * @return 消息列表
     * @throws IllegalArgumentException 未知 type 或 JSON 格式非法
     */
    public List<Message> fromJson(String json) {
        JSONArray array = JSON.parseArray(json);
        List<Message> messages = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            JSONObject obj = array.getJSONObject(i);
            String typeStr = obj.getString(FIELD_TYPE);
            String text = obj.getString(FIELD_TEXT);
            messages.add(toMessage(typeStr, text));
        }
        return messages;
    }

    private Message toMessage(String typeStr, String text) {
        MessageType type;
        try {
            type = MessageType.valueOf(typeStr);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("未知消息类型: " + typeStr, ex);
        }
        return switch (type) {
            case USER -> new UserMessage(text);
            case ASSISTANT -> new AssistantMessage(text);
            case SYSTEM -> new SystemMessage(text);
            default -> throw new IllegalArgumentException("不支持持久化的消息类型: " + typeStr);
        };
    }
}
