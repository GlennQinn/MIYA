package fun.myia.pal.server.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;  
  
/**  
 * 
 */
@Configuration  
@EnableTransactionManagement  
@EnableJpaRepositories(entityManagerFactoryRef = "entityManagerFactory",  
    transactionManagerRef = "transactionManagerPrimary",  
    basePackages = {"fun.myia.pal.server.repository"},
    excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX,
                                            pattern = "fun\\.myia\\.pal\\.server\\.repository\\.dify\\..+"))
// 第一个数据源JpaRepository所在
public class PrimaryConfig {  
  
}

