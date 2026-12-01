package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.Resource;
import model.ResourceType;

public class ResourceMapper extends AbstractSqliteMapper<Resource> {

    public ResourceMapper(Connection connection) {
        super(connection);
    }

    @Override
    protected String table() { return "resource"; }

    @Override
    protected String idColumn() { return "resource_id"; }

    @Override
    protected String[] columns() {
        return new String[] {"resource_id", "name", "type"};
    }

    @Override
    protected int idOf(Resource r) { return r.getResourceId(); }

    @Override
    protected Resource toObject(ResultSet rs) throws SQLException {
        return new Resource(rs.getInt("resource_id"), rs.getString("name"), ResourceType.valueOf(rs.getString("type")));
    }

    @Override
    protected void bind(PreparedStatement ps, Resource r) throws SQLException {
        set(ps, r.getResourceId(), r.getName(), r.getType());
    }
}
