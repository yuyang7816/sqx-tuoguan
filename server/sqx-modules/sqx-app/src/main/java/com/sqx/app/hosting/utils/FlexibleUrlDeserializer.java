package com.sqx.app.hosting.utils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

/**
 * 兼容字符串或上传结果对象（含 url/fileUrl 等字段）的 URL 反序列化器。
 */
public class FlexibleUrlDeserializer extends JsonDeserializer<String> {

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        JsonNode node = parser.getCodec().readTree(parser);
        return HostingUrlHelper.resolveUrl(node);
    }
}
