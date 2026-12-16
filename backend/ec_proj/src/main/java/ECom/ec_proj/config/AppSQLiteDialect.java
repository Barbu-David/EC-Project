package ECom.ec_proj.config;

import org.hibernate.community.dialect.SQLiteDialect;
import org.hibernate.community.dialect.identity.SQLiteIdentityColumnSupport;
import org.hibernate.dialect.identity.IdentityColumnSupport;
import org.hibernate.type.SqlTypes;

/**
 * Works around a schema-generation bug in hibernate-community-dialects 7.4.x:
 * the stock SQLiteDialect writes identity columns with no type at all ("id,").
 * Such a column is not an alias for SQLite's rowid, so every generated id stays
 * NULL in the table and entities load back as null. That only shows up when
 * Hibernate creates the tables (a fresh database, or the in-memory test database).
 *
 * Fix: declare 64-bit integer columns as "integer" (SQLite integers are 64-bit
 * anyway) and write the type for identity columns, so ids become
 * "id integer ... primary key (id)", which SQLite treats as the rowid.
 */
public class AppSQLiteDialect extends SQLiteDialect {

    private static final IdentityColumnSupport IDENTITY_SUPPORT = new SQLiteIdentityColumnSupport() {
        @Override
        public boolean hasDataTypeInIdentityColumn() {
            return true;
        }

        @Override
        public String getIdentityColumnString(int type) {
            return "";
        }
    };

    @Override
    protected String columnType(int sqlTypeCode) {
        if (sqlTypeCode == SqlTypes.BIGINT) {
            return "integer";
        }
        return super.columnType(sqlTypeCode);
    }

    @Override
    public IdentityColumnSupport getIdentityColumnSupport() {
        return IDENTITY_SUPPORT;
    }
}
