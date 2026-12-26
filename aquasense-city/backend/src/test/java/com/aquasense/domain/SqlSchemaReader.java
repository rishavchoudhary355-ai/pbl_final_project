package com.aquasense.domain;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Test helper: reads V1__core_schema.sql so unit tests can compare it with the entities. No database needed. */
final class SqlSchemaReader {

    private static final Pattern TABLE = Pattern.compile("CREATE TABLE (\\w+) \\((.*?)\\n\\) ENGINE", Pattern.DOTALL);
    private static final Pattern COLUMN = Pattern.compile(
            "^  (\\w+)\\s+(?:BIGINT|VARCHAR|CHAR|DATETIME|DATE|DECIMAL|INT|TINYINT|BOOLEAN|LONGTEXT)\\b", Pattern.MULTILINE);
    private static final Pattern ADD_COLUMN = Pattern.compile("ALTER TABLE (\\w+) ADD COLUMN (\\w+) ");
    private static final Pattern CHECK_IN = Pattern.compile(
            "CONSTRAINT\\s+(ck_\\w+)\\s+CHECK\\s*\\(\\s*\\w+\\s+IN\\s*\\(([^)]*)\\)");

    private SqlSchemaReader() { }

    static String sql() {
        try (InputStream in = SqlSchemaReader.class.getResourceAsStream("/db/migration/V1__core_schema.sql")) {
            if (in == null) throw new IllegalStateException("V1__core_schema.sql not found on the classpath");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String migration(String file) {
        try (InputStream in = SqlSchemaReader.class.getResourceAsStream("/db/migration/" + file)) {
            if (in == null) throw new IllegalStateException(file + " not found on the classpath");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** table name -> column names, after V1 (CREATE TABLE) and V2 (ALTER TABLE ... ADD COLUMN) */
    static Map<String, Set<String>> tables() {
        Map<String, Set<String>> result = new HashMap<>();
        Matcher t = TABLE.matcher(sql());
        while (t.find()) {
            Set<String> cols = new HashSet<>();
            Matcher c = COLUMN.matcher(t.group(2));
            while (c.find()) cols.add(c.group(1));
            result.put(t.group(1), cols);
        }
        Matcher add = ADD_COLUMN.matcher(migration("V2__auth_hardening.sql")
                + migration("V3__bengaluru_reference_seed.sql"));
        while (add.find()) result.get(add.group(1)).add(add.group(2));
        return result;
    }

    /** CHECK constraint name -> allowed values, for every "col IN (...)" constraint */
    static Map<String, Set<String>> enumChecks() {
        Map<String, Set<String>> result = new HashMap<>();
        Matcher m = CHECK_IN.matcher(sql());
        while (m.find()) {
            Set<String> values = new HashSet<>();
            Matcher v = Pattern.compile("'(\\w+)'").matcher(m.group(2));
            while (v.find()) values.add(v.group(1));
            result.put(m.group(1), values);
        }
        return result;
    }
}
