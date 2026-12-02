package com.courseshare.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.courseshare.common.handler.MybatisMetaObjectHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.bind.annotation.ControllerAdvice;

import javax.sql.DataSource;

/**
 * RootConfig：Spring根容器配置类（父容器）
 * 职责：注册数据源、MyBatisPlus、事务、加密器、Jackson序列化等底层公共Bean
 * 约定：根容器不加载Controller、全局异常处理器，交给Web子容器加载
 */
@Configuration
// 开启Spring注解式事务管理，配合@Transactional使用
@EnableTransactionManagement
// 扫描Mapper接口，支持com.courseshare下任意层级的mapper包
@MapperScan("com.courseshare.**.mapper")
// 加载主配置文件
@PropertySource("classpath:application.properties")
// 加载本地开发配置，ignoreResourceNotFound=true表示文件不存在时不抛异常（本地环境可选）
@PropertySource(value = "classpath:application-local.properties", ignoreResourceNotFound = true)
@ComponentScan(
        basePackages = "com.courseshare",
        excludeFilters = {
                // 排除标记@Controller的类，Controller由Web子容器扫描
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
                // 排除全局异常处理器@ControllerAdvice，属于Web层组件
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = ControllerAdvice.class),
                // 排除WebConfig配置类，WebConfig属于DispatcherServlet子容器配置，避免父子容器重复加载
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = WebConfig.class)
        }
)
public class RootConfig {

    /**
     * 占位符解析器，用于解析@Value("${xxx}")配置占位符
     * 必须声明为static，保证在Bean实例化之前优先加载
     * 注：SpringBoot环境一般不需要手动配置，原生SSM环境需要
     */
    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }

    /**
     * 数据源Bean：HikariCP连接池（高性能JDBC连接池）
     * destroyMethod = "close"：容器销毁时自动关闭连接池，释放资源
     * @param driver jdbc驱动类名
     * @param url 数据库连接地址
     * @param username 数据库账号
     * @param password 数据库密码
     * @param maximumPoolSize 连接池最大连接数，默认值10
     * @param minimumIdle 连接池最小空闲连接数，默认值2
     * @param connectionTimeout 获取连接超时时间，单位ms，默认30000ms
     * @return Hikari数据源实例
     */
    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource(
            @Value("${jdbc.driver}") String driver,
            @Value("${jdbc.url}") String url,
            @Value("${jdbc.username}") String username,
            @Value("${jdbc.password}") String password,
            @Value("${jdbc.pool.maximum-size:10}") int maximumPoolSize,
            @Value("${jdbc.pool.minimum-idle:2}") int minimumIdle,
            @Value("${jdbc.pool.connection-timeout:30000}") long connectionTimeout) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setDriverClassName(driver);
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setMaximumPoolSize(maximumPoolSize);
        dataSource.setMinimumIdle(minimumIdle);
        dataSource.setConnectionTimeout(connectionTimeout);
        dataSource.setPoolName("CourseSharePool"); // 连接池名称，方便日志区分
        return dataSource;
    }

    /**
     * MyBatisPlus拦截器配置
     * 内置插件：分页插件 + 乐观锁插件
     * @return MybatisPlus拦截器链
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // MySQL分页插件
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L); // 单页最大条数限制，防止超大分页
        pagination.setOverflow(false); // overflow=false：超过maxLimit时不自动调整，直接按maxLimit截断
        interceptor.addInnerInterceptor(pagination);
        // 乐观锁插件：配合@Version字段实现版本号乐观锁更新
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }

    /**
     * 构建MyBatis SqlSessionFactory，使用MyBatisPlus提供的工厂Bean
     * @param dataSource 数据源
     * @param mybatisPlusInterceptor MP拦截器（分页、乐观锁）
     * @param metaObjectHandler 自动填充处理器（创建时间、更新时间、创建人等）
     * @return SqlSessionFactory
     * @throws Exception 资源加载异常（xml mapper读取失败等）
     */
    @Bean
    public SqlSessionFactory sqlSessionFactory(
            DataSource dataSource,
            MybatisPlusInterceptor mybatisPlusInterceptor,
            MybatisMetaObjectHandler metaObjectHandler) throws Exception {
        // MyBatis原生配置项
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true); // 开启下划线转驼峰：db字段 user_name -> 属性 userName
        configuration.setCacheEnabled(false); // 关闭二级缓存，按需开启
        configuration.setCallSettersOnNulls(true); // 查询结果为null时也调用setter，避免前端拿不到字段key

        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(configuration);
        factory.setPlugins(mybatisPlusInterceptor); // 注册拦截器插件

        // MP全局配置：自动填充处理器
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setMetaObjectHandler(metaObjectHandler);
        factory.setGlobalConfig(globalConfig);

        // 扫描xml mapper文件，classpath*支持多jar包内扫描
        factory.setMapperLocations(new org.springframework.core.io.support.PathMatchingResourcePatternResolver()
                .getResources("classpath*:mapper/**/*.xml"));
        return factory.getObject();
    }

    /**
     * 事务管理器，基于JDBC数据源的事务管理器
     * @param dataSource 数据源
     * @return 事务管理器，供@Transactional使用
     */
    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    /**
     * 密码加密器：BCrypt单向哈希加密
     * 加盐，每次加密结果不一样，校验时使用matches方法，不要自己对比密文
     * @return BCrypt密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Jackson序列化器配置Bean
     * 适配Java8+时间类型（LocalDateTime等），时间输出为字符串而不是时间戳
     * @return ObjectMapper
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule()) // 注册JavaTime模块，支持LocalDate/LocalDateTime序列化
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS); // 禁止把日期序列化为时间戳数字
    }
}
