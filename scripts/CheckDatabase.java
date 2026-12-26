import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Kết nối chỉ đọc cấu hình, chạy SELECT kiểm tra; không sửa schema/dữ liệu. */
class CheckDatabase {
    static String value(Properties env,String canonical,String uppercase,String alias){
        String system=System.getenv(uppercase);
        if(system!=null)return system;
        return env.getProperty(canonical,env.getProperty(uppercase,alias==null?null:env.getProperty(alias)));
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 1 || (args.length == 1 && !java.util.Set.of("--catalog","--functions").contains(args[0]))) {
            System.err.println("Chỉ hỗ trợ kiểm tra kết nối, --catalog hoặc --functions chỉ đọc.");System.exit(2);
        }
        Properties env = new Properties();
        Path file = Path.of(".env");
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                env.load(reader);
            }
        }
        env.putAll(System.getenv());
        String url = value(env,"spring.datasource.url","SPRING_DATASOURCE_URL",null);
        String user = value(env,"spring.datasource.username","SPRING_DATASOURCE_USERNAME","DB_USERNAME");
        String password = value(env,"spring.datasource.password","SPRING_DATASOURCE_PASSWORD","DB_PASSWORD");
        String host = env.getProperty("DB_HOST");
        if (url == null || url.isBlank()) {
            for (String key : new String[] { "DB_HOST", "DB_USERNAME", "DB_PASSWORD" }) {
                if (env.getProperty(key, "").isBlank()) {
                    System.err.println("MISSING: " + key);
                    System.exit(2);
                }
            }
            url = "jdbc:postgresql://" + host + ":" + env.getProperty("DB_PORT", "5432")
                    + "/" + env.getProperty("DB_DATABASE", "postgres")
                    + "?sslmode=" + env.getProperty("DB_SSLMODE", "require");
        }
        if (user == null || user.isBlank() || password == null || password.isBlank()) {
            System.err.println("MISSING: database username/password");
            System.exit(2);
        }
        Properties jdbc = new Properties();
        jdbc.setProperty("user", user);
        jdbc.setProperty("password", password);
        jdbc.setProperty("connectTimeout", "10");
        jdbc.setProperty("socketTimeout", "10");
        DriverManager.setLoginTimeout(15);
        try (var connection = DriverManager.getConnection(url, jdbc)) {
            connection.setAutoCommit(false);
            connection.setReadOnly(true);
            if(args.length==1){catalog(connection,args[0].equals("--functions"));connection.rollback();return;}
            try (var statement = connection.createStatement()) {
                statement.setQueryTimeout(10);
                try (var rs = statement.executeQuery(
                        "select current_database(), (select count(*) from information_schema.tables "
                        + "where table_schema='public' and table_name in ('nhan_vien','tai_khoan','phieu_luong'))")) {
                    rs.next();
                    System.out.println("CONNECTED; core payroll tables visible: " + rs.getInt(2) + "/3");
                }
            }
        } catch (SQLException error) {
            // Không in URL, username, mật khẩu hoặc server error có thể chứa thông tin riêng.
            System.err.println("CONNECTION_FAILED; SQLSTATE=" + error.getSQLState());
            Throwable cause = error;
            while (cause.getCause() != null) { cause = cause.getCause(); }
            System.err.println("CAUSE=" + cause.getClass().getSimpleName());
            System.exit(1);
        }
    }

    static void catalog(java.sql.Connection connection,boolean functions) throws SQLException {
        String[] queries=functions?new String[]{
            "select 'READ_ONLY', current_setting('transaction_read_only')",
            "select 'FUNCTION_BODY',p.proname,encode(convert_to(pg_get_functiondef(p.oid),'UTF8'),'base64') from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,3)='fn_' order by p.proname,pg_get_function_identity_arguments(p.oid)"
        }:new String[]{
            "select 'READ_ONLY', current_setting('transaction_read_only')",
            "select 'TABLE', c.relname, c.relrowsecurity::text, c.relforcerowsecurity::text from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind in ('r','p') order by c.relname",
            "select 'COLUMN', table_name, column_name, data_type, coalesce(character_maximum_length::text,''), coalesce(numeric_precision::text,''), coalesce(numeric_scale::text,''), is_nullable, is_identity, md5(coalesce(column_default,'')) from information_schema.columns where table_schema='public' order by table_name,ordinal_position",
            "select 'CONSTRAINT', c.relname, x.conname, pg_get_constraintdef(x.oid) from pg_constraint x join pg_class c on c.oid=x.conrelid join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' order by c.relname,x.conname",
            "select 'INDEX', tablename, indexname, indexdef from pg_indexes where schemaname='public' order by tablename,indexname",
            "select 'TRIGGER', c.relname, t.tgname, t.tgenabled::text, pg_get_triggerdef(t.oid) from pg_trigger t join pg_class c on c.oid=t.tgrelid join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and not t.tgisinternal order by c.relname,t.tgname",
            "select 'FUNCTION', p.proname, pg_get_function_identity_arguments(p.oid), md5(replace(pg_get_functiondef(p.oid),chr(13),'')) from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,3)='fn_' order by p.proname,pg_get_function_identity_arguments(p.oid)",
            "select 'POLICY', tablename, policyname, roles::text, cmd, md5(coalesce(qual,'')), md5(coalesce(with_check,'')) from pg_policies where schemaname='public' order by tablename,policyname",
            "select 'ROLE', case when rolname=current_user then 'CURRENT' else rolname end, rolsuper::text, rolbypassrls::text, rolcreaterole::text from pg_roles where rolname in (current_user,'payroll_backend','anon','authenticated') order by 2",
            "select 'PRIVILEGE', c.relname, r.rolname, has_table_privilege(r.oid,c.oid,'SELECT')::text, has_table_privilege(r.oid,c.oid,'INSERT')::text, has_table_privilege(r.oid,c.oid,'UPDATE')::text, has_table_privilege(r.oid,c.oid,'DELETE')::text from pg_class c join pg_namespace n on n.oid=c.relnamespace cross join pg_roles r where n.nspname='public' and c.relkind in ('r','p') and r.rolname in ('payroll_backend','anon','authenticated') order by c.relname,r.rolname",
            "select 'SCHEMA_ACCESS',rolname,has_schema_privilege(oid,'public','USAGE')::text from pg_roles where rolname in ('payroll_backend','anon','authenticated') order by rolname",
            "select 'SEQUENCE_ACCESS',c.relname,r.rolname,has_sequence_privilege(r.oid,c.oid,'USAGE')::text from pg_class c join pg_namespace n on n.oid=c.relnamespace cross join pg_roles r where n.nspname='public' and c.relkind='S' and r.rolname in ('payroll_backend','anon','authenticated') order by c.relname,r.rolname"
        };
        for(String query:queries){
            try(var statement=connection.createStatement()){
                statement.setQueryTimeout(10);
                try(var rows=statement.executeQuery(query)){
                    while(rows.next()){
                        var fields=new java.util.ArrayList<String>();
                        for(int i=1;i<=rows.getMetaData().getColumnCount();i++)
                            fields.add(java.util.Objects.toString(rows.getObject(i),"").replace("\\","\\\\").replace("\t","\\t").replace("\r","\\r").replace("\n","\\n"));
                        System.out.println(String.join("\t",fields));
                    }
                }
            }
        }
    }
}
