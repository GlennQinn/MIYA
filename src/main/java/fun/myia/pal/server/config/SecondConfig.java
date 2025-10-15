package fun.myia.pal.server.config;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.HashMap;

/**  
 * 
 */
@Configuration  
@EnableTransactionManagement  
@EnableJpaRepositories(entityManagerFactoryRef = "secondEntityManagerFactory",  
    transactionManagerRef = "transactionManagerSecond",  
    basePackages = {"fun.myia.pal.server.repository.dify"})  // 第二个数据源JpaRepository所在
public class SecondConfig {
    @Autowired
    @Qualifier("secondDataSource") // 假设你已经定义了一个名为 secondDataSource 的 DataSource Bean
    private DataSource secondDataSource;

    @Bean(name = "secondEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean secondEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("secondDataSource") DataSource secondDataSource
    ) {
        HashMap<String, Object> properties = new HashMap<>();
        properties.put("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        // 你可以在这里添加其他 Hibernate 属性

        return builder
                .dataSource(secondDataSource)
                .packages("fun.myia.pal.server.entity.dify") // 替换为你的 DifyMessage 实体类所在的包
                .persistenceUnit("secondPersistenceUnit") // 可以自定义持久化单元的名称
                .properties(properties)
                .build();
    }

    @Bean(name = "transactionManagerSecond")
    public PlatformTransactionManager transactionManagerSecond(
            @Qualifier("secondEntityManagerFactory") EntityManagerFactory entityManagerFactory
    ) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
