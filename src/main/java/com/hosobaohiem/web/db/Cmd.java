package com.hosobaohiem.web.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tuong duong SqliteCommand cua ADO.NET: viet SQL voi tham so dat ten (@ten), gan bang set("@ten", gtri).
 * Ho tro nhieu cau lenh trong 1 chuoi SQL ngan cach boi dau ';' (vi du "INSERT ...; SELECT last_insert_rowid();").
 * Ket qua ExecuteScalar/ExecuteReader lay tu cau lenh CUOI CUNG, cac cau lenh truoc duoc thuc thi truoc.
 */
public final class Cmd implements AutoCloseable {

    private static final class Stmt {
        String sql;
        List<String> names = new ArrayList<>();
    }

    private final Connection conn;
    private final List<Stmt> stmts = new ArrayList<>();
    private final Map<String, Object> values = new HashMap<>();
    private final List<AutoCloseable> daMo = new ArrayList<>();

    public Cmd(Connection conn, String sql) {
        this.conn = conn;
        phanTich(sql);
    }

    /** Tuong duong cmd.Parameters.AddWithValue("@ten", gtri). */
    public Cmd set(String ten, Object gtri) {
        values.put(ten.toLowerCase(), gtri);
        return this;
    }

    /** ExecuteNonQuery: tra ve so dong bi anh huong cua cau lenh cuoi. */
    public int exec() throws SQLException {
        int ketQua = 0;
        for (Stmt s : stmts) {
            PreparedStatement ps = chuanBi(s);
            ketQua = ps.executeUpdate();
            ps.close();
        }
        return ketQua;
    }

    /** ExecuteScalar: gia tri cot dau tien, dong dau tien cua cau lenh cuoi (null neu khong co dong/NULL). */
    public Object scalar() throws SQLException {
        chayCacCauLenhTruoc();
        PreparedStatement ps = chuanBi(stmts.get(stmts.size() - 1));
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getObject(1) : null;
        } finally {
            ps.close();
        }
    }

    public long scalarLong() throws SQLException {
        Object o = scalar();
        return o == null ? 0 : ((Number) o).longValue();
    }

    public String scalarStr() throws SQLException {
        Object o = scalar();
        return o == null ? "" : o.toString();
    }

    /** ExecuteReader. Dong Rows (try-with-resources) khi xong. */
    public Rows query() throws SQLException {
        chayCacCauLenhTruoc();
        PreparedStatement ps = chuanBi(stmts.get(stmts.size() - 1));
        daMo.add(ps);
        return new Rows(ps, ps.executeQuery());
    }

    @Override
    public void close() {
        for (AutoCloseable c : daMo) {
            try {
                c.close();
            } catch (Exception ignored) {
                // bo qua
            }
        }
        daMo.clear();
    }

    // ---------------------------------------------------------------------------------------------

    private void chayCacCauLenhTruoc() throws SQLException {
        for (int i = 0; i < stmts.size() - 1; i++) {
            PreparedStatement ps = chuanBi(stmts.get(i));
            ps.executeUpdate();
            ps.close();
        }
    }

    private PreparedStatement chuanBi(Stmt s) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(s.sql);
        for (int i = 0; i < s.names.size(); i++) {
            String ten = s.names.get(i);
            if (!values.containsKey(ten)) {
                ps.close();
                throw new SQLException("Thieu gia tri tham so " + ten);
            }
            Object v = values.get(ten);
            if (v == null) {
                ps.setObject(i + 1, null);
            } else if (v instanceof Boolean b) {
                ps.setInt(i + 1, b ? 1 : 0);
            } else if (v instanceof Integer || v instanceof Short || v instanceof Byte) {
                ps.setLong(i + 1, ((Number) v).longValue());
            } else if (v instanceof Long l) {
                ps.setLong(i + 1, l);
            } else if (v instanceof Double || v instanceof Float) {
                ps.setDouble(i + 1, ((Number) v).doubleValue());
            } else if (v instanceof byte[] bytes) {
                ps.setBytes(i + 1, bytes);
            } else {
                ps.setString(i + 1, v.toString());
            }
        }
        return ps;
    }

    /** Tach chuoi SQL thanh cac cau lenh (theo ';' ngoai chuoi) va doi @ten thanh '?'. */
    private void phanTich(String sql) {
        Stmt hienTai = new Stmt();
        StringBuilder sb = new StringBuilder();
        boolean trongChuoi = false;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (c == '\'') {
                trongChuoi = !trongChuoi;
                sb.append(c);
            } else if (!trongChuoi && c == '@' && i + 1 < sql.length()
                    && (Character.isLetter(sql.charAt(i + 1)) || sql.charAt(i + 1) == '_')) {
                int j = i + 1;
                while (j < sql.length() && (Character.isLetterOrDigit(sql.charAt(j)) || sql.charAt(j) == '_')) {
                    j++;
                }
                hienTai.names.add(sql.substring(i, j).toLowerCase());
                sb.append('?');
                i = j - 1;
            } else if (!trongChuoi && c == ';') {
                dongCauLenh(hienTai, sb);
                hienTai = new Stmt();
                sb = new StringBuilder();
            } else {
                sb.append(c);
            }
        }
        dongCauLenh(hienTai, sb);
        if (stmts.isEmpty()) {
            Stmt rong = new Stmt();
            rong.sql = "";
            stmts.add(rong);
        }
    }

    private void dongCauLenh(Stmt s, StringBuilder sb) {
        String text = sb.toString().trim();
        if (!text.isEmpty()) {
            s.sql = text;
            stmts.add(s);
        }
    }
}
