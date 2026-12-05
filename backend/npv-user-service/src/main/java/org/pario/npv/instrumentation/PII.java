package org.pario.npv.instrumentation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by Adesegun.Adeyemo on 21/08/2023
 */
public class PII {
    private static final String REGEX_CREDIT_CARD = "\\b\\d{19}\\b|\\b\\d{16}\\b|\\b(1[2-9]|[2-9][0-9])(0[1-9]|1[0-2])\\b";
    private static final Pattern PATTERN = Pattern.compile(REGEX_CREDIT_CARD);

    private PII() {
    }

    public static JsonNode maskJSONValue(JsonNode jsonNode, String key, String mask) {
        if (jsonNode.isObject()) {
            ObjectNode objectNode = (ObjectNode) jsonNode;
            Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String localKey = entry.getKey();
                JsonNode localValue = entry.getValue();

                if (localValue.isValueNode()) {
                    if (localKey.equals(key)) {
                        ((ObjectNode) jsonNode).put(localKey, mask);
                        return jsonNode;
                    }
                } else {
                    maskJSONValue(localValue, key, mask);
                }
            }
        } else if (jsonNode.isArray()) {
            ArrayNode arrayNode = (ArrayNode) jsonNode;
            for (int i = 0; i < arrayNode.size(); i++) {
                JsonNode element = arrayNode.get(i);
                maskJSONValue(element, key, mask);
            }
        }
        return jsonNode;
    }

    public static String mask(String message) {
        Matcher matcher = PATTERN.matcher(message);
        String found;
        while (matcher.find()) {
            found = matcher.group();
            if (found.length() >= 16) {
                return message.replace(found, maskPan(found));
            }
        }
        return message;
    }

    private static String maskPan(String pan) {
        int panLength = pan.length();
        String mask = "*".repeat(Math.max(0, panLength - 10));
        return pan.substring(0, 6) + mask + pan.substring(panLength - 4);
    }
}
