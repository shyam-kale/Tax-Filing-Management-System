package com.taxsystem.util;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

/**
 * Minimal hand-rolled JSON serializer — no external libraries required.
 */
public class JsonUtil {

    public static String toJson(Object obj) {
        if (obj == null) return "null";
        if (obj instanceof String)     return "\"" + escape((String) obj) + "\"";
        if (obj instanceof Number)     return obj.toString();
        if (obj instanceof Boolean)    return obj.toString();
        if (obj instanceof Date)       return "\"" + obj.toString() + "\"";
        if (obj instanceof Timestamp)  return "\"" + obj.toString() + "\"";
        if (obj instanceof List)       return listToJson((List<?>) obj);
        if (obj instanceof Map)        return mapToJson((Map<?,?>) obj);
        if (obj instanceof BigDecimal) return obj.toString();
        // Fallback: reflect field names via toString
        return "\"" + escape(obj.toString()) + "\"";
    }

    public static String listToJson(List<?> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(toJson(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String mapToJson(Map<?,?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?,?> entry : map.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(escape(entry.getKey().toString())).append("\":");
            sb.append(toJson(entry.getValue()));
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }

    public static String success(String message) {
        return "{\"success\":true,\"message\":\"" + escape(message) + "\"}";
    }

    public static String error(String message) {
        return "{\"success\":false,\"message\":\"" + escape(message) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
