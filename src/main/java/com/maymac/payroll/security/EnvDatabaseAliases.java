package com.maymac.payroll.security;

import java.util.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.*;

/** File properties không tự ánh xạ tên uppercase như biến môi trường hệ điều hành. */
public class EnvDatabaseAliases implements EnvironmentPostProcessor,Ordered {
    public int getOrder(){return ConfigDataEnvironmentPostProcessor.ORDER+1;}
    public void postProcessEnvironment(ConfigurableEnvironment env,SpringApplication application){
        Map<String,Object> aliases=new LinkedHashMap<>();
        for(String key:List.of("url","username","password")){
            String value=env.getProperty("SPRING_DATASOURCE_"+key.toUpperCase(Locale.ROOT));
            if(value!=null)aliases.put("spring.datasource."+key,value);
        }
        env.getPropertySources().addAfter(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,new MapPropertySource("maymac-env-database-aliases",aliases));
    }
}
