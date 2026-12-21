package com.filemanagement.api;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight JSON utility for the JavaFX client.
 * Handles basic JSON parsing and construction without external dependencies.
 * 
 * For complex objects, use the toJson/parseObject/parseArray methods.
 */
public class JsonUtil {

    /**
     * Build a JSON object string from key-value pairs.
     * Usage: JsonUtil.toJson("username", "admin", "password", "test123")
     */
    public static String toJson(String... keyValuePairs) {
        if (keyValuePairs.length % 2 != 0) {
            throw new IllegalArgumentException("Must provide key-value pairs");
        }
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < keyValuePairs.length; i += 2) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escapeJson(keyValuePairs[i])).append("\":");
            sb.append("\"").append(escapeJson(keyValuePairs[i + 1])).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * Build a JSON object from a Map.
     */
    public static String toJson(Map<String, Object> map) {
        return mapToJson(map);
    }

    /**
     * Build a JSON object from a Map.
     */
    public static String mapToJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escapeJson(entry.getKey())).append("\":");
            sb.append(valueToJson(entry.getValue()));
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * Parse key-values into a Map<String, Object>.
     */
    public static Map<String, Object> parseObject(String json) {
        Map<String, Object> map = new HashMap<>();
        if (json == null || json.trim().isEmpty()) return map;

        Pattern pattern = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(\"[^\"]*\"|true|false|null|-?\\d+\\.?\\d*|\\{.*?\\}|\\[.*?\\])");
        Matcher matcher = pattern.matcher(json);
        while (matcher.find()) {
            String key = matcher.group(1);
            String val = matcher.group(2).trim();
            if (val.startsWith("\"") && val.endsWith("\"")) {
                map.put(key, unescapeJson(val.substring(1, val.length() - 1)));
            } else if ("true".equals(val)) {
                map.put(key, Boolean.TRUE);
            } else if ("false".equals(val)) {
                map.put(key, Boolean.FALSE);
            } else if ("null".equals(val)) {
                map.put(key, null);
            } else if (val.matches("-?\\d+")) {
                map.put(key, Long.parseLong(val));
            } else {
                map.put(key, val);
            }
        }
        return map;
    }

    /**
     * Parse a JSON array of objects into List<Map<String, Object>>.
     */
    public static List<Map<String, Object>> parseList(String jsonArray) {
        List<Map<String, Object>> list = new ArrayList<>();
        List<String> items = splitArray(jsonArray);
        for (String item : items) {
            list.add(parseObject(item));
        }
        return list;
    }

    /**
     * Convert a value to its JSON representation.
     */
    private static String valueToJson(Object value) {
        if (value == null) return "null";
        if (value instanceof Number) return value.toString();
        if (value instanceof Boolean) return value.toString();
        if (value instanceof List) {
            StringBuilder sb = new StringBuilder("[");
            List<?> list = (List<?>) value;
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(valueToJson(list.get(i)));
            }
            sb.append("]");
            return sb.toString();
        }
        if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) value;
            return mapToJson(map);
        }
        return "\"" + escapeJson(value.toString()) + "\"";
    }

    /**
     * Extract a string value from a JSON response.
     */
    public static String getString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*?)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return unescapeJson(matcher.group(1));
        }
        return null;
    }

    /**
     * Extract an integer value from a JSON response.
     */
    public static Integer getInt(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }

    /**
     * Extract a long value from a JSON response.
     */
    public static Long getLong(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        return null;
    }

    /**
     * Extract a boolean value from a JSON response.
     */
    public static Boolean getBoolean(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(true|false)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return Boolean.parseBoolean(matcher.group(1));
        }
        return null;
    }

    /**
     * Extract a nested JSON object string.
     */
    public static String getObject(String json, String key) {
        int keyIndex = json.indexOf("\"" + key + "\"");
        if (keyIndex == -1) return null;

        int colonIndex = json.indexOf(":", keyIndex + key.length() + 2);
        if (colonIndex == -1) return null;

        int braceStart = json.indexOf("{", colonIndex);
        if (braceStart == -1) return null;

        int depth = 0;
        for (int i = braceStart; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return json.substring(braceStart, i + 1);
                }
            }
        }
        return null;
    }

    /**
     * Extract a JSON array string.
     */
    public static String getArray(String json, String key) {
        int keyIndex = json.indexOf("\"" + key + "\"");
        if (keyIndex == -1) return null;

        int colonIndex = json.indexOf(":", keyIndex + key.length() + 2);
        if (colonIndex == -1) return null;

        int bracketStart = json.indexOf("[", colonIndex);
        if (bracketStart == -1) return null;

        int depth = 0;
        for (int i = bracketStart; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) {
                    return json.substring(bracketStart, i + 1);
                }
            }
        }
        return null;
    }

    /**
     * Split a JSON array into individual JSON object strings.
     */
    public static List<String> splitArray(String jsonArray) {
        List<String> items = new ArrayList<>();
        if (jsonArray == null || jsonArray.length() < 2) return items;

        // Remove outer brackets
        String inner = jsonArray.substring(1, jsonArray.length() - 1).trim();
        if (inner.isEmpty()) return items;

        int depth = 0;
        int start = 0;
        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);
            if (c == '{' || c == '[') depth++;
            else if (c == '}' || c == ']') depth--;
            else if (c == ',' && depth == 0) {
                items.add(inner.substring(start, i).trim());
                start = i + 1;
            }
        }
        if (start < inner.length()) {
            items.add(inner.substring(start).trim());
        }

        return items;
    }

    /**
     * Check if JSON has a "success" field that is true.
     */
    public static boolean isSuccess(String json) {
        Boolean success = getBoolean(json, "success");
        return success != null && success;
    }

    private static String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    private static String unescapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\\"", "\"")
                   .replace("\\\\", "\\")
                   .replace("\\n", "\n")
                   .replace("\\r", "\r")
                   .replace("\\t", "\t");
    }
}
