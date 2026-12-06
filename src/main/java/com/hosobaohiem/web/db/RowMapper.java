package com.hosobaohiem.web.db;

import java.util.Map;

/** Tuong duong Func<SqliteDataReader, Dictionary<string, object>> cua C# (cho phep nem exception). */
@FunctionalInterface
public interface RowMapper {
    Map<String, Object> map(Rows r) throws Exception;
}
