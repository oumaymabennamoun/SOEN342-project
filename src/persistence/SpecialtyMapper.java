package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.Specialty;

public class SpecialtyMapper extends AbstractSqliteMapper<Specialty> {

    public SpecialtyMapper(Connection connection) {
        super(connection);
    }

    @Override
    protected String table() { return "specialty"; }

    @Override
    protected String idColumn() { return "specialty_id"; }

    @Override
    protected String[] columns() {
        return new String[] {"specialty_id", "name", "referral_required"};
    }

    @Override
    protected int idOf(Specialty s) { return s.getSpecialtyId(); }

    @Override
    protected Specialty toObject(ResultSet rs) throws SQLException {
        return new Specialty(rs.getInt("specialty_id"), rs.getString("name"), rs.getInt("referral_required") != 0);
    }

    @Override
    protected void bind(PreparedStatement ps, Specialty s) throws SQLException {
        set(ps, s.getSpecialtyId(), s.getName(), s.requiresReferral());
    }
}
