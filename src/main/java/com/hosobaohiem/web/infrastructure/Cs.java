package com.hosobaohiem.web.infrastructure;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Map;

/**
 * Cac ham tien ich mo phong hanh vi cua C# (string.IsNullOrEmpty, ??, Convert.ToInt64, ...)
 * de code Java chuyen tu C# giu dung ngu nghia goc. Duoc import tinh trong cac lop da chuyen.
 */
public final class Cs {

    private Cs() {
    }

    public static boolean isNullOrEmpty(String s) {
        return s == null || s.isEmpty();
    }

    public static boolean isNullOrWhiteSpace(String s) {
        return s == null || s.isBlank();
    }

    /** Toan tu ?? cua C#. */
    public static <T> T nz(T a, T b) {
        return a != null ? a : b;
    }

    /** x.ToString() cua C# (null -> chuoi rong; bool -> "True"/"False"; so thuc nguyen khong co ".0"). */
    public static String str(Object o) {
        if (o == null) {
            return "";
        }
        if (o instanceof Boolean b) {
            return b ? "True" : "False";
        }
        if (o instanceof Double || o instanceof Float) {
            double d = ((Number) o).doubleValue();
            if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                return String.valueOf((long) d);
            }
            return o.toString();
        }
        if (o instanceof java.math.BigDecimal bd) {
            return bd.stripTrailingZeros().toPlainString();
        }
        return o.toString();
    }

    /** Convert.ToInt64(object): null -> 0, so -> longValue, chuoi -> parse (loi thi nem exception). */
    public static long toLong(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number n) {
            return n.longValue();
        }
        if (o instanceof Boolean b) {
            return b ? 1 : 0;
        }
        return Long.parseLong(o.toString().trim());
    }

    public static int toInt(Object o) {
        return (int) toLong(o);
    }

    public static double toDouble(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number n) {
            return n.doubleValue();
        }
        return Double.parseDouble(o.toString().trim());
    }

    /** long.TryParse(s, out v) ? v : fallback. */
    public static long tryParseLong(String s, long fallback) {
        if (s == null) {
            return fallback;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static String join(String sep, Collection<?> items) {
        StringBuilder sb = new StringBuilder();
        boolean dau = true;
        for (Object o : items) {
            if (!dau) {
                sb.append(sep);
            }
            sb.append(str(o));
            dau = false;
        }
        return sb.toString();
    }

    /** Ham LayChuoi* trong WebMessageBridge: d.ContainsKey(key) && d[key] != null ? d[key].ToString() : "". */
    public static String layChuoi(Map<String, Object> d, String key) {
        return d.containsKey(key) && d.get(key) != null ? str(d.get(key)) : "";
    }

    /** Ham LaySo* trong WebMessageBridge: long.TryParse(d[key].ToString()) ? v : 0. */
    public static long laySo(Map<String, Object> d, String key) {
        if (d.containsKey(key) && d.get(key) != null) {
            return tryParseLong(str(d.get(key)), 0);
        }
        return 0;
    }

    /** DateTime.Now.ToString("yyyy-MM-dd HH:mm:ss"). */
    public static String ngayGio(String dinhDang) {
        // C#: f/ff/fff = phan nghin giay; Java: S
        
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("f+").matcher(dinhDang);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, "S".repeat(m.group().length()));
        }
        m.appendTail(sb);
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(sb.toString()));
    }

    /** Khoi tao Dictionary theo cap khoa/gia tri (giu thu tu), tuong duong object initializer cua C#. */
    @SuppressWarnings("unchecked")
    public static <V> Map<String, V> mapOf(Object... kv) {
        Map<String, V> m = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put((String) kv[i], (V) kv[i + 1]);
        }
        return m;
    }

    private static final String[] MAU_NGAY_GIO = {
            "yyyy-MM-dd HH:mm", "yyyy-MM-dd H:mm", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd'T'HH:mm:ss",
            "dd/MM/yyyy HH:mm", "d/M/yyyy H:mm", "dd/MM/yyyy HH:mm:ss", "MM/dd/yyyy HH:mm", "M/d/yyyy H:mm"
    };

    /** DateTime.TryParse: tra ve null neu khong doc duoc (ho tro cac dang ngay gio pho bien). */
    public static LocalDateTime tryParseDateTime(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        for (String mau : MAU_NGAY_GIO) {
            try {
                return LocalDateTime.parse(t, DateTimeFormatter.ofPattern(mau));
            } catch (java.time.format.DateTimeParseException e) {
                // thu mau ke tiep
            }
        }
        return null;
    }

    /** Array.IndexOf. */
    public static <T> int indexOf(T[] mang, T gt) {
        for (int i = 0; i < mang.length; i++) {
            if (java.util.Objects.equals(mang[i], gt)) {
                return i;
            }
        }
        return -1;
    }

    /** Dictionary.TryGetValue(key, out value). */
    public static <V> boolean tryGetValue(Map<String, V> m, String key, com.hosobaohiem.web.db.Out<V> ra) {
        if (m.containsKey(key)) {
            ra.value = m.get(key);
            return true;
        }
        ra.value = null;
        return false;
    }

    /** Convert.ToBoolean(object). */
    public static boolean toBool(Object o) {
        if (o instanceof Boolean b) {
            return b;
        }
        if (o instanceof Number n) {
            return n.doubleValue() != 0;
        }
        String s = o == null ? "" : o.toString().trim();
        if (s.equalsIgnoreCase("true")) {
            return true;
        }
        if (s.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("Gia tri logic khong hop le: " + s);
    }
}
