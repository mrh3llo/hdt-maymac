import java.nio.file.*;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.Properties;

/** Chỉ làm việc với container kiểm thử localhost/payroll_test; không đọc .env thật. */
class VerifyPostgres {
    public static void main(String[] args) throws Exception {
        Properties values=new Properties();
        try(Reader r=Files.newBufferedReader(Path.of("logs/postgres-test.env"),StandardCharsets.UTF_8)){values.load(r);}
        Properties properties=new Properties();
        properties.setProperty("user","postgres");properties.setProperty("password",values.getProperty("POSTGRES_PASSWORD"));
        properties.setProperty("connectTimeout","5");
        try(var db=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55432/payroll_test",properties)){
            try(var s=db.createStatement();var r=s.executeQuery("select current_database(),(select count(*) from information_schema.tables where table_schema='public')")){
                r.next();if(!r.getString(1).equals("payroll_test"))throw new IllegalStateException("Sai database kiểm thử.");
                System.out.println("PostgreSQL kết nối; bảng public hiện có: "+r.getInt(2));
                if(args.length==0)return;
                if(args[0].equals("upgrade-check")){upgrade(properties);return;}
                if(args[0].equals("init")&&r.getInt(2)!=0)throw new IllegalStateException("DB không trống; không tự xóa hoặc ghi đè.");
            }
            if(args[0].equals("init")){
                try(var s=db.createStatement()){s.execute("do $$ begin if not exists(select 1 from pg_roles where rolname='anon') then create role anon nologin; end if; if not exists(select 1 from pg_roles where rolname='authenticated') then create role authenticated nologin; end if; end $$;");}
                run(db,"supabase/schema.sql");
                run(db,"supabase/seed.sql");
                run(db,"supabase/tests/schema-check.sql");
                run(db,"supabase/tests/seed-check.sql");
            }else for(String file:args)run(db,file);
        }catch(SQLException error){
            System.err.println("SQLSTATE="+error.getSQLState()+"; "+error.getMessage());
            System.exit(1);
        }
    }
    static void upgrade(Properties properties)throws Exception {
        String name="maymac_upgrade_"+java.util.UUID.randomUUID().toString().replace("-","");
        try(var admin=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55432/payroll_test",properties);var s=admin.createStatement()){s.execute("create database "+name);}
        try(var db=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55432/"+name,properties)){
            try(var s=db.createStatement()){s.execute(Files.readString(Path.of("target/schema-before-api.sql"),StandardCharsets.UTF_8));}
            run(db,"supabase/seed.sql");
            run(db,"supabase/upgrade-api.sql");
            run(db,"supabase/tests/schema-check.sql");
            run(db,"supabase/tests/seed-check.sql");
            for(String file:java.util.List.of("supabase/seed.sql","supabase/upgrade-api.sql")){
                boolean blocked=false;
                try{run(db,file);}catch(SQLException expected){blocked=true;try(var s=db.createStatement()){s.execute("rollback");}}
                if(!blocked)throw new IllegalStateException("Guard không chặn chạy lại: "+file);
                System.out.println("PASS guard chạy lại "+file);
            }
            run(db,"supabase/tests/seed-check.sql");
        }
    }
    static void run(Connection db,String file)throws Exception {
        if(!file.startsWith("supabase/")||file.contains("delete")||file.contains(".."))throw new IllegalArgumentException("Không cho chạy script reset/đường dẫn ngoài Supabase.");
        try(var statement=db.createStatement()){
            statement.execute(Files.readString(Path.of(file),StandardCharsets.UTF_8));
            while(statement.getMoreResults()||statement.getUpdateCount()!=-1){}
            System.out.println("PASS "+file);
        }
    }
}
