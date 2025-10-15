package fun.myia.pal.server.config;

import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.model.naming.PhysicalNamingStrategy;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;
import org.springframework.stereotype.Component;

/**
 * 自定义物理命名策略，保留驼峰命名（不转换为蛇形）
 */
@Component
public class CustomCamelCasePhysicalNamingStrategy implements PhysicalNamingStrategy {

    @Override
    public Identifier toPhysicalCatalogName(Identifier name, JdbcEnvironment jdbcEnvironment) {
        return name;
    }

    @Override
    public Identifier toPhysicalSchemaName(Identifier name, JdbcEnvironment jdbcEnvironment) {
        return name;
    }

    @Override
    public Identifier toPhysicalTableName(Identifier name, JdbcEnvironment jdbcEnvironment) {
        // 直接使用原始表名（保留驼峰）
        return convertToSnakeCase(name);
    }

    @Override
    public Identifier toPhysicalSequenceName(Identifier name, JdbcEnvironment jdbcEnvironment) {
        return convertToSnakeCase(name);
    }

    @Override
    public Identifier toPhysicalColumnName(Identifier name, JdbcEnvironment jdbcEnvironment) {
        // 直接使用原始列名（保留驼峰）
        return convertToSnakeCase(name);
    }

    private Identifier convertToSnakeCase(Identifier name) {
        if (name == null) {
            return null;
        }
        String text = name.getText();
        // 使用正则表达式将驼峰转换为蛇形
        String snakeCase = text.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
        return Identifier.toIdentifier(snakeCase, name.isQuoted());
    }
}