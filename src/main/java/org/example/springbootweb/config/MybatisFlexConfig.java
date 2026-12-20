package org.example.springbootweb.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Flex 配置
 * MapperScan 单独放在配置类里，避免影响 @WebMvcTest 等 Web 层切片测试
 */
@Configuration
@MapperScan("org.example.springbootweb.mapper")
public class MybatisFlexConfig {
}
