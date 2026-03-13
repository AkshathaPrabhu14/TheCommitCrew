package com.govwelfare.welfareguard.service;

import java.util.Iterator;
import java.util.Map;

public final class Json {
  private Json() {}

  public static String minify(Map<String, Object> map) {
    StringBuilder sb = new StringBuilder();
    sb.append("{");
    Iterator<Map.Entry<String, Object>> it = map.entrySet().iterator();
    while (it.hasNext()) {
      Map.Entry<String, Object> e = it.next();
      sb.append("\"").append(escape(e.getKey())).append("\":");
      sb.append(value(e.getValue()));
      if (it.hasNext()) sb.append(",");
    }
    sb.append("}");
    return sb.toString();
  }

  private static String value(Object v) {
    if (v == null) return "null";
    if (v instanceof Number || v instanceof Boolean) return String.valueOf(v);
    return "\"" + escape(String.valueOf(v)) + "\"";
  }

  private static String escape(String s) {
    return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
  }
}

