package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// The SQL that every mapper shares. A subclass only says which table it uses,
// how a row becomes an object (toObject) and how an object becomes a row (bind).
public abstract class AbstractSqliteMapper<T> implements Mapper<T> {

    protected final Connection connection;

    protected AbstractSqliteMapper(Connection connection) {
        this.connection = connection;
    }

    protected abstract String table();

    protected abstract String idColumn();

    // Every column of the table, id column first, in the order bind() fills them.
    protected abstract String[] columns();

    protected abstract int idOf(T obj);

    protected abstract T toObject(ResultSet rs) throws SQLException;

    protected abstract void bind(PreparedStatement ps, T obj) throws SQLException;

    // Saves rows of child tables (e.g. a professional's slots). Runs in the same transaction.
    protected void saveChildren(T obj) throws SQLException {
    }

    @Override
    public T find(int id) {
        List<T> rows = query("SELECT * FROM " + table() + " WHERE " + idColumn() + " = ?", id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public List<T> findAll() {
        return query("SELECT * FROM " + table() + " ORDER BY " + idColumn());
    }

    @Override
    public int insert(T obj) {
        write(insertSql(), obj);
        return idOf(obj);
    }

    // Inserts the row if it is new, otherwise updates it.
    @Override
    public void update(T obj) {
        StringBuilder sql = new StringBuilder(insertSql());
        sql.append(" ON CONFLICT(").append(idColumn()).append(") DO UPDATE SET ");
        String[] cols = columns();
        for (int i = 1; i < cols.length; i++) {
            sql.append(i > 1 ? ", " : "").append(cols[i]).append(" = excluded.").append(cols[i]);
        }
        write(sql.toString(), obj);
    }

    @Override
    public void delete(int id) {
        execute("DELETE FROM " + table() + " WHERE " + idColumn() + " = ?", id);
    }

    // Runs a SELECT and turns each row into an object.
    protected List<T> query(String sql, Object... params) {
        List<T> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            set(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(toObject(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read from the database: " + e.getMessage(), e);
        }
        return result;
    }

    // Runs one INSERT/UPDATE/DELETE with the given parameters.
    protected void execute(String sql, Object... params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            set(ps, params);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not write to the database: " + e.getMessage(), e);
        }
    }

    // Saves the row and its children together: either all of it is saved or none of it.
    private void write(String sql, T obj) {
        try {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                bind(ps, obj);
                ps.executeUpdate();
                saveChildren(obj);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save to the database: " + e.getMessage(), e);
        }
    }

    private String insertSql() {
        String[] cols = columns();
        StringBuilder marks = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            marks.append(i > 0 ? ", " : "").append("?");
        }
        return "INSERT INTO " + table() + " (" + String.join(", ", cols) + ") VALUES (" + marks + ")";
    }

    // ---------- helpers for subclasses ----------

    // Reads one row of another table (used for child rows such as slots or offers).
    protected interface RowReader<R> {
        R read(ResultSet rs) throws SQLException;
    }

    protected <R> List<R> rows(String sql, RowReader<R> reader, Object... params) throws SQLException {
        List<R> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            set(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(reader.read(rs));
                }
            }
        }
        return result;
    }

    // Like execute(), but lets the SQLException through so saveChildren() can roll back.
    protected void run(String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            set(ps, params);
            ps.executeUpdate();
        }
    }

    // Fills the ? marks in order. Dates and enums are stored as text, null stays NULL.
    protected static void set(PreparedStatement ps, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            Object v = values[i];
            if (v == null) {
                ps.setNull(i + 1, java.sql.Types.NULL);
            } else if (v instanceof Integer || v instanceof String) {
                ps.setObject(i + 1, v);
            } else if (v instanceof Boolean b) {
                ps.setInt(i + 1, b ? 1 : 0);
            } else {
                ps.setString(i + 1, v.toString());
            }
        }
    }

    protected static int intOrZero(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? 0 : value;
    }

    protected static LocalDate date(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalDate.parse(text);
    }

    protected static LocalTime time(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalTime.parse(text);
    }

    protected static LocalDateTime dateTime(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalDateTime.parse(text);
    }
}
