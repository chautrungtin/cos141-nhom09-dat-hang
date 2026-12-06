package com.hosobaohiem.web.db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Tuong duong SqliteDataReader: read() sang dong ke tiep, doc cot theo ten (reader["Cot"]).
 * Cot khong co trong cau SELECT duoc coi nhu NULL (ban C# se nem exception o truong hop nay).
 */
public final class Rows implements AutoCloseable {

    private final PreparedStatement ps;
    private final ResultSet rs;

    Rows(PreparedStatement ps, ResultSet rs) {
        this.ps = ps;
        this.rs = rs;
    }

    public boolean read() throws SQLException {
        return rs.next();
    }

    /** reader["Cot"] (null neu NULL hoac khong co cot). */
    public Object get(String cot) throws SQLException {
        try {
            return rs.getObject(cot);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("no such column")) {
                return null;
            }
            throw e;
        }
    }

    public boolean isNull(String cot) throws SQLException {
        return get(cot) == null;
    }

    /** reader["Cot"].ToString(): NULL -> "". */
    public String str(String cot) throws SQLException {
        Object o = get(cot);
        return o == null ? "" : o.toString();
    }

    /** Convert.ToInt64(reader["Cot"]): NULL -> 0. */
    public long lng(String cot) throws SQLException {
        Object o = get(cot);
        if (o == null) {
            return 0;
        }
        if (o instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(o.toString().trim());
    }

    public int integer(String cot) throws SQLException {
        return (int) lng(cot);
    }

    public double dbl(String cot) throws SQLException {
        Object o = get(cot);
        if (o == null) {
            return 0;
        }
        if (o instanceof Number n) {
            return n.doubleValue();
        }
        return Double.parseDouble(o.toString().trim());
    }

    @Override
    public void close() throws SQLException {
        rs.close();
        ps.close();
    }
}
