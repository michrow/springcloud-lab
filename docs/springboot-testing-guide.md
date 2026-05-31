# Spring Boot 单元测试知识点

## 一、测试框架概述

Spring Boot 提供了一套完整的测试支持框架，它基于业界最流行的测试框架进行整合，开箱即用。通过引入 `spring-boot-starter-test` 依赖，可以同时获得 JUnit 5、AssertJ、Mockito 和 Spring Test 等测试框架的支持，无需额外配置。

### 1.1 核心依赖说明

`spring-boot-starter-test` 是 Spring Boot 为测试提供的启动器依赖，**包含了测试所需的所有核心框架**。这意味着我们不需要单独引入 JUnit、AssertJ 或 Mockito 的依赖，Spring Boot 已经帮我们做好了版本管理和整合工作。

主要包含的测试框架及其作用：

| 框架 | 作用 | 说明 |
|------|------|------|
| **JUnit 5** | 测试框架核心 | Spring Boot 2.4+ 默认使用 JUnit 5，是 Java 单元测试的事实标准 |
| **AssertJ** | 流式断言库 | 提供更流畅、更易读的断言语法，支持链式调用 |
| **Mockito** | Mock 对象框架 | 用于创建测试替身，模拟依赖对象的行为 |
| **Spring Test** | Spring 测试支持 | 提供 Spring 容器测试、MockMvc 等集成测试能力 |
| **HtmlUnit** | Web 页面测试 | 用于测试 Web 页面，可以无浏览器渲染 HTML |
| **JsonPath** | JSON 断言 | 提供类似 XPath 的 JSON 数据查询和断言能力 |

```xml
<!-- Spring Boot Test 依赖 (已包含以下所有) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- 注意：spring-boot-starter-test 包含的依赖版本由 Spring Boot 统一管理，
     不需要也不应该单独引入以下依赖（除非需要特定版本）
     - JUnit 5 (junit-jupiter)
     - AssertJ
     - Mockito
     - Spring Test
     - HtmlUnit
     - JsonPath
     - Jackson
-->
```

### 1.2 测试注解层次结构

Spring Boot Test 提供了多种**测试切片注解**，每个注解只加载应用上下文的一部分，这使得测试可以更快地启动并专注于特定层面。

**为什么要使用切片测试？**
- **加载速度**：完整应用上下文可能需要数十秒启动，切片测试只需几秒
- **隔离性**：只测试关注的部分，不受其他组件影响
- **专注性**：明确测试边界，更容易发现问题

```
@SpringBootTest                    # 完整应用上下文（启动最慢，适合集成测试）
    │
    ├── @WebMvcTest          # 只加载 Web 层（Controller、Filter、Interceptor）
    │                        # 适用于：Controller 层测试
    │
    ├── @WebFluxTest         # 只加载 WebFlux 层（响应式 Web 测试）
    │                        # 适用于：WebFlux Controller 测试
    │
    ├── @DataJpaTest         # 只加载 JPA 相关配置
    │                        # 适用于：Repository 测试，自动配置内存数据库
    │
    ├── @DataMongoTest       # 只加载 MongoDB 相关配置
    │                        # 适用于：MongoDB Repository 测试
    │
    ├── @DataRedisTest       # 只加载 Redis 相关配置
    │                        # 适用于：Redis Repository 测试
    │
    ├── @JdbcTest            # 简化 JDBC 配置（无 JPA）
    │                        # 适用于：JDBC 测试
    │
    ├── @JsonTest            # 只加载 JSON 序列化/反序列化配置
    │                        # 适用于：JSON 序列化测试
    │
    ├── @RestClientTest      # 只加载 REST 客户端相关配置
    │                        # 适用于：REST 客户端测试
    │
    └── @BootTestConfiguration # 自定义测试配置，与 @Configuration 类似
```

**选择建议**：
- 如果测试需要真实 Spring 容器（如测试事务），使用 `@SpringBootTest`
- 如果只测试 Web 层（Controller），使用 `@WebMvcTest`
- 如果只测试数据层（Repository），使用 `@DataJpaTest` 或自定义切片

---

## 二、JUnit 5 核心注解详解

JUnit 5 是 Java 8 以后推出的新一代测试框架，相比 JUnit 4 有重大改进。Spring Boot 2.4 开始默认使用 JUnit 5，不再支持 JUnit 4（但可以通过配置兼容）。

### 2.1 基础测试注解

JUnit 5 提供了一系列基础注解来标记和配置测试方法。**正确理解这些注解是编写测试的基础**。

| 注解 | 说明 | 使用场景 |
|------|------|----------|
| `@Test` | **必须注解**，标记方法为测试方法 | 任何测试方法都需要此注解 |
| `@DisplayName` | 为测试指定可读性更好的显示名称 | 测试类或方法上，提高报告可读性 |
| `@Disabled` | 临时禁用测试 | 跳过正在修复的测试、有已知问题的测试 |
| `@Tag` | 为测试添加标签，用于分组过滤 | 按标签选择性地运行测试，如 @Tag("slow") |

**使用建议**：
- `@DisplayName` 推荐使用**中文描述**，可以清晰地表达测试意图
- `@Disabled` 应该添加**原因说明**，方便团队了解为什么跳过
- `@Tag` 可以替代 JUnit 4 中的测试分组概念，用于 Maven/Spring 标签过滤

```java
@DisplayName("用户服务测试")
@Tag("service")  // 可用于 Maven: mvn test -Dgroups="service"
class UserServiceTest {

    @Test
    @DisplayName("查询用户 - 成功场景")
    void testFindUser() {
        // 测试逻辑
    }

    @Test
    @Disabled("等待修复 Bug #123 - 用户名特殊字符处理问题")
    void testPending() {
        // 不会执行
    }
}
```

### 2.2 生命周期注解执行顺序

JUnit 5 提供了四个生命周期注解，用于在测试执行的不同阶段进行初始化和清理工作。**理解执行顺序对于正确配置测试资源非常重要**。

执行顺序图解（**一个测试方法的完整生命周期**）：

```
┌─────────────────────────────────────────────────────┐
│                    测试类实例化                         │
│           （每个测试方法都会创建新实例）                    │
└─────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────┐
│ @BeforeAll (static) - 类级别初始化                    │
│   • 必须是 static 方法                               │
│   • 只执行一次（在所有测试之前）                         │
│   • 用于初始化expensive（昂贵）资源，如数据库连接         │
│   • 如果初始化失败，所有测试都不会执行                    │
└─────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────┐
│              @BeforeEach - 每个测试前                 │
│   • 每个测试方法执行前都会调用                          │
│   • 用于准备测试数据、重置状态                          │
│   • 注意：实例变量会在每个测试后重新创建                  │
│                        │                            │
│                   ┌────┴────┐                       │
│                   │  @Test  │  ← 被测试的方法        │
│                   └────┬────┘                       │
│                        │                            │
│              @AfterEach - 每个测试后                 │
│   • 每个测试方法执行后都会调用                          │
│   • 用于清理测试数据、释放临时资源                       │
└─────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────┐
│ @AfterAll (static) - 类级别清理                      │
│   • 必须是 static 方法                               │
│   • 只执行一次（在所有测试之后）                         │
│   • 用于释放 @BeforeAll 分配的资源                    │
└─────────────────────────────────────────────────────┘
```

**关键理解点**：

1. **@BeforeAll 和 @AfterAll 必须是 static**：因为它们在实例创建之前和之后执行
2. **每个测试方法都会创建新的测试类实例**：这是 JUnit 5 的改进，确保测试隔离
3. **实例变量在每个测试之间不共享**：避免了测试顺序依赖问题

**使用场景示例**：

```java
class LifecycleDemoTest {

    private static Connection dbConnection;  // 共享连接

    @BeforeAll
    static void initAll() {
        // 初始化昂贵资源（数据库连接、线程池等）
        // 只执行一次
        dbConnection = Database.connect();
    }

    @BeforeEach
    void setUp() {
        // 每个测试前执行
        // 准备测试数据
    }

    @Test
    void testOne() { }

    @Test
    void testTwo() { }

    @AfterEach
    void tearDown() {
        // 每个测试后执行
        // 清理测试数据
    }

    @AfterAll
    static void cleanAll() {
        // 释放资源
        dbConnection.close();
    }
}
```

### 2.3 测试执行顺序

**默认情况下，JUnit 5 不保证测试方法的执行顺序**。这实际上是**好事**，因为它强制测试之间保持独立。

如果确实需要控制执行顺序（如测试有依赖关系，或为了更容易复现问题），可以使用以下方式：

| 方式 | 说明 | 使用场景 |
|------|------|----------|
| `@TestMethodOrder(MethodOrderer.MethodName.class)` | 按方法名字母顺序 | 简单场景 |
| `@TestMethodOrder(MethodOrderer.DisplayName.class)` | 按 @DisplayName 排序 | 需要中文显示顺序 |
| `@TestMethodOrder(MethodOrderer.OrderAnnotation.class)` | 按 @Order 注解排序 | **最常用**，显式指定顺序 |
| `@TestMethodOrder(MethodOrderer.Random.class)` | 随机顺序 | 检测测试间依赖 |

**注意**：即使可以使用 @Order 控制顺序，**仍然强烈建议测试之间保持独立**，不要依赖执行顺序。

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)  // 按 @Order 注解排序
class OrderedTest {

    @Test
    @Order(3)  // 第三个执行
    void third() { }

    @Test
    @Order(1)  // 第一个执行
    void first() { }

    @Test
    @Order(2)  // 第二个执行
    void second() { }
}
```

---

## 三、条件测试执行

**条件测试允许我们根据特定条件（如操作系统、JVM 版本、环境变量等）动态决定是否执行某个测试。** 这在跨平台测试、特定环境验证等场景下非常有用。

**使用场景**：
- 跨平台测试：某些功能只在特定操作系统上验证
- JDK 版本测试：新特性只在特定 JDK 版本上测试
- CI/CD 区分：只在 CI 环境执行特定测试
- 功能开关：某些功能需要特定配置才启用

### 3.1 基于系统的条件

`@EnabledOnOs` 和 `@DisabledOnOs` 注解用于控制测试是否在特定操作系统上执行。这对于**平台相关功能测试**非常有用。

**常用操作系统枚举值**：`OS.LINUX`、`OS.MAC`、`OS.WINDOWS`、`OS.SOLARIS`、`OS.AIX` 等。

**注意**：这里的 OS 是 `org.junit.jupiter.api.condition.OS` 类，不是 `java.lang.OperatingSystem`。

```java
// 场景1：只在 Linux 上运行（如文件路径测试）
@Test
@EnabledOnOs(OS.LINUX)
void testOnLinux() { }

// 场景2：只在 Windows 上运行
@Test
@EnabledOnOs(OS.WINDOWS)
void testOnWindows() { }

// 场景3：支持多个操作系统
@Test
@EnabledOnOs({OS.LINUX, OS.MAC})  // Linux 或 Mac
void testOnLinuxOrMac() { }

// 场景4：在 Windows 上禁用
@Test
@DisabledOnOs(OS.WINDOWS)
void notOnWindows() { }
```

### 3.2 基于 JVM 条件的测试

`@EnabledOnJre` 和 `@DisabledOnJre` 注解用于控制测试是否在特定 JDK 版本上执行。这对于**JDK 版本相关特性测试**很有用。

**常用 JRE 枚举值**：`JRE.JAVA_8`、`JRE.JAVA_9`、`JRE.JAVA_10` ... `JRE.JAVA_21`、`JRE.JAVA_22`，以及 `JRE.ANY`（任意版本）。

```java
// 场景1：只在 Java 17+ 上运行（新特性测试）
@Test
@EnabledOnJre({JRE.JAVA_17, JRE.JAVA_21})
void testOnJava17Or21() { }

// 场景2：Java 8 上禁用
@Test
@DisabledOnJre(JRE.JAVA_8)
void notOnJava8() { }

// 场景3：Java 11 及以上
@Test
@EnabledForJreRange(min = JRE.JAVA_11)
void testMinJava11() { }
```

### 3.3 自定义条件

除了预定义的系统条件，JUnit 5 还支持**完全自定义的条件**，通过 `@EnabledIf` 和 `@DisabledIf` 注解实现。

**使用场景**：
- 根据系统属性启用/禁用测试
- 根据环境变量启用/禁用测试
- 根据配置文件启用/禁用测试
- 任意自定义条件逻辑

```java
// 场景1：根据系统属性启用
@Test
@EnabledIfSystemProperty(named = "build.profile", matches = "integration")
void testIntegrationOnly() {
    // 只在 -Dbuild.profile=integration 时运行
}

// 场景2：根据环境变量启用
@Test
@EnabledIfEnvironmentVariable(named = "CI", matches = "true")
void testCiOnly() {
    // 只在 CI=true 环境变量时运行
}

// 场景3：自定义条件方法
@Test
@EnabledIf("customCondition")
void testConditional() {
    // 只有 customCondition() 返回 true 时才执行
}

// 自定义条件方法（必须是类内可访问的方法）
boolean customCondition() {
    // 可以访问类属性进行复杂判断
    return System.getProperty("feature.x").equals("enabled");
}
```

---

## 四、Mockito 高级用法

Mockito 是 Java 领域最流行的 Mock 框架，用于创建测试替身（Test Double），隔离被测试类的依赖。**理解 Mockito 的各种用法是编写高质量单元测试的关键**。

### 4.1 @Mock vs @Spy 深度对比

这是 Mockito 中最容易混淆的概念。**简单来说**：
- `@Mock` 创建一个**完全的模拟对象**，所有方法都不会执行真实逻辑
- `@Spy` 创建一个**部分的模拟对象**，默认调用真实方法，只在被 stub 时才覆盖行为

**使用建议**：
- **优先使用 @Mock**：大多数情况下，我们希望完全控制被测试对象的依赖行为
- **使用 @Spy 的场景**：当需要测试真实方法与模拟方法混合存在的场景，或逐步过渡遗留代码的测试

**行为差异对比**：

| 行为 | @Mock | @Spy |
|------|-------|------|
| 方法调用 | 返回默认值（null、0、false、空集合） | 调用真实方法 |
| 添加元素 | 不执行任何操作 | 真实添加到集合 |
| 读取元素 | 返回 null | 真实从集合获取 |
| size() | 返回 0 | 返回真实大小 |
| 集合是否为空 | isEmpty() 返回 true | isEmpty() 返回 false |

```java
@ExtendWith(MockitoExtension.class)
class MockVsSpyDeepTest {

    // @Mock: 完全模拟，所有方法返回值都是默认值
    @Mock
    private List<String> mockList;

    // @Spy: 部分模拟，调用真实方法，除非被 stub
    @Spy
    private List<String> spyList = new ArrayList<>();

    @Test
    void mockBehavior() {
        // size() 返回默认值 0
        assertThat(mockList.size()).isEqualTo(0);
        // get(0) 返回默认值 null
        assertThat(mockList.get(0)).isNull();
        // add() 不执行任何操作
        mockList.add("test");
        // 仍然是空的
        assertThat(mockList).isEmpty();
    }

    @Test
    void spyBehavior() {
        // size() 调用真实方法，返回 0
        assertThat(spyList.size()).isEqualTo(0);
        // get(0) 调用真实方法，抛异常
        assertThatThrownBy(() -> spyList.get(0))
            .isInstanceOf(IndexOutOfBoundsException.class);

        // add() 调用真实方法
        spyList.add("test");
        assertThat(spyList).hasSize(1);
    }

    @Test
    void spyWithStubbing() {
        // 先调用真实方法
        spyList.add("real");

        // 覆盖 size() 方法
        doReturn(100).when(spyList).size();
        assertThat(spyList.size()).isEqualTo(100);

        // size() 仍然返回 100，但其他方法仍然调用真实方法
        assertThat(spyList).hasSize(1); // 这里调用真实方法
    }
}
```

### 4.2 @InjectMocks 自动注入

`@InjectMocks` 是 Mockito 提供的一个非常方便的注解，**它会自动将被 @Mock 注解的依赖注入到被测试对象中**。这大大减少了手动设置的工作量。

**工作原理**：
1. Mockito 会查找测试类中所有 @Mock 注解的字段
2. 尝试通过构造函数注入、setter 注入或字段注入的方式，将这些 Mock 对象注入到 @InjectMocks 标注的对象中
3. 优先使用构造函数注入

**限制**：
- `@InjectMocks` 不支持接口（因为无法确定实现类）
- 如果有多个构造函数，Mockito 会尝试使用可注入最多的那个
- 对于复杂的依赖注入场景，可能需要手动创建对象

```java
@ExtendWith(MockitoExtension.class)
class InjectMocksTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private UserService userService; // 自动注入 Mock 对象

    @Test
    void testAutoInjection() {
        // userService 内部已经注入了 userRepository 和 emailService
        User user = new User(1L, "Alice");
        when(userRepository.findById(1L)).thenReturn(user);

        User result = userService.getUser(1L);

        assertThat(result.getName()).isEqualTo("Alice");
        verify(userRepository).findById(1L);
    }
}
```

### 4.3 @MockBean vs @SpyBean (Spring 集成)

```java
@SpringBootTest
class SpringIntegrationTest {

    // @MockBean: 替换 Spring 容器中的 Bean
    @MockBean
    private ExternalApiService externalApiService;

    // @SpyBean: 包装 Spring 容器中的 Bean
    @SpyBean
    private UserRepository userRepository;

    @Autowired
    private PaymentService paymentService;

    @Test
    void testMockBean() {
        // ExternalApiService 被完全模拟
        when(externalApiService.getRate()).thenReturn(7.5);
        // 不会调用真实 API
        double rate = externalApiService.getRate();
        assertThat(rate).isEqualTo(7.5);
    }

    @Test
    void testSpyBean() {
        // UserRepository 保留真实方法，只在需要时覆盖
        doReturn(Optional.of(new User())).when(userRepository).findById(1L);

        User user = userRepository.findById(1L); // 返回 mock 值
        userRepository.save(new User()); // 调用真实方法
    }
}
```

### 4.4 深度 Stub (Deep Stubs)

**Deep Stubs（深度 Stub）** 是一种简化嵌套对象 Mock 的技术。当被测试代码依赖于嵌套对象链时（如 `orderService.getUser().getAddress().getCity()`），使用 Deep Stubs 可以避免创建多层 Mock 对象。

**使用场景**：
- 被测试方法需要访问深层嵌套对象的属性或方法
- 避免编写繁琐的多层 Mock 设置代码

```java
@ExtendWith(MockitoExtension.class)
class DeepStubsTest {

    @Mock
    private OrderService orderService;

    @Test
    void testDeepStubs() {
        // 使用 deep stubs 简化嵌套 mock
        // 无需为 getUser() 和 getAddress() 分别创建 Mock
        when(orderService.getUser().getAddress().getCity())
            .thenReturn("Beijing");

        String city = orderService.getUser().getAddress().getCity();
        assertThat(city).isEqualTo("Beijing");
    }
}
```

**深度 Stub 的限制（重要）**

深度 Stub 在某些场景下**不支持或行为不稳定**，特别是：

1. **Final 类或 Final 方法**：如 `HttpClient.response()` 返回的对象是 final 类
2. **Static 方法返回的对象**：如 `HttpResponse.statusCode()` 是静态方法
3. **第三方库的对象**：如 OkHttp、Apache HttpClient、RestTemplate 的响应对象

**问题示例**：

```java
@ExtendWith(MockitoExtension.class)
class HttpClientDeepStubTest {

    @Mock
    private HttpClient httpClient;

    @Test
    void testDeepStubHttpClient() {
        // ❌ 错误：假设 HttpClient.get() 返回一个 Response 对象，
        // 我们想 mock Response 的 getStatusCode() 方法
        // 这种深度 Stub 通常会失败
        when(httpClient.get(anyString()).getStatusCode()).thenReturn(200);
        when(httpClient.get(anyString()).getBody()).thenReturn("response body");
        // 问题：getStatusCode() 和 getBody() 通常返回的是真实对象，不是 Mock
    }
}
```

**解决方案：使用 thenAnswer() 动态创建返回对象**

```java
@ExtendWith(MockitoExtension.class)
class HttpClientAnswerTest {

    @Mock
    private HttpClient httpClient;

    @Test
    void testHttpClientWithAnswer() {
        // ✅ 正确：使用 thenAnswer 动态创建返回对象
        when(httpClient.get(anyString())).thenAnswer(invocation -> {
            // 创建一个真实的 Response 对象（不是 Mock）
            HttpResponse response = new HttpResponse();
            response.setStatusCode(200);
            response.setBody("response body");
            return response;
        });

        // 现在可以正常调用
        HttpResponse resp = httpClient.get("http://api.example.com");
        assertThat(resp.getStatusCode()).isEqualTo(200);
        assertThat(resp.getBody()).isEqualTo("response body");
    }
}
```

**更复杂的链式调用示例**：

```java
@Test
void testComplexChainWithAnswer() {
    // 如果需要 mock 链式调用的每一层
    when(httpClient.get(anyString())).thenAnswer(invocation -> {
        HttpResponse response = new HttpResponse();
        response.setStatusCode(200);
        // 嵌套对象也需要在 answer 中创建
        response.setHeaders(new HttpHeaders());
        response.getHeaders().setContentType("application/json");
        return response;
    });

    // 调用链：client.get(url).getHeaders().getContentType()
    String contentType = httpClient.get("http://api.example.com")
        .getHeaders()
        .getContentType();
    assertThat(contentType).isEqualTo("application/json");
}
```

**总结**：
- **简单 POJO 链式调用**：深度 Stub 通常可以工作
- **Final 类、第三方库对象**：使用 `thenAnswer()` 手动创建返回对象
- **HTTP 客户端响应**：几乎都需要用 `thenAnswer()` 因为响应对象是真实类

### 4.5 Answer 动态返回值

**Answer 接口** 允许我们根据调用的参数**动态计算返回值**，而不是固定值。这在以下场景特别有用：
- 根据输入参数动态生成返回对象
- 基于不同参数返回不同结果
- 模拟需要计算的方法

**与 `thenReturn` 的区别**：
- `thenReturn`：固定返回值
- `thenAnswer`：根据 invocation 上下文动态计算返回值

```java
@ExtendWith(MockitoExtension.class)
class AnswerTest {

    @Mock
    private ProductMapper productMapper;

    @Test
    void testAnswerWithCalculation() {
        // 根据传入的 ID 动态计算返回值
        when(productMapper.selectById(anyLong())).thenAnswer(invocation -> {
            Long id = invocation.getArgument(0);  // 获取传入参数
            Product product = new Product();
            product.setId(id);
            product.setPrice(BigDecimal.valueOf(id * 100));  // 动态计算价格
            product.setName("Product-" + id);  // 动态生成名称
            return product;
        });

        Product p1 = productMapper.selectById(1L);
        assertThat(p1.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(100));

        Product p5 = productMapper.selectById(5L);
        assertThat(p5.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(500));
    }

    @Test
    void testAnswerWithException() {
        // 根据参数动态决定是否抛出异常
        when(productMapper.selectById(-1L)).thenThrow(
            new IllegalArgumentException("ID cannot be negative")
        );

        assertThatThrownBy(() -> productMapper.selectById(-1L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("ID cannot be negative");
    }
}
```

### 4.6 验证模式详解

**Mock 验证** 是 Mockito 的核心功能之一，用于确认被测试代码是否按预期调用了依赖对象的方法。**验证应该在断言之后进行**，因为如果业务逻辑本身有问题，验证通过也没有意义。

**常用验证模式**：

| 验证方法 | 说明 | 使用场景 |
|----------|------|----------|
| `times(n)` | 验证调用恰好 n 次 | 精确控制调用次数 |
| `never()` | 验证从未调用 | 确认某方法未被调用 |
| `atLeastOnce()` | 至少调用一次 | 确保某方法被调用 |
| `atMost(n)` | 至多调用 n 次 | 控制调用上限 |
| `atLeast(n)` | 至少调用 n 次 | 确保调用次数下限 |
| `InOrder` | 按顺序验证 | 确保多个方法的调用顺序 |

```java
@ExtendWith(MockitoExtension.class)
class VerificationTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void testVerificationModes() {
        User user = new User();
        userRepository.save(user);
        userRepository.save(user);
        userRepository.findById(1L);

        // 验证调用次数
        verify(userRepository, times(2)).save(user);
        verify(userRepository, never()).delete(any());

        // 验证至少/至多
        verify(userRepository, atLeastOnce()).save(user);  // 至少调用1次（实际调用2次）
        verify(userRepository, atMost(3)).save(user);  // 至多调用3次

        // 验证调用顺序
        InOrder inOrder = inOrder(userRepository);
        inOrder.verify(userRepository).save(user);  // 先调用 save
        inOrder.verify(userRepository).findById(1L);  // 后调用 findById

        // 验证没有其他交互
        verifyNoMoreInteractions(userRepository);
    }
}
```

### 4.6.1 参数捕获器 (ArgumentCaptor)

**ArgumentCaptor 用于捕获方法调用的参数值，以便进行更详细的断言**。与 `any()` 的模糊匹配不同，ArgumentCaptor 可以获取真实的参数对象并验证其属性。

**使用场景**：
- 验证传递给被测试方法的参数内容
- 参数对象属性较多，需要详细验证
- 需要在断言前对参数进行额外处理

```java
@ExtendWith(MockitoExtension.class)
class ArgumentCaptorTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void testArgumentCaptor() {
        // 创建Captor
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        User user = new User();
        user.setName("Alice");
        user.setEmail("alice@example.com");

        // 执行保存操作
        userService.saveUser(user);

        // 捕获 save 方法接收的参数
        verify(userRepository).save(userCaptor.capture());

        // 对捕获的参数进行详细断言
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getName()).isEqualTo("Alice");
        assertThat(savedUser.getEmail()).isEqualTo("alice@example.com");
        assertThat(savedUser.getCreatedAt()).isNotNull();
    }
}
```

**ArgumentCaptor vs ArgumentMatcher 对比**：

| 特性 | ArgumentCaptor | ArgumentMatcher |
|------|----------------|-----------------|
| 用途 | 捕获参数值进行验证 | 模糊匹配参数 |
| 灵活性 | 可对捕获值进行任意断言 | 只能判断是否匹配 |
| 适用场景 | 需要详细验证参数内容 | 只需判断参数是否符合条件 |
| 代码风格 | `verify().save(captor.capture())` | `verify().save(argThat(predicate))` |

```java
// ArgumentCaptor 适合详细验证
ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
verify(orderService).createOrder(orderCaptor.capture());
assertThat(orderCaptor.getValue().getTotalAmount()).isGreaterThan(BigDecimal.ZERO);

// ArgumentMatcher 适合简单条件
verify(orderService).createOrder(argThat(order -> order.getTotalAmount().compareTo(BigDecimal.ZERO) > 0));
```

### 4.6.2 验证超时 (verify with timeout)

**对于异步调用或并发场景，可以使用 `verify(..., timeout(n))` 来等待方法被调用**。这在测试消息队列、事件发布等异步场景时特别有用。

```java
@ExtendWith(MockitoExtension.class)
class TimeoutVerificationTest {

    @Mock
    private MessagePublisher messagePublisher;

    @InjectMocks
    private OrderService orderService;

    @Test
    void testAsyncMessagePublishing() {
        // 启动异步消息发送（假设在另一个线程）
        orderService.processOrderAsync(createTestOrder());

        // 等待最多 2 秒，每 100ms 检查一次
        // 如果在 2 秒内调用成功，测试通过
        // 如果 2 秒后仍未调用，测试失败
        verify(messagePublisher, timeout(2000).atLeastOnce())
            .publish(any(OrderEvent.class));
    }

    @Test
    void testTimeoutFailure() {
        // 注意：如果方法从未被调用，timeout 验证会失败（不是无限等待）
        verify(messagePublisher, timeout(1000).times(0))
            .publish(any());  // 如果有调用，测试失败
    }
}
```

**注意**：`timeout()` 验证仍然是同步的，它会在后台线程中等待指定时间，而不是真的开一个长时间运行的测试。

### 4.7 静态方法 Mock (Mockito 3.4+)

**静态方法的 Mock** 是 Mockito 3.4+ 引入的功能，使用 `MockedStatic` 来模拟静态方法和枚举。**使用静态方法 Mock 需要谨慎**，因为它可能影响代码的可测试性设计。

**警告**：静态方法通常是工具类方法或工具类，大量使用静态方法会降低代码的可测试性和可维护性。**优先考虑依赖注入或重构成实例方法**。

```java
class StaticMethodTest {

    @Test
    void testStaticMethodMock() {
        // 静态方法 Mock 必须放在 try-with-resources 中
        try (MockedStatic<UUID> mockedStatic = Mockito.mockStatic(UUID.class)) {
            // 配置静态方法的返回值
            mockedStatic.when(UUID::randomUUID)
                .thenReturn(new UUID(1L, 2L));

            // 调用静态方法
            String uuid = UUID.randomUUID().toString();
            assertThat(uuid).isEqualTo("00000001-00000000-00000000-00000002");
        }  // 退出 try 块后，Mock 自动失效
    }
}
```

**静态方法 Mock 如同 @Spy 一样默认执行真实方法**：

如果您希望静态方法默认执行真实实现，只在明确 stub 时才覆盖，可以使用 `lenient()` 模式：

```java
class StaticMethodSpyTest {

    @Test
    void testStaticMethodAsSpy() {
        // 使用 lenient() 让静态方法类似 @Spy 行为
        try (MockedStatic<UUID> mockedStatic = Mockito.mockStatic(UUID.class, Mockito.Answers.CALLS_REAL_METHODS)) {
            // 或使用 lenient() 方法
            // mockedStatic.lenient();  // 启用宽松模式

            // 默认调用真实方法
            String uuid1 = UUID.randomUUID().toString();
            assertThat(uuid1).isNotNull();  // 调用了真实方法

            // 只对特定方法进行 stub
            mockedStatic.when(() -> UUID.fromString("00000001-00000000-00000000-00000002"))
                .thenReturn(new UUID(1L, 2L));

            // 从现在起，这个特定调用返回 stub 值
            // 其他调用仍然执行真实方法
        }
    }
}
```

**核心区别**：
| 模式 | 行为 |
|------|------|
| 默认 `mockStatic()` | 所有方法返回默认值（null） |
| `CALLS_REAL_METHODS` | 默认调用真实方法，只在 stub 时覆盖 |
| `lenient()` | 宽松模式，未 stub 的调用执行真实方法 |

### 4.8 构造函数 Mock

**构造函数的 Mock** 是 Mockito 3.4+ 的另一个功能，使用 `MockedConstruction` 来模拟 `new` 操作符创建的对象。**这在测试需要复杂构造函数的对象时非常有用**。

**使用场景**：
- 模拟需要复杂初始化的依赖对象
- 测试使用工厂模式创建的对象
- 避免测试受外部对象创建的影响

```java
class ConstructorTest {

    @Test
    void testConstructorMock() {
        // Mock 构造函数创建的对象
        try (MockedConstruction<Date> mocked = Mockito.mockConstruction(Date.class)) {
            // 创建的 Date 对象是 Mock 对象
            Date date = new Date();
            when(date.getTime()).thenReturn(1234567890L);

            assertThat(date.getTime()).isEqualTo(1234567890L);

            // 可以在 Mock 作用域内创建多个对象
            Date date2 = new Date();
            assertThat(date2).isNotNull();
        }  // 退出后，构造函数 Mock 失效
    }
}
```

---

## 五、参数化测试

**参数化测试允许我们使用不同的参数多次执行同一个测试方法**，避免了为每个测试场景编写重复的测试方法。这对于边界测试、多种输入验证等场景非常有用。

**核心注解**：
- `@ParameterizedTest`：标记参数化测试方法
- `@ValueSource`：提供简单的值数组
- `@CsvSource`：提供 CSV 格式的多参数
- `@MethodSource`：提供复杂参数（从方法返回）
- `@EnumSource`：提供枚举值

**使用建议**：
- 参数化测试可以**大大减少重复代码**
- 对于复杂的参数组合，优先使用 `@MethodSource`
- 注意参数数量和类型必须与方法签名匹配

### 5.1 @ValueSource 多种数据类型

`@ValueSource` 是最简单参数来源，适用于**单参数测试场景**。它支持多种数据类型：int、long、double、String、Class 等。

```java
@ParameterizedTest
@ValueSource(ints = {1, 2, 3, 4, 5})
void testIntValues(int number) {
    assertThat(number).isPositive();
}

@ParameterizedTest
@ValueSource(longs = {100L, 200L, 300L})
void testLongValues(long value) {
    assertThat(value).isGreaterThan(50L);
}

@ParameterizedTest
@ValueSource(doubles = {1.1, 2.2, 3.3})
void testDoubleValues(double value) {
    assertThat(value).isGreaterThan(1.0);
}

@ParameterizedTest
@ValueSource(strings = {"apple", "banana", "cherry"})
void testStringValues(String fruit) {
    assertThat(fruit).isNotEmpty();
}

@ParameterizedTest
@ValueSource(classes = {String.class, Integer.class, LocalDate.class})
void testClassValues(Class<?> clazz) {
    assertThat(clazz).isNotNull();
}
```

### 5.2 @CsvSource 逗号分隔值

`@CsvSource` 适用于**多参数测试场景**，每个 CSV 行对应一次测试执行，逗号分隔的每个值对应一个方法参数。

**特点**：
- 支持自定义分隔符（`delimiter`）
- 支持空值处理（`nulls`）
- 支持单引号包裹含空格的字符串

```java
@ParameterizedTest
@CsvSource({
    "Alice, 25, true",    // 第一次执行：name=Alice, age=25, active=true
    "Bob, 30, false",    // 第二次执行：name=Bob, age=30, active=false
    "Charlie, 35, true"  // 第三次执行：name=Charlie, age=35, active=true
})
void testWithCsvSource(String name, int age, boolean active) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    assertThat(active).isNotNull();
}

// 自定义分隔符
@ParameterizedTest
@CsvSource(delimiter = '|', value = {
    "Alice | 25 | true",
    "Bob | 30 | false"
})
void testWithCustomDelimiter(String name, int age, boolean active) {
    assertThat(name).isNotEmpty();
}

// 处理空值
@ParameterizedTest
@CsvSource(nulls = "SKIP", value = {
    "'Alice', 25",      // 跳过 null 值
    "'', 30",           // 空字符串
    "'Charlie', 35"
})
void testWithNulls(String name, int age) {
    if (name != null && !name.isEmpty()) {
        assertThat(name).isNotEmpty();
    }
}
```

### 5.3 @CsvFileSource 外部 CSV 文件

`@CsvFileSource` 适用于**大量测试数据或测试数据需要与代码分离**的场景。CSV 文件通常放在 `src/test/resources` 目录下。

**使用场景**：
- 测试数据量大，不适合放在代码中
- 测试数据需要非开发人员维护（如产品经理提供）
- 测试数据需要在多个测试类间共享

```java
@ParameterizedTest
@CsvFileSource(resources = "/test-data/users.csv", numLinesToSkip = 1)
void testWithCsvFile(String name, int age, String email) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    assertThat(email).contains("@");
}
```

CSV 文件内容（`src/test/resources/test-data/users.csv`）：
```csv
name,age,email
Alice,25,alice@example.com
Bob,30,bob@example.com
Charlie,35,charlie@example.com
```

### 5.4 @MethodSource 复杂参数

`@MethodSource` 是**最灵活的参数来源**，适用于：
- 复杂对象作为参数
- 需要编程计算生成参数
- 参数来自数据库或文件

**特点**：
- 方法名必须与测试方法名对应（或通过参数指定）
- 返回类型必须是 `Stream<Arguments>` 或单值的 Stream
- 支持静态方法引用（无需实例化测试类）

```java
@ParameterizedTest
@MethodSource("provideUserArguments")
void testWithMethodSource(String name, int age, boolean isAdult) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    if (isAdult) {
        assertThat(age).isGreaterThanOrEqualTo(18);
    }
}

// 方法名与测试方法名相同
static Stream<Arguments> provideUserArguments() {
    return Stream.of(
        Arguments.of("Alice", 25, true),
        Arguments.of("Bob", 30, true),
        Arguments.of("Charlie", 15, false)
    );
}

// 更简洁的写法 - 返回单个参数（自动包装为 Arguments）
@ParameterizedTest
@MethodSource("provideNumbers")
void testSingleArgument(int number) {
    assertThat(number).isPositive();
}

static IntStream provideNumbers() {
    return IntStream.range(1, 10);
}
```

### 5.5 组合参数化测试

`@ArgumentsSource` 提供了**完全自定义的参数提供者**，通过实现 `ArgumentsProvider` 接口来生成参数。这在以下场景特别有用：
- 参数来自外部系统或配置文件
- 需要根据测试上下文动态生成参数
- 实现自定义的参数转换逻辑

**实现步骤**：
1. 创建实现 `ArgumentsProvider` 接口的类
2. 实现 `provideArguments` 方法，返回 `Stream<Arguments>`
3. 使用 `@ArgumentsSource(CustomProvider.class)` 注解

```java
@ParameterizedTest
@ArgumentsSource(CustomArgumentsProvider.class)
void testWithCustomArguments(String name, int age, String email) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    assertThat(email).contains("@");
}

// 自定义参数提供者
static class CustomArgumentsProvider implements ArgumentsProvider {
    @Override
    public Stream<? extends Arguments> provideArguments(ExtensionContext context) {
        // 可以访问测试上下文信息
        String testClass = context.getRequiredTestClass().getSimpleName();

        return Stream.of(
            Arguments.of("Alice", 25, "alice@example.com"),
            Arguments.of("Bob", 30, "bob@example.com")
        );
    }
}
```

### 5.6 @EnumSource 枚举参数

`@EnumSource` 是专门为**枚举类型参数**设计的，提供便捷的枚举值迭代方式。

**模式选项**：
- `EnumSource.Mode.ALL`：所有枚举值（默认）
- `EnumSource.Mode.INCLUDE`：只包含指定的值
- `EnumSource.Mode.EXCLUDE`：排除指定的值

```java
enum OrderStatus {
    PENDING, PAID, SHIPPED, DELIVERED, CANCELLED
}

// 测试所有枚举值
@ParameterizedTest
@EnumSource(OrderStatus.class)
void testAllOrderStatuses(OrderStatus status) {
    assertThat(status).isNotNull();
}

// 只测试部分枚举值
@ParameterizedTest
@EnumSource(value = OrderStatus.class, names = {"PENDING", "PAID"})
void testSpecificStatuses(OrderStatus status) {
    assertThat(status).isIn(OrderStatus.PENDING, OrderStatus.PAID);
}

// 排除某些枚举值
@ParameterizedTest
@EnumSource(value = OrderStatus.class, mode = EXCLUDE, names = {"CANCELLED"})
void testExcludeStatus(OrderStatus status) {
    assertThat(status).isNotEqualTo(OrderStatus.CANCELLED);
}
```

---

## 六、嵌套测试

**嵌套测试允许在测试类内部定义内部类，形成测试的层次结构**。这对于**将相关测试分组**非常有帮助，使测试代码更清晰、更易读。

**使用场景**：
- 将同一功能的不同测试场景分组（如成功场景、失败场景、边界场景）
- 共享测试数据的 setup/teardown
- 创建清晰的测试层次结构

**特点**：
- 嵌套类同样支持完整的 JUnit 5 生命周期注解
- 嵌套类可以访问外层类的成员（但要注意测试隔离）
- 嵌套层次不要太深，通常 1-2 层即可

### 6.1 嵌套测试结构

嵌套测试通过 `@Nested` 注解实现，可以将相关测试方法组织在一起。

```java
@DisplayName("用户管理测试")
class UserManagementTest {

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService();
    }

    @Nested
    @DisplayName("用户创建测试")  // 内部类也有 DisplayName
    class CreateUserTests {

        @Test
        @DisplayName("创建成功")
        void testCreateSuccess() {
            User user = userService.createUser("Alice", "alice@example.com");
            assertThat(user.getName()).isEqualTo("Alice");
        }

        @Test
        @DisplayName("创建失败 - 邮箱格式错误")
        void testCreateFailInvalidEmail() {
            assertThatThrownBy(() -> userService.createUser("Bob", "invalid"))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("用户查询测试")
    class QueryUserTests {

        @Test
        @DisplayName("按ID查询")
        void testFindById() {
            User created = userService.createUser("Charlie", "charlie@example.com");
            User found = userService.findById(created.getId());
            assertThat(found).isNotNull();
        }

        @Test
        @DisplayName("按邮箱查询")
        void testFindByEmail() {
            userService.createUser("Dave", "dave@example.com");
            User found = userService.findByEmail("dave@example.com");
            assertThat(found.getName()).isEqualTo("Dave");
        }
    }
}
```

### 6.2 嵌套测试的继承

```java
class BaseTest {
    @Mock
    protected UserRepository userRepository;

    protected UserService userService;

    @BeforeEach
    void initService() {
        userService = new UserService(userRepository);
    }
}

@ExtendWith(MockitoExtension.class)
class DerivedTest extends BaseTest {

    @Test
    void testFromBase() {
        when(userRepository.findById(1L)).thenReturn(new User());
        User user = userService.findById(1L);
        assertThat(user).isNotNull();
    }
}
```

---

## 七、重复测试

**重复测试允许我们指定某个测试方法执行多次**，这对于以下场景特别有用：
- 验证多次执行是否产生一致的结果（稳定性测试）
- 增加对偶发 bug 的发现概率
- 模拟压力测试的小规模版本

**注意**：`@RepeatedTest` 不同于 `@ParameterizedTest`，重复测试使用**相同的参数**，而参数化测试使用**不同的参数**。

### 7.1 基本重复测试

`@RepeatedTest` 注解需要指定执行次数，并通过 `RepetitionInfo` 获取当前重复次数信息。

```java
// 重复执行5次，使用自定义显示名称
@RepeatedTest(value = 5, name = "重复 {currentRepetition}/{totalRepetitions}")
void testRepeated(RepetitionInfo info) {
    assertThat(info.getCurrentRepetition()).isBetween(1, 5);
    assertThat(info.getTotalRepetitions()).isEqualTo(5);
}

// 使用预定义显示名称格式
@RepeatedTest(value = 3, name = RepeatedTest.CURRENT_CLASS)
void testWithClassName(RepetitionInfo info) {
    // 显示: DerivedTest :: testWithClassName :: repetition 1 of 3
}

@RepeatedTest(value = 3, name = RepeatedTest.CURRENT_METHOD)
void testWithMethodName(RepetitionInfo info) {
    // 显示: repetition 1 of 3 :: testWithMethodName
}
```

---

## 八、动态测试

**动态测试是在运行时通过代码生成的测试**，与静态定义的测试方法不同，`@TestFactory` 返回的 `DynamicTest` 是在测试执行时动态创建的。

**使用场景**：
- 根据输入数据动态生成测试用例
- 测试场景需要在运行时确定
- 避免编写大量重复的测试方法

**注意**：`@TestFactory` 方法**不是测试方法**，而是**测试工厂**，它返回的才是测试用例。

### 8.1 DynamicTest 工厂方法

```java
class DynamicTestsDemo {

    @TestFactory
    Collection<DynamicTest> dynamicTests() {
        List<String> inputs = List.of("apple", "banana", "cherry");
        List<String> outputs = List.of("APPLE", "BANANA", "CHERRY");

        Collection<DynamicTest> tests = new ArrayList<>();

        for (int i = 0; i < inputs.size(); i++) {
            int index = i;
            tests.add(DynamicTest.dynamicTest(
                "Transform test: " + inputs.get(i),
                () -> {
                    String result = transform(inputs.get(index));
                    assertThat(result).isEqualTo(outputs.get(index));
                }
            ));
        }

        return tests;
    }

    private String transform(String input) {
        return input.toUpperCase();
    }
}
```

---

## 九、AssertJ 高级断言

**AssertJ 是 Java 流行的流式断言库**，相比 JUnit 的原生断言，它提供了更流畅、更易读的断言语法。

**AssertJ 的优势**：
1. **链式调用**：支持无限链式调用，代码更流畅
2. **丰富的断言**：对 String、Collection、Map、File 等类型提供了大量专用断言
3. **友好的错误信息**：断言失败时提供详细的期望值和实际值对比
4. **类型安全**：编译时检查，减少运行时错误

**核心语法**：`assertThat(actual).is...()` 或 `assertThat(actual).has...()`

### 9.1 字符串深度断言

AssertJ 对 String 提供了丰富的断言方法，可以链式验证多个条件。

```java
@Test
void testStringAssertions() {
    String text = "Hello World";

    assertThat(text)
        .isNotBlank()                      // 不为空或空白
        .hasSize(11)                       // 长度为11
        .contains("World")                 // 包含 "World"
        .contains("Hello")                 // 包含 "Hello"
        .doesNotContain("Java")            // 不包含 "Java"
        .startsWith("Hello")               // 以 "Hello" 开头
        .endsWith("World")                 // 以 "World" 结尾
        .isEqualToIgnoringCase("hello world")  // 忽略大小写相等
        .matches("\\w+\\s\\w+");           // 正则匹配
}
```

### 9.2 集合深度断言

```java
@Test
void testCollectionAssertions() {
    List<String> names = List.of("Alice", "Bob", "Charlie", "David");

    assertThat(names)
        .hasSize(4)
        .contains("Alice")
        .containsExactlyInAnyOrder("Bob", "Alice", "Charlie", "David")
        .doesNotContain("Eve")
        .startsWith("Alice")
        .endsWith("David")
        .allMatch(name -> name.length() >= 3)
        .anyMatch(name -> name.startsWith("A"))
        .noneMatch(name -> name.isEmpty());

    // 提取
    assertThat(names)
        .extracting(String::toUpperCase)
        .containsExactly("ALICE", "BOB", "CHARLIE", "DAVID");

    // 二元运算
    assertThat(names)
        .filteredOn(name -> name.length() > 4)
        .hasSize(2)
        .contains("Charlie", "David");
}
```

### 9.3 Map 断言

```java
@Test
void testMapAssertions() {
    Map<String, Integer> ages = Map.of(
        "Alice", 25,
        "Bob", 30,
        "Charlie", 35
    );

    assertThat(ages)
        .hasSize(3)
        .containsKey("Alice")
        .containsValue(30)
        .containsEntry("Bob", 30)
        .doesNotContainKey("Eve")
        .allSatisfy((name, age) -> {
            assertThat(age).isGreaterThan(20);
        })
        .anyMatch((name, age) -> age > 30);
}
```

### 9.4 泛型类型断言

```java
@Test
void testGenericType() {
    List<Number> numbers = List.of(1, 2.0, 3L);

    assertThat(numbers)
        .hasSize(3)
        .areAtLeast(2, ConditionHelper.condition(n -> n.intValue() > 0))
        .haveAtLeastOne(new TypeSafeCondition<Number>() {
            @Override
            protected boolean matches(Number value) {
                return value instanceof Long;
            }
        });
}
```

### 9.5 异常断言

```java
@Test
void testExceptionAssertions() {
    // 方式1: assertThatThrownBy
    assertThatThrownBy(() -> {
        throw new IllegalArgumentException("Invalid argument: null");
    })
    .isInstanceOf(IllegalArgumentException.class)
    .hasMessage("Invalid argument: null")
    .hasMessageContaining("null")
    .hasMessageStartingWith("Invalid")
    .hasMessageEndingWith("null")
    .hasRootCauseInstanceOf(RuntimeException.class);

    // 方式2: assertThatExceptionOfType
    assertThatExceptionOfType(IllegalArgumentException.class)
        .isThrownBy(() -> {
            throw new IllegalArgumentException("Invalid");
        })
        .withMessage("Invalid");

    // 方式3: assertDoesNotThrow
    assertThatCode(() -> {
        // 不抛异常的代码
    }).doesNotThrowAnyException();

    // 方式4: 捕获异常后断言
    Throwable exception = catchThrowable(() -> {
        throw new RuntimeException("Test");
    });
    assertThat(exception)
        .isInstanceOf(RuntimeException.class)
        .hasMessage("Test");
}
```

### 9.6 软断言 (Soft Assertions)

```java
@Test
void testSoftAssertions() {
    User user = new User();
    user.setId(1L);
    user.setName("Alice");
    user.setEmail("alice@example.com");
    user.setAge(25);

    // 普通断言: 遇到第一个失败就停止
    // 软断言: 收集所有失败，最后统一报告
    assertSoftly(soft -> {
        soft.assertThat(user.getId()).isEqualTo(1L);
        soft.assertThat(user.getName()).isEqualTo("Alice");
        soft.assertThat(user.getEmail()).contains("@");
        soft.assertThat(user.getAge()).isGreaterThan(18);
    });
}
```

### 9.7 所有断言类型一览

```java
// 基础
assertThat(actual).isEqualTo(expected);
assertThat(actual).isNotEqualTo(expected);
assertThat(actual).isNull();
assertThat(actual).isNotNull();
assertThat(actual).isSameAs(expected);
assertThat(actual).isIn(expected1, expected2);

// 布尔
assertThat(bool).isTrue();
assertThat(bool).isFalse();

// 数字
assertThat(num).isEqualByComparingTo(other);
assertThat(num).isGreaterThan(other);
assertThat(num).isLessThan(other);
assertThat(num).isBetween(min, max);

// 字符串
assertThat(str).contains(substr);
assertThat(str).startsWith(prefix);
assertThat(str).endsWith(suffix);
assertThat(str).matches(regex);

// 日期/时间
assertThat(date).isBefore(other);
assertThat(date).isAfter(other);
assertThat(date).isBetween(start, end);

// 集合
assertThat(list).hasSize(size);
assertThat(list).contains(element);
assertThat(list).containsExactly(elements);

// 文件/路径
assertThat(path).exists();
assertThat(path).isFile();
assertThat(path).isDirectory();
```

---

## 十、Spring Boot Test 切片测试

**切片测试是 Spring Boot Test 提供的核心功能**，它允许我们只加载应用上下文的一部分进行测试，大大提高了测试启动速度和专注性。

**为什么需要切片测试？**
- 完整应用上下文启动可能需要 30+ 秒
- 切片测试通常只需要 1-3 秒
- 切片测试更专注于特定层次，减少干扰

**选择切片的依据**：
- 测试 Controller → `@WebMvcTest`
- 测试 JPA Repository → `@DataJpaTest`
- 测试完整业务流程 → `@SpringBootTest`

### 10.1 切片测试对比

Spring Boot 提供了多种切片测试注解，每个只加载特定层次的组件。

| 注解 | 加载内容 | 使用场景 |
|------|----------|----------|
| `@SpringBootTest` | 完整应用上下文 | 集成测试、端到端测试 |
| `@WebMvcTest` | 仅 Web 层（Controller、Filter、Interceptor） | Controller 测试 |
| `@WebFluxTest` | 仅 WebFlux 层 | 响应式 Controller 测试 |
| `@DataJpaTest` | 仅 JPA 配置 + 内存数据库 | JPA Repository 测试 |
| `@DataMongoTest` | 仅 MongoDB 配置 | MongoDB Repository 测试 |
| `@DataRedisTest` | 仅 Redis 配置 | Redis 测试 |
| `@JdbcTest` | 简化 JDBC 配置（无 JPA） | JDBC 测试 |
| `@JsonTest` | 仅 JSON 序列化配置 | JSON 序列化/反序列化测试 |
| `@RestClientTest` | REST 客户端相关配置 | REST 客户端测试 |

### 10.2 @WebMvcTest 详解

`@WebMvcTest` 是专门为 **Controller 测试** 设计的切片测试。它只加载 Web 层组件，不加载 Service、Repository 等其他层次的 Bean。

**自动配置内容**：
- `@Controller`、`@ControllerAdvice`
- `Jackson` JSON 序列化/反序列化
- `MockMvc` Bean

**需要手动 Mock 的内容**：
- `@Service` 注解的 Service 类
- `@Repository` 注解的 Repository 类
- 其他非 Web 层组件

```java
@WebMvcTest(controllers = UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean          // 需要 @MockBean 替换 Spring 容器中的 Bean
    private UserService userService;

    @MockBean
    private ValidationService validationService;

    @Test
    void testGetUser() throws Exception {
        User user = new User(1L, "Alice", "alice@example.com");
        when(userService.findById(1L)).thenReturn(user);

        mockMvc.perform(get("/api/users/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Alice"))
            .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void testCreateUser() throws Exception {
        when(userService.createUser(any(UserRequest.class))).thenReturn(1L);

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Bob\",\"email\":\"bob@example.com\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(cookie().exists("session_id"));
    }

    @Test
    void testValidationError() throws Exception {
        when(validationService.validate(any())).thenReturn(
            List.of(new ValidationError("name", "Name is required"))
        );

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("name"));
    }
}
```

### 10.2.1 @WebMvcTest 不适用的场景（重要）

**`@WebMvcTest` 并非适用于所有项目**。以下场景可能导致 `@WebMvcTest` 无法正常工作：

**1. 使用动态数据源（如 dynamic-datasource）**

当项目使用 `dynamic-datasource-spring-boot-starter` 等动态数据源时，`@WebMvcTest` 只加载 Web 层，但动态数据源的自动配置可能仍然触发，导致启动失败。

```java
// 问题：@WebMvcTest 加载时，动态数据源配置仍然生效
@WebMvcTest(OrderController.class)
class OrderControllerWebMvcTest {
    // 启动失败：找不到数据源配置
}
```

**解决方案**：使用纯 Mockito + `@InjectMocks` 方式测试 Controller

```java
@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;  // 纯 Mockito Mock

    @InjectMocks
    private OrderController orderController;  // 自动注入 Mock

    @Test
    void testGetOrder() {
        // 直接调用 Controller 方法，不经过 Spring MVC
        when(orderService.getOrderById(1L)).thenReturn(testOrder);

        ResponseEntity<OrderDTO> response = orderController.getOrder(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getOrderNo()).isEqualTo("ORD123456");
    }
}
```

**2. 使用 Nacos 等配置中心**

当项目依赖 Nacos 配置中心时，`@WebMvcTest` 可能无法正确禁用 Nacos，导致启动时尝试连接 Nacos 服务器。

**解决方案**：在测试配置中显式禁用

```yaml
# application-test.yml
spring:
  cloud:
    nacos:
      config:
        enabled: false
      discovery:
        enabled: false
```

**3. 复杂的自动配置依赖**

某些项目的自动配置之间存在复杂依赖，`@WebMvcTest` 的切片可能无法完全隔离这些依赖。

**@WebMvcTest vs 纯 Mockito 测试对比**：

| 方式 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| `@WebMvcTest` | 测试完整的 HTTP 请求流程、验证参数校验、JSON 序列化 | 需要正确配置 Spring 上下文 | 简单 Spring Boot 项目 |
| 纯 Mockito | 无需启动 Spring、测试速度快、不受自动配置影响 | 不测试 HTTP 层、不验证 JSON 序列化 | 复杂配置项目、快速单元测试 |

**最佳实践**：
- **简单项目**：优先使用 `@WebMvcTest`，测试完整的 Web 层行为
- **复杂配置项目**：使用纯 Mockito 测试 Controller 业务逻辑，配合集成测试验证 HTTP 层
- **混合策略**：核心 Controller 用 `@WebMvcTest`，其他 Controller 用纯 Mockito

### 10.2.2 Controller 层集成测试

当 `@WebMvcTest` 不适用时，可以使用 `@SpringBootTest` + `MockMvc` 进行集成测试。这种方式会加载完整的应用上下文，但仍然使用 MockMvc 模拟 HTTP 请求。

**适用场景**：
- 项目使用动态数据源、Nacos 等复杂配置
- 需要测试完整的请求流程（包括 Filter、Interceptor）
- 需要验证真实的 Service 层行为

**示例：使用 @SpringBootTest 进行 Controller 集成测试**

```java
@SpringBootTest
@AutoConfigureMockMvc  // 自动配置 MockMvc
@ActiveProfiles("test")  // 使用测试配置
@Transactional          // 测试结束后自动回滚
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;  // 自动注入 MockMvc

    @Autowired
    private OrderService orderService;  // 注入真实的 Service

    @MockBean
    private ExternalApiService externalApiService;  // Mock 外部依赖

    @Test
    void testCreateOrder() throws Exception {
        // Mock 外部 API 调用
        when(externalApiService.validateProduct(1L)).thenReturn(true);

        // 发送真实的 HTTP 请求（经过完整的 Spring MVC 流程）
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1001,\"items\":[{\"productId\":1,\"quantity\":2}]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.orderNo").isNotEmpty())
            .andExpect(jsonPath("$.totalAmount").isNumber());

        // 验证数据库中的数据（真实 Service 执行）
        List<OrderDTO> orders = orderService.listOrdersByUserId(1001L);
        assertThat(orders).hasSize(1);
    }

    @Test
    void testGetOrder() throws Exception {
        // 先创建一条测试数据
        OrderDTO order = orderService.createOrder(createTestOrderRequest());

        // 通过 HTTP 请求查询
        mockMvc.perform(get("/api/orders/{id}", order.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(order.getId()))
            .andExpect(jsonPath("$.orderNo").value(order.getOrderNo()));
    }

    @Test
    void testGetOrderNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", 99999L))
            .andExpect(status().isNotFound());
    }

    @Test
    void testListOrdersByUserId() throws Exception {
        // 创建多条测试数据
        orderService.createOrder(createTestOrderRequest());
        orderService.createOrder(createTestOrderRequest());

        mockMvc.perform(get("/api/orders/user/{userId}", 1001L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(2));
    }
}
```

**@SpringBootTest vs @WebMvcTest 对比**：

| 特性 | @WebMvcTest | @SpringBootTest + MockMvc |
|------|-------------|---------------------------|
| 加载内容 | 仅 Web 层 | 完整应用上下文 |
| 启动速度 | 快（1-3秒） | 较慢（10-30秒） |
| Service 层 | 需要 Mock | 使用真实 Bean |
| 数据库操作 | 不涉及 | 可真实执行（配合 @Transactional 回滚） |
| 适用场景 | Web 层单元测试 | 集成测试、端到端测试 |

**注意事项**：
1. **必须配合 `@Transactional`**：避免测试数据污染数据库
2. **使用 `@ActiveProfiles("test")`**：确保使用测试配置（如 H2 数据库）
3. **Mock 外部依赖**：如第三方 API、消息队列等，使用 `@MockBean`
4. **测试数据隔离**：每个测试方法应该独立，不依赖其他测试的数据

**@MockBean vs @Mock 的关键区别**：

在集成测试中使用 `@MockBean` 而非 `@Mock` 是因为它们的作用范围不同：

| 特性 | @Mock | @MockBean |
|------|-------|-----------|
| 来源 | Mockito | Spring Boot Test |
| 创建方式 | 纯 Mockito 对象 | 注册到 Spring 容器 |
| 依赖注入 | 需要 `@InjectMocks` 手动注入 | Spring 自动注入到所有依赖它的 Bean |
| 适用场景 | 纯单元测试（无 Spring） | Spring 集成测试 |
| 生命周期 | 测试类级别 | Spring 容器级别 |

**为什么集成测试必须用 @MockBean？**

```java
@SpringBootTest
class OrderControllerIntegrationTest {

    // ❌ 错误：使用 @Mock
    @Mock
    private ExternalApiService externalApiService;
    
    // 问题：OrderService 中注入的 ExternalApiService 是真实的 Bean，
    // 而这里的 @Mock 对象没有注册到 Spring 容器，
    // 所以 OrderService 调用的是真实 ExternalApiService，而非 Mock 对象！

    // ✅ 正确：使用 @MockBean
    @MockBean
    private ExternalApiService externalApiService;
    
    // 正确：@MockBean 会替换 Spring 容器中的 ExternalApiService Bean，
    // OrderService 中注入的就是这个 Mock 对象，调用会被拦截。
}
```

**总结**：
- **纯单元测试**（`@ExtendWith(MockitoExtension.class)`）：使用 `@Mock` + `@InjectMocks`
- **Spring 集成测试**（`@SpringBootTest`、`@WebMvcTest`）：使用 `@MockBean`，Spring 自动替换容器中的 Bean

**@MockBean 的行为特点（重要）**

当 `@MockBean` 创建 Mock 对象时，**它是一个纯 Mockito Mock，不执行任何真实方法**。即使该 Bean 有依赖的其他服务，这些依赖也不会被调用。

```java
@Service
public class ExternalApiService {
    
    @Autowired
    private HttpClient httpClient;  // 依赖 HttpClient
    
    @Autowired
    private CacheService cacheService;  // 依赖缓存服务
    
    public String callExternalApi(String url) {
        // 先查缓存
        String cached = cacheService.get(url);
        if (cached != null) return cached;
        
        // 调用 HTTP 客户端
        return httpClient.get(url);
    }
}

@SpringBootTest
class OrderControllerIntegrationTest {

    @MockBean
    private ExternalApiService externalApiService;
    
    // 问题：externalApiService 是纯 Mock 对象
    // 当调用 externalApiService.callExternalApi() 时：
    // - 不会执行真实方法
    // - cacheService 和 httpClient 都不会被调用
    // - 直接返回默认值（null）
    
    @Test
    void testOrder() {
        // 必须手动 stub，否则返回 null
        when(externalApiService.callExternalApi(anyString()))
            .thenReturn("mocked_response");
    }
}
```

**如果需要部分真实行为，使用 @SpyBean**：

```java
@SpringBootTest
class OrderControllerIntegrationTest {

    @SpyBean  // 使用 @SpyBean 而非 @MockBean
    private ExternalApiService externalApiService;
    
    // @SpyBean 创建的是 Spy 对象：
    // - 默认调用真实方法
    // - cacheService 和 httpClient 是真实的 Bean，会被调用
    // - 只在明确 stub 时才覆盖行为
    
    @Test
    void testOrder() {
        // 默认调用真实方法（会调用 httpClient）
        String result = externalApiService.callExternalApi("http://api.example.com");
        
        // 只覆盖特定方法
        doReturn("cached_value").when(externalApiService).callExternalApi("cached_url");
    }
}
```

**@MockBean vs @SpyBean 对比**：

| 特性 | @MockBean | @SpyBean |
|------|-----------|----------|
| 方法行为 | 返回默认值（null、空集合） | 调用真实方法 |
| 依赖调用 | 不调用依赖的真实服务 | 调用依赖的真实服务 |
| 适用场景 | 完全隔离外部依赖 | 部分真实行为 + 部分覆盖 |
| Stub 方式 | `when().thenReturn()` | `doReturn().when()`（推荐） |

**选择建议**：
- **完全隔离**：使用 `@MockBean`，不执行任何真实逻辑
- **部分真实**：使用 `@SpyBean`，保留真实行为，只覆盖特定方法
- **外部依赖**：如第三方 API、消息队列，建议 `@MockBean` 避免真实调用
- **内部服务**：如缓存、数据库，可考虑 `@SpyBean` 测试真实交互

### 10.2.3 webEnvironment 选项详解

`@SpringBootTest` 的 `webEnvironment` 选项控制是否启动真实的 Web 服务器。

| 选项 | 说明 | 使用场景 |
|------|------|---------|
| `MOCK`（默认） | Mock Servlet 环境，不启动真实 Tomcat | Controller 测试用 `@WebMvcTest` |
| `DEFINED_PORT` | 启动真实服务器，使用 `application.yml` 中定义的端口 | 需要固定端口 |
| `RANDOM_PORT` | 启动真实服务器，使用随机端口 | 集成测试、端到端测试 |
| `NONE` | 不启动任何 Web 环境 | 纯 Service/Mapper 测试 |

**为什么集成测试常用 RANDOM_PORT？**

```java
// ❌ 不指定 webEnvironment（默认 MOCK）
@SpringBootTest
class IntegrationTest {
    // 不启动真实 Tomcat，无法用 http://localhost:8080/ 调用
}

// ✅ 使用 RANDOM_PORT
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IntegrationTest {
    // 启动真实 Tomcat，随机端口（如 54321）
    // 可以用 http://localhost:54321/api/ 调用
}
```

**场景说明**：

| 场景 | 是否需要 webEnvironment | 说明 |
|------|------------------------|------|
| **纯 Mapper/Service 测试** | ❌ 不需要 | 只测试数据库，不需要启动 Web 服务器 |
| **使用 @WebMvcTest** | ❌ 不需要 | MockMvc 自己模拟请求，不需要启动真实服务器 |
| **使用 @AutoConfigureMockMvc** | ❌ 不需要 | MockMvc 在内存中模拟请求，不需要真实端口 |
| **使用 TestRestTemplate** | ✅ 需要 RANDOM_PORT | 真实 HTTP 客户端，需要启动真实服务器 |
| **微服务真实服务调用** | ✅ 需要 RANDOM_PORT | 服务注册到 Nacos，需要真实端口 |

**使用 RANDOM_PORT 的典型场景**：

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("integration-test")
class OrderServiceIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort  // 自动注入随机端口
    private int port;

    @Test
    void testCreateOrder() {
        // 启动真实服务器，可以发送真实 HTTP 请求
        String baseUrl = "http://localhost:" + port;
        
        ResponseEntity<OrderDTO> response = restTemplate.getForEntity(
            baseUrl + "/api/orders/1",
            OrderDTO.class
        );
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
```

### 10.2.4 集成测试配置分层

为了区分不同类型的测试，建议配置多套测试环境配置文件。

**配置文件结构**：

```
src/test/resources/
├── application-test.yml               ← 快速单元测试配置（Mapper 层集成测试）
├── application-integration-test.yml  ← Controller 层集成测试配置
└── db/
    ├── schema-h2.sql                ← H2 建表脚本
    └── data-h2.sql                  ← H2 测试数据
```

**application-test.yml（Mapper 层测试）**：

```yaml
spring:
  config:
    import: ""
  cloud:
    nacos:
      config:
        enabled: false
      discovery:
        enabled: false
  datasource:
    dynamic:
      primary: h2
      datasource:
        h2:
          driver-class-name: org.h2.Driver
          url: jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema-h2.sql
      data-locations: classpath:db/data-h2.sql
```

**application-integration-test.yml（Controller 层集成测试）**：

```yaml
spring:
  application:
    name: provider
  cloud:
    nacos:
      config:
        server-addr: localhost:8848
        namespace: public
        username: nacos
        password: nacos
      discovery:
        server-addr: localhost:8848
        namespace: public
        group: DEFAULT_GROUP
        username: nacos
        password: nacos
  config:
    import:
      - nacos:${spring.application.name}.yaml?group=DEFAULT_GROUP&refreshEnabled=true
      - nacos:common-config.yaml?group=DEFAULT_GROUP&refreshEnabled=true
  datasource:
    dynamic:
      primary: master
      strict: false
      datasource:
        master:
          driver-class-name: com.mysql.cj.jdbc.Driver
          url: jdbc:mysql://localhost:3306/mall?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
          username: root
          password: root
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema-h2.sql
      data-locations: classpath:db/data-h2.sql

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0
```

**H2 数据库脚本幂等性**：

```sql
-- schema-h2.sql：每次执行前先删除表，确保幂等性
DROP TABLE IF EXISTS order_item;
DROP TABLE IF EXISTS order_info;
DROP TABLE IF EXISTS product;

CREATE TABLE product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    category VARCHAR(100),
    status TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_info (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    status TINYINT NOT NULL DEFAULT 0,
    remark VARCHAR(500),
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_order_info_order_no ON order_info(order_no);
CREATE INDEX idx_order_info_user_id ON order_info(user_id);

-- data-h2.sql：清理现有数据再插入
DELETE FROM order_item;
DELETE FROM order_info;
DELETE FROM product;

INSERT INTO product (name, price, stock, category, status, create_time, update_time) VALUES
('iPhone 15 Pro', 8999.00, 100, '手机', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('MacBook Pro 14', 14999.00, 50, '电脑', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
```

**测试类使用对应的配置文件**：

```java
// Mapper 层集成测试
@SpringBootTest
@ActiveProfiles("test")  // 使用 application-test.yml
@Transactional
class ProductMapperTest { }

// Controller 层集成测试
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration-test")  // 使用 application-integration-test.yml
@Transactional
class OrderControllerIntegrationTest { }
```

**测试配置分层总结**：

| 测试类型 | 注解 | 配置文件 | 使用场景 |
|---------|------|----------|---------|
| **Mapper 单元测试** | `@SpringBootTest` + `@ActiveProfiles("test")` | application-test.yml | 测试 SQL 正确性 |
| **Controller 单元测试** | `@ExtendWith(MockitoExtension.class)` | 不需要 | 测试 Controller 业务逻辑 |
| **Controller 集成测试** | `@SpringBootTest` + `@ActiveProfiles("integration-test")` | application-integration-test.yml | 测试完整 HTTP 流程 |

### 10.2.5 微服务集成测试策略

在 Spring Cloud 微服务架构中，集成测试需要考虑服务注册和调用问题。

**微服务集成测试场景分析**：

| 场景 | 是否需要 RANDOM_PORT | 说明 |
|------|---------------------|------|
| **服务注册到 Nacos** | ✅ 需要 | 服务需要真实端口才能被注册和发现 |
| **调用其他微服务** | ✅ 需要 | 需要真实 HTTP 请求访问其他服务 |
| **被其他服务调用** | ✅ 需要 | 其他服务需要能通过网络访问当前服务 |
| **纯内部逻辑测试** | ❌ 不需要 | 只测试 Service/Mapper，不对外暴露 |
| **Mock 其他服务** | ❌ 不需要 | 使用 `@MockBean` 模拟依赖 |

**微服务集成测试配置**：

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("integration-test")
class OrderServiceIntegrationTest {

    @Autowired
    private RestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @Test
    void testCreateOrderWithRemoteProductService() {
        // 1. 当前服务注册到 Nacos（使用 RANDOM_PORT）
        // 2. 通过服务发现获取 ProductService 地址
        String productServiceUrl = discoverServiceFromNacos("product-service");
        
        // 3. 调用远程服务
        ResponseEntity<ProductDTO> response = restTemplate.getForEntity(
            productServiceUrl + "/api/products/1",
            ProductDTO.class
        );
        
        // 4. 使用返回的商品信息创建订单
        OrderDTO order = orderService.createOrder(response.getBody(), 2);
    }
}
```

**如果不需要真实服务调用**（推荐，大部分场景）：

```java
@SpringBootTest
@ActiveProfiles("integration-test")
class OrderServiceTest {

    @MockBean
    private ProductService productService;  // Mock 远程服务

    @Autowired
    private OrderService orderService;

    @Test
    void testCreateOrder() {
        // 不启动真实服务器，Mock 外部依赖
        when(productService.getProductById(1L)).thenReturn(testProduct);
        
        OrderDTO order = orderService.createOrder(createRequest());
    }
}
```

**微服务集成测试策略总结**：

```
完整集成测试（用于关键业务流程）：
┌─────────────────────────────────────────────────────────┐
│ @SpringBootTest(RANDOM_PORT)                          │
│ + Nacos 注册中心                                      │
│ + 真实服务调用                                        │
│ + 测试完整业务链路                                     │
│ 缺点：需要完整微服务环境，CI/CD 配置复杂                │
└─────────────────────────────────────────────────────────┘

部分集成测试（推荐用于日常开发）：
┌─────────────────────────────────────────────────────────┐
│ @SpringBootTest (默认 MOCK)                           │
│ + @MockBean 模拟外部服务                              │
│ + 只测试当前服务内部逻辑                               │
│ 优点：快速、隔离性好、不需要其他服务                    │
└─────────────────────────────────────────────────────────┘
```

### 10.2.6 CI/CD 测试策略

在 CI/CD 流水线中，通常只执行快速反馈的单元测试，集成测试在本地执行或通过特定参数触发。

**策略1：使用 Maven Profile + excludes**

```xml
<!-- pom.xml -->
<profiles>
    <!-- CI 环境：排除集成测试 -->
    <profile>
        <id>ci</id>
        <build>
            <plugins>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <configuration>
                        <excludes>
                            <exclude>**/*IntegrationTest.java</exclude>
                        </excludes>
                    </configuration>
                </plugin>
            </plugins>
        </build>
    </profile>
    
    <!-- 本地环境：不排除集成测试 -->
    <profile>
        <id>local</id>
        <activation>
            <activeByDefault>true</activeByDefault>
        </activation>
    </profile>
</profiles>
```

```bash
# CI/CD 流水线：仅单元测试
mvn clean test -Pci

# 本地：执行所有测试
mvn clean test -Plocal
# 或
mvn clean test
```

**策略2：使用 @EnabledIfSystemProperty参数控制**

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
@EnabledIfSystemProperty(named = "run.integration.tests", matches = "true")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderControllerIntegrationTest {}
```

```bash
# 运行特定集成测试
mvn test -pl provider -Drun.integration.tests=true
```

**注意**：`excludes` 配置只在不使用 `-Dtest` 参数时生效。`-Dtest` 参数会覆盖 `excludes` 配置，因为它明确指定了要运行的测试类。

**核心原则**：
1. **单元测试**：快速反馈，在 CI/CD 中必须执行
2. **集成测试**：需要完整环境，在本地或特定 CI 阶段执行
3. **端到端测试**：在预发布/测试环境执行，不在 CI 中执行

### 10.3 @DataJpaTest 详解

```java
@DataJpaTest
@EntityScan(basePackages = "com.example.entity")
@EnableJpaAuditing
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void testSave() {
        User user = new User();
        user.setName("Alice");
        user.setEmail("alice@example.com");

        entityManager.persist(user);
        entityManager.flush();

        assertThat(userRepository.findByName("Alice"))
            .isPresent()
            .hasValueSatisfying(u -> assertThat(u.getEmail()).isEqualTo("alice@example.com"));
    }

    @Test
    void testDerivedQuery() {
        User user1 = new User("Bob", "bob@example.com");
        User user2 = new User("Charlie", "charlie@example.com");
        entityManager.persistAndFlush(user1);
        entityManager.persistAndFlush(user2);

        List<User> found = userRepository.findByEmailContaining("example");
        assertThat(found).hasSize(2);
    }

    @Test
    @Rollback(false) // 不回滚，查看实际数据
    void testWithNoRollback() {
        User user = new User("Dave", "dave@example.com");
        userRepository.save(user);
    }
}
```

### 10.4 @JsonTest 详解

```java
@JsonTest
class UserJsonTest {

    @Autowired
    private JacksonTester<User> json;

    @Test
    void testSerialize() throws IOException {
        User user = new User(1L, "Alice", "alice@example.com");

        JsonContent<User> result = json.write(user);

        assertThat(result).hasJsonPathStringValue("$.name");
        assertThat(result).hasJsonPathNumberValue("$.id");
        assertThat(result).extractingJsonPathStringValue("$.name").isEqualTo("Alice");
    }

    @Test
    void testDeserialize() throws IOException {
        String content = "{\"id\":1,\"name\":\"Bob\",\"email\":\"bob@example.com\"}";

        User user = json.parseObject(content);

        assertThat(user.getId()).isEqualTo(1L);
        assertThat(user.getName()).isEqualTo("Bob");
    }
}
```

---

## 十一、MockMvc 高级用法

**MockMvc 是 Spring 提供的用于测试 Web 层的工具**，它可以模拟 HTTP 请求并验证处理结果，而无需启动真实的 HTTP 服务器。

**核心优势**：
- **无需启动服务器**：测试启动快，节省时间
- **直接验证**：可以验证请求、响应、Model、View 的各个方面
- **完整控制**：可以模拟各种 HTTP 场景（参数、头、Cookie 等）

**基本流程**：
1. `MockMvcRequestBuilders`：构建请求（GET、POST、PUT、DELETE）
2. `MockMvcResultMatchers`：验证响应状态、内容、视图等
3. `MockMvcResultHandlers`：处理结果（如打印到控制台）

### 11.1 请求构建

MockMvc 支持各种 HTTP 方法和请求参数构建方式。

```java
// GET 请求
mockMvc.perform(get("/api/users"))
    .andExpect(status().isOk());

// 带查询参数（?name=Alice&age=25）
mockMvc.perform(get("/api/users")
        .param("name", "Alice")
        .param("age", "25"))
    .andExpect(status().isOk());

// RESTful 路径参数（/users/1）
mockMvc.perform(get("/api/users/{id}", 1))
    .andExpect(status().isOk());

// 请求头
mockMvc.perform(get("/api/users")
        .header("Authorization", "Bearer token123")
        .accept(MediaType.APPLICATION_JSON))
    .andExpect(status().isOk());

// Cookie
mockMvc.perform(get("/api/users")
        .cookie(new Cookie("session_id", "abc123")))
    .andExpect(status().isOk());
```

### 11.2 POST/PUT/DELETE 请求

```java
// POST JSON
mockMvc.perform(post("/api/users")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Alice\",\"email\":\"alice@example.com\"}"))
    .andExpect(status().isCreated());

// 使用 ObjectMapper
mockMvc.perform(post("/api/users")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(userRequest)))
    .andExpect(status().isOk());

// 文件上传
mockMvc.perform(multipart("/api/upload")
        .file("file", "content".getBytes())
        .param("description", "Test file"))
    .andExpect(status().isOk());

// 表单提交
mockMvc.perform(post("/api/users/form")
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .param("name", "Alice")
        .param("email", "alice@example.com"))
    .andExpect(status().isOk());
```

### 11.3 MockMvc 结果匹配

```java
// 状态码
.andExpect(status().isOk())
.andExpect(status().isCreated())
.andExpect(status().isNotFound())
.andExpect(status().isBadRequest())
.andExpect(status().isInternalServerError());

// JSON 路径
.andExpect(jsonPath("$.id").value(1))
.andExpect(jsonPath("$.name").value("Alice"))
.andExpect(jsonPath("$.email").exists())
.andExpect(jsonPath("$.age").isNumber())
.andExpect(jsonPath("$.address.city").value("Beijing"));

// Header
.andExpect(header().string("X-Custom-Header", "value"))
.andExpect(header().exists("Location"))
.andExpect(content().contentType(MediaType.APPLICATION_JSON));

// Cookie
.andExpect(cookie().value("session_id", "abc123"))
.andExpect(cookie().httpOnly("session_id", true));

// Model
.andExpect(model().attribute("user", user))
.andExpect(model().attributeExists("user"))
.andExpect(model().hasNoErrors());
```

---

## 十二、测试配置

**测试配置用于在测试环境中自定义 Spring 应用上下文的行为**。Spring Boot 提供了多种方式来实现测试配置。

**常用场景**：
- 禁用部分自动配置（如禁用 Redis、RabbitMQ 等）
- 自定义测试专用的 Bean
- 注入测试辅助工具

### 12.1 测试配置类

`@TestConfiguration` 是专门为测试设计的配置类注解，它**不会在生产启动时被扫描**，只会在测试环境中生效。

**两种配置方式**：
1. `@Import(TestConfig.class)`：显式导入测试配置类
2. `@TestConfiguration` + `@Import`：将测试配置类定义为内部类

```java
@SpringBootTest
@Import(TestConfig.class)
class IntegrationTest {

    @Autowired
    private TestConfig testConfig;

    @Test
    void test() {
        assertThat(testConfig.getBaseUrl()).isNotEmpty();
    }
}

@TestConfiguration
static class TestConfig {

    @Bean
    public String baseUrl() {
        return "http://localhost:8080";
    }

    @Bean
    public MockRestServiceServer mockServer(RestTemplate restTemplate) {
        return MockRestServiceServer.createServer(restTemplate);
    }
}
```

### 12.2 测试切片与自定义配置

```java
@WebMvcTest(controllers = UserController.class)
@Import(TestSecurityConfig.class)
class SecureUserControllerTest {

    @Test
    void testWithCustomSecurity() {
        // 使用自定义安全配置
    }
}

@TestConfiguration
static class TestSecurityConfig {
    @Bean
    public SecurityFilterChain testFilterChain() {
        // 自定义安全配置
    }
}
```

---

## 十三、测试事务管理

**测试事务管理确保测试数据的隔离性**，通过在测试结束时自动回滚事务，避免测试数据污染数据库。

**核心原则**：
- 测试应该相互独立，不依赖执行顺序
- 测试不应该留下脏数据
- 测试数据应该可以被重复插入

### 13.1 @Transactional 测试

`@Transactional` 注解会自动为测试方法开启事务，测试结束后自动回滚。这是**最常用的测试数据隔离方式**。

```java
@SpringBootTest
@Transactional
class TransactionalTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testDataPersisted() {
        User user = new User("Alice", "alice@example.com");
        userRepository.save(user);

        // 数据已保存到数据库（但会回滚）
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Rollback(false)    // 禁用自动回滚
    @Test
    void testNoRollback() {
        // 数据会真实提交到数据库
        userRepository.save(new User("Bob", "bob@example.com"));
    }
}
```

### 13.2 TestTransaction 编程式管理

`TestTransaction` 提供了**编程式的事务管理**，适用于需要在测试中途提交或回滚的场景。

```java
@SpringBootTest
@Transactional
class ProgrammaticTransactionTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testMidpoint() {
        userRepository.save(new User("Alice", "alice@example.com"));
        assertThat(userRepository.count()).isEqualTo(1);

        TestTransaction.flagForCommit();
        TestTransaction.end();

        // 新事务开始
        TestTransaction.start();
        assertThat(userRepository.count()).isEqualTo(1);

        TestTransaction.flagForRollback();
    }
}
```

---

## 十四、异步测试

**异步测试需要特殊处理，因为异步任务的执行时间不确定**。Spring Boot 提供了 `@Async` 支持，但测试异步方法时需要等待异步完成。

**测试策略**：
- 使用 `CompletableFuture.get()` 等待结果
- 使用 Awaitability 库轮询异步状态
- 设置合理的超时时间

### 14.1 @Async 测试

```java
@SpringBootTest
class AsyncServiceTest {

    @Autowired
    private AsyncService asyncService;

    @Test
    void testAsyncVoid() {
        asyncService.executeAsync();
        // 等待异步完成（最多5秒）
        await().atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() ->
                assertThat(asyncService.isCompleted()).isTrue()
            );
    }

    @Test
    void testAsyncReturn() throws Exception {
        CompletableFuture<String> future = asyncService.getValueAsync();

        String result = future.get(5, TimeUnit.SECONDS);
        assertThat(result).isEqualTo("async_value");
    }
}
```

---

## 十五、JaCoCo 覆盖率配置

**JaCoCo（Java Code Coverage Library）是常用的测试覆盖率工具**，可以统计代码被测试覆盖的程度。

**核心目标**：
- `LINE`：行覆盖率 - 代码行数被测试执行的比例
- `BRANCH`：分支覆盖率 - 条件分支（如 if/else）被测试覆盖的比例
- `CLASS`：类覆盖率 - 类被测试覆盖的比例

**执行阶段配置**：
- `prepare-agent`：准备 JaCoCo Agent（收集覆盖率数据）
- `report`：生成覆盖率报告
- `check`：验证覆盖率是否达到阈值（可设置失败条件）

### 15.1 完整配置示例（含排除规则）

以下是一个完整的 JaCoCo 配置，包含覆盖率阈值检查和排除规则：

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.12</version>
    <executions>
        <!-- 1. 准备 Agent：在测试执行前插入 JaCoCo Agent -->
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        
        <!-- 2. 生成报告：测试后生成 HTML/XML 报告 -->
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
        
        <!-- 3. 检查覆盖率：验证是否达到阈值 -->
        <execution>
            <id>check</id>
            <phase>test</phase>
            <goals>
                <goal>check</goal>
            </goals>
            <configuration>
                <!-- 排除非业务代码 -->
                <excludes>
                    <exclude>**/dto/**</exclude>           <!-- 数据传输对象 -->
                    <exclude>**/entity/**</exclude>        <!-- 实体类 -->
                    <exclude>**/*Config*.java</exclude>    <!-- 配置类 -->
                    <exclude>**/*Application*.java</exclude><!-- 启动类 -->
                </excludes>
                
                <!-- 覆盖率阈值规则 -->
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <!-- 行覆盖率至少 80% -->
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                            <!-- 分支覆盖率至少 80% -->
                            <limit>
                                <counter>BRANCH</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                            <!-- 方法覆盖率至少 70% -->
                            <limit>
                                <counter>METHOD</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.70</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

**配置说明**：

| 配置项 | 说明 |
|--------|------|
| `prepare-agent` | 在 JVM 启动时注入 JaCoCo Agent，收集执行数据 |
| `report` | 生成覆盖率报告（HTML 在 `target/site/jacoco/`） |
| `check` | 验证覆盖率是否达标，不达标则构建失败 |
| `excludes` | 排除不需要统计覆盖率的类 |
| `minimum` | 覆盖率阈值（0.80 = 80%） |

**常见排除项**：
- `**/dto/**` - DTO 类通常只有 getter/setter，无需测试
- `**/entity/**` - Entity 类映射数据库表，测试由 DAO 层覆盖
- `**/*Config*.java` - 配置类通常是 Spring 自动配置
- `**/*Application*.java` - 启动类只有 main 方法

---

## 十六、Spring 测试工具类

Spring Test 模块提供了多个实用的测试工具类，帮助开发者更方便地编写测试。

### 16.1 反射工具：ReflectionTestUtils

**用途**：在单元测试中操作 Spring 容器 Bean 的私有字段、调用私有方法。

**常见场景**：
- 测试 `@Value` 注入的字段
- 测试 `@Autowired` 注入的依赖（通过 setter 或直接设置字段）
- 调用 private 方法进行测试

**Maven 依赖**：

```xml
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-test</artifactId>
</dependency>
<!-- spring-boot-starter-test 已包含 -->
```

**示例：设置私有字段**

```java
@Service
public class UserService {

    @Value("${app.min-age:18}")
    private int minAge;

    @Autowired
    private UserRepository userRepository;
}

class UserServiceTest {

    @InjectMocks
    private UserService userService;

    @Test
    void testMinAge() {
        // 设置被 @Value 注入的私有字段
        ReflectionTestUtils.setField(userService, "minAge", 21);

        // 现在可以测试依赖该字段的方法
        boolean result = userService.isAdult(20);
        assertThat(result).isFalse();
    }
}
```

**示例：调用私有方法**

```java
@Service
public class OrderService {

    private boolean validateOrder(Order order) {
        return order.getAmount() != null && order.getAmount().compareTo(BigDecimal.ZERO) > 0;
    }

    public void createOrder(Order order) {
        if (!validateOrder(order)) {
            throw new IllegalArgumentException("Invalid order");
        }
        // 创建订单逻辑...
    }
}

class OrderServiceTest {

    @InjectMocks
    private OrderService orderService;

    @Test
    void testValidateOrder_WithPrivateMethod() {
        // 调用私有方法
        Boolean result = ReflectionTestUtils.invokeMethod(
            orderService,        // 目标对象
            "validateOrder",     // 方法名
            new Order()          // 参数
        );

        assertThat(result).isFalse();
    }
}
```

**常用方法**：

| 方法 | 说明 |
|------|------|
| `setField(target, fieldName, value)` | 设置对象的私有字段值 |
| `setField(target, fieldName, value, type)` | 设置对象的私有字段值（指定类型） |
| `invokeMethod(target, methodName, args...)` | 调用对象的私有方法 |
| `getField(target, fieldName)` | 获取对象的私有字段值 |

### 17.2 测试数据加载：JsonPath 与 JacksonTester

**场景**：测试 JSON 序列化/反序列化，或从 JSON 文件加载测试数据。

#### 17.2.1 使用 JsonPath 解析 JSON

```xml
<!-- spring-boot-starter-test 已包含 jackson-databind 和 json-path -->
```

```java
@Test
void testJsonPath() {
    String json = "{\"user\":{\"name\":\"Alice\",\"age\":25},\"orders\":[1,2,3]}";

    // 提取单个值
    String name = JsonPath.read(json, "$.user.name");
    assertThat(name).isEqualTo("Alice");

    // 提取嵌套值
    Integer age = JsonPath.read(json, "$.user.age");
    assertThat(age).isEqualTo(25);

    // 提取数组
    List<Integer> orders = JsonPath.read(json, "$.orders");
    assertThat(orders).containsExactly(1, 2, 3);

    // 提取数组长度
    int length = JsonPath.read(json, "$.orders.length()");
    assertThat(length).isEqualTo(3);

    // 带默认值
    String missing = JsonPath.read(json, "$.missing", "default");
    assertThat(missing).isEqualTo("default");
}
```

#### 17.2.2 使用 JacksonTester 测试 JSON 序列化

```java
@JsonTest
class UserJsonTest {

    @Autowired
    private JacksonTester<User> json;

    @Test
    void testSerialize() throws IOException {
        User user = new User(1L, "Alice", "alice@example.com");

        JsonContent<User> result = json.write(user);

        // 验证 JSON 结构
        assertThat(result).hasJsonPathStringValue("$.name");
        assertThat(result).hasJsonPathNumberValue("$.id");

        // 验证具体值
        assertThat(result).extractingJsonPathStringValue("$.name").isEqualTo("Alice");
        assertThat(result).extractingJsonPathNumberValue("$.id").isEqualTo(1);
    }

    @Test
    void testDeserialize() throws IOException {
        String content = "{\"id\":1,\"name\":\"Bob\",\"email\":\"bob@example.com\"}";

        User user = json.parseObject(content);

        assertThat(user.getId()).isEqualTo(1L);
        assertThat(user.getName()).isEqualTo("Bob");
        assertThat(user.getEmail()).isEqualTo("bob@example.com");
    }
}
```

#### 17.2.3 从文件加载测试数据

```java
// src/test/resources/data/test-user.json
/*
{
  "id": 1,
  "name": "Test User",
  "email": "test@example.com",
  "addresses": [
    {"city": "Beijing", "zip": "100000"},
    {"city": "Shanghai", "zip": "200000"}
  ]
}
*/

class TestDataLoader {

    @Test
    void testLoadUserFromFile() throws IOException {
        // 方式1：使用 ClassPathResource
        Resource resource = new ClassPathResource("data/test-user.json");
        String content = FileCopyUtils.copyToString(
            new InputStreamReader(resource.getInputStream())
        );

        User user = objectMapper.readValue(content, User.class);
        assertThat(user.getName()).isEqualTo("Test User");

        // 方式2：使用 @JsonFile (Spring HATEOAS)
        // @JsonFile("data/test-user.json") 放在测试类字段上
    }

    @Test
    void testLoadMultipleUsers() throws IOException {
        Resource resource = new ClassPathResource("data/users.json");

        // 解析为列表
        List<User> users = objectMapper.readValue(
            resource.getInputStream(),
            new TypeReference<List<User>>() {}
        );

        assertThat(users).hasSize(3);
        assertThat(users).extracting(User::getName)
            .containsExactly("Alice", "Bob", "Charlie");
    }
}
```

#### 17.2.4 测试数据构建器模式

```java
// 使用 Lombok @Builder 简化测试数据构建
class UserBuilder {
    private Long id = 1L;
    private String name = "Default User";
    private String email = "default@example.com";
    private int age = 18;
    private List<String> roles = List.of("USER");

    public UserBuilder id(Long id) { this.id = id; return this; }
    public UserBuilder name(String name) { this.name = name; return this; }
    public UserBuilder email(String email) { this.email = email; return this; }
    public UserBuilder age(int age) { this.age = age; return this; }
    public UserBuilder roles(String... roles) { this.roles = Arrays.asList(roles); return this; }

    public User build() {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setAge(age);
        user.setRoles(roles);
        return user;
    }
}

// 测试中使用
@Test
void testUserCreation() {
    User admin = User.builder()
        .id(1L)
        .name("Admin")
        .email("admin@example.com")
        .age(30)
        .roles("USER", "ADMIN")
        .build();

    assertThat(admin.getRoles()).contains("ADMIN");
}
```

### 17.3 Awaitility 异步测试

**用途**：测试异步操作的完成情况。

```xml
<dependency>
    <groupId>org.awaitility</groupId>
    <artifactId>awaitility</artifactId>
    <scope>test</scope>
</dependency>
```

```java
@Test
void testAsyncOperation() {
    CompletableFuture<String> future = new CompletableFuture<>();

    // 在另一个线程中设置结果
    new Thread(() -> {
        sleep(500);
        future.complete("Hello");
    }).start();

    // 等待异步操作完成（最多10秒，每100ms轮询）
    await()
        .atMost(10, TimeUnit.SECONDS)
        .untilAsserted(() -> {
            assertThat(future.isDone()).isTrue();
            assertThat(future.get()).isEqualTo("Hello");
        });
}
```

### 17.4 TestConfiguration 与嵌套测试配置

```java
// 方式1：静态内部类配置
@SpringBootTest
class OuterTest {

    @Test
    void test() { }

    // 嵌套测试类可以有自己的配置
    @Nested
    @SpringBootTest
    class InnerTest {
        @Test
        void innerTest() { }
    }
}

// 方式2：使用 @TestConfiguration 声明测试专用配置
@TestConfiguration
static class TestConfig {
    @Bean
    public UserService testUserService() {
        return new MockUserService();
    }
}

@SpringBootTest
class UserServiceTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void testWithTestConfig() {
        // 方式1：手动注册
        TestConfig config = new TestConfig();
        context.getAutowireCapableBeanFactory().autowireBean(config);

        // 方式2：使用 @Import 导入
        UserService service = context.getBean(UserService.class);
        assertThat(service).isNotNull();
    }
}

// 方式3：使用 @Import 直接导入
@Import(TestConfig.class)
@SpringBootTest
class UserServiceTest2 {
    // TestConfig 中的 Bean 会覆盖正式配置
}
```

---

## 十七、基于内存 Appender 的日志断言

在单元测试中，经常需要验证日志输出是否符合预期。通过自定义内存 Appender 捕获日志事件，可以实现更灵活、更强大的日志断言。

### 17.1 内存 Appender 实现原理

**核心概念**：
- Logback/Log4j2 等日志框架都支持 Appender（输出目的地）
- 我们可以创建一个自定义的内存 Appender，将所有日志事件收集到列表中
- 测试结束后，从列表中提取日志事件进行断言验证

**架构图**：

```
Logger → MemoryAppender → List<LogEvent>
                          ↓
                    测试断言验证
```

### 17.2 Logback 内存 Appender 实现

**Maven 依赖**：

```xml
<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-classic</artifactId>
</dependency>
<!-- spring-boot-starter-web 已包含 -->
```

**自定义内存 Appender**：

```java
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.core.AppenderBase;

public class ListAppender extends AppenderBase<ILoggingEvent> {

    private final List<ILoggingEvent> events = new ArrayList<>();

    @Override
    protected void append(ILoggingEvent event) {
        events.add(event);
    }

    public List<ILoggingEvent> getEvents() {
        return new ArrayList<>(events);
    }

    public void clear() {
        events.clear();
    }

    public boolean hasEvent(Level level, String message) {
        return events.stream()
            .anyMatch(e -> e.getLevel() == level && e.getMessage().contains(message));
    }

    public long countEvents(Level level) {
        return events.stream().filter(e -> e.getLevel() == level).count();
    }
}
```

**测试基类**：

```java
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

public abstract class LogbackTestBase {

    protected ListAppender listAppender;
    protected Logger logger;

    @BeforeEach
    void setUpLogCapture() {
        listAppender = new ListAppender();
        listAppender.start();

        // 获取被测试类的 Logger（通常是类名对应的小写类名）
        logger = (Logger) LoggerFactory.getLogger(getLoggerClass());
        logger.addAppender(listAppender);
        logger.setLevel(Level.DEBUG); // 确保捕获所有级别
    }

    @AfterEach
    void tearDownLogCapture() {
        if (listAppender != null) {
            listAppender.stop();
            logger.detachAppender(listAppender);
        }
    }

    protected abstract Class<?> getLoggerClass();
}
```

### 18.3 完整示例：Service 层日志测试

**被测试 Service**：

```java
@Service
@Slf4j
public class OrderService {

    public void createOrder(Order order) {
        log.info("Creating order for user: {}", order.getUserId());
        try {
            // 业务逻辑
            validateOrder(order);
            saveOrder(order);
            log.info("Order created successfully, orderNo: {}", order.getOrderNo());
        } catch (Exception e) {
            log.error("Failed to create order: {}", e.getMessage(), e);
            throw e;
        }
    }
}
```

**日志测试类**：

```java
class OrderServiceLogTest extends LogbackTestBase {

    @Autowired
    private OrderService orderService;

    @Override
    protected Class<?> getLoggerClass() {
        return OrderService.class;
    }

    @Test
    @DisplayName("创建订单成功时应记录 INFO 日志")
    void testCreateOrder_Success() {
        Order order = Order.builder()
            .userId(1001L)
            .orderNo("ORD123456")
            .totalAmount(BigDecimal.valueOf(199.99))
            .build();

        orderService.createOrder(order);

        List<ILoggingEvent> events = listAppender.getEvents();

        assertThat(events)
            .hasSize(2)
            .extracting(ILoggingEvent::getLevel, ILoggingEvent::getFormattedMessage)
            .containsExactly(
                tuple(Level.INFO, "Creating order for user: 1001"),
                tuple(Level.INFO, "Order created successfully, orderNo: ORD123456")
            );
    }

    @Test
    @DisplayName("创建订单失败时应记录 ERROR 日志")
    void testCreateOrder_Failed() {
        Order order = Order.builder()
            .userId(-1L) // 无效用户
            .build();

        assertThatThrownBy(() -> orderService.createOrder(order))
            .isInstanceOf(UserNotFoundException.class)
            .hasMessageContaining("User not found");

        List<ILoggingEvent> events = listAppender.getEvents();

        assertThat(events)
            .hasSize(1)
            .satisfies(event -> {
                assertThat(event.get(0).getLevel()).isEqualTo(Level.ERROR);
                assertThat(event.get(0).getFormattedMessage()).contains("Failed to create order");
            });

        ILoggingEvent errorEvent = events.get(0);
        assertThat(errorEvent.getThrowableProxy()).isNotNull();
        assertThat(((ThrowableProxy) errorEvent.getThrowableProxy()).getThrowable())
            .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("应能验证日志中包含特定参数")
    void testLogContainsUserId() {
        Order order = Order.builder().userId(8888L).build();
        orderService.createOrder(order);

        assertThat(listAppender.hasEvent(Level.INFO, "8888")).isTrue();
        assertThat(listAppender.hasEvent(Level.ERROR, "8888")).isFalse();
    }
}
```

### 18.4 使用 AssertJ 增强日志断言

```java
import static org.assertj.core.api.Assertions.*;
import static org.assertj.core.api.HamcrestCondition.*;

import org.hamcrest.Matchers;

@Test
void testLogAssertions() {
    logger.info("User {} logged in from {}", "Alice", "192.168.1.1");

    List<ILoggingEvent> events = listAppender.getEvents();

    // 基本断言
    assertThat(events).hasSize(1);

    // 获取第一条日志
    ILoggingEvent event = events.get(0);

    // 验证日志级别
    assertThat(event.getLevel()).isEqualTo(Level.INFO);

    // 验证格式化后的消息（参数已替换）
    assertThat(event.getFormattedMessage()).isEqualTo("User Alice logged in from 192.168.1.1");

    // 验证原始消息（包含占位符 {}）
    assertThat(event.getMessage()).isEqualTo("User {} logged in {}");

    // 验证参数
    assertThat(event.getArgumentArray()).containsExactly("Alice", "192.168.1.1");

    // 验证 MDC（如果使用了 MDC）
    // logger.info("User {} logged in", "Alice"); // 之前先设置 MDC
    // assertThat(event.getMDCPropertyMap()).containsEntry("user", "Alice");
}
```

### 18.5 验证异常堆栈信息

```java
@Test
void testExceptionStackTrace() {
    try {
        orderService.processOrder(null);
    } catch (Exception expected) {
        // 预期异常
    }

    List<ILoggingEvent> events = listAppender.getEvents();

    ILoggingEvent errorEvent = events.stream()
        .filter(e -> e.getLevel() == Level.ERROR)
        .findFirst()
        .orElseThrow();

    assertThat(errorEvent.getThrowableProxy()).isNotNull();

    Throwable throwable = ((ThrowableProxy) errorEvent.getThrowableProxy()).getThrowable();

    assertThat(throwable)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Order cannot be null");

    assertThat(throwable.getStackTrace())
        .isNotEmpty()
        .hasAtLeastOneElementOfType(StackTraceElement.class);
}
```

### 18.6 捕获特定 Logger 的日志

```java
@Test
void testMultipleLoggers() {
    // 创建两个不同的 Appender
    ListAppender orderAppender = new ListAppender();
    ListAppender paymentAppender = new ListAppender();
    orderAppender.start();
    paymentAppender.start();

    Logger orderLogger = (Logger) LoggerFactory.getLogger(OrderService.class);
    Logger paymentLogger = (Logger) LoggerFactory.getLogger(PaymentService.class);

    orderLogger.addAppender(orderAppender);
    paymentLogger.addAppender(paymentAppender);

    try {
        orderLogger.info("Order log");
        paymentLogger.info("Payment log");
        paymentLogger.error("Payment failed");
    } finally {
        orderAppender.stop();
        paymentAppender.stop();
        orderLogger.detachAppender(orderAppender);
        paymentLogger.detachAppender(paymentAppender);
    }

    assertThat(orderAppender.getEvents())
        .hasSize(1)
        .extracting(ILoggingEvent::getFormattedMessage)
        .containsExactly("Order log");

    assertThat(paymentAppender.getEvents())
        .hasSize(2)
        .extracting(ILoggingEvent::getLevel)
        .containsExactly(Level.INFO, Level.ERROR);
}
```

### 18.7 Spring Boot 集成测试中的日志断言

```java
@SpringBootTest
class OrderControllerIntegrationTest {

    private ListAppender<ILoggingEvent> logAppender;

    @BeforeEach
    void setUp() {
        Logger logger = (Logger) LoggerFactory.getLogger(OrderService.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        logger.addAppender(logAppender);
    }

    @AfterEach
    void tearDown() {
        Logger logger = (Logger) LoggerFactory.getLogger(OrderService.class);
        logger.detachAppender(logAppender);
        logAppender.stop();
    }

    @Test
    @DisplayName("创建订单时应记录日志")
    void testCreateOrder_WithLogVerification(MockMvc mvc) throws Exception {
        mvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1}"))
            .andExpect(status().isOk());

        assertThat(logAppender.getEvents())
            .anyMatch(event ->
                event.getLevel() == Level.INFO &&
                event.getFormattedMessage().contains("Order created")
            );
    }
}
```

### 18.8 内存 Appender vs 其他方式对比

| 方式 | 实现复杂度 | 功能强度 | 适用场景 |
|------|----------|---------|---------|
| **内存 Appender** | ⭐⭐ 中等 | ⭐⭐⭐⭐ 强大 | 精确断言日志内容、异常、MDC |
| `OutputCapture` | ⭐ 简单 | ⭐⭐ 基础 | 仅验证字符串包含 |
| `LogCaptor` | ⭐⭐ 简单 | ⭐⭐⭐ 中等 | 验证日志级别和消息 |
| Spy/Stub Logger | ⭐⭐⭐ 复杂 | ⭐⭐⭐ 中等 | 特定测试框架配合 |

**内存 Appender 优势**：
- 可以获取完整的 `ILoggingEvent`，包括日志级别、消息、参数、异常堆栈、MDC 等
- 不依赖 Spring Test 或第三方库
- 可以同时捕获多个 Logger 的日志
- 可以验证异常堆栈信息

### 18.9 常用日志事件断言示例

```java
@Test
void testCommonLogAssertions() {
    logger.info("Processing request from {} at {}", "192.168.1.1", "10:00");

    List<ILoggingEvent> events = listAppender.getEvents();
    assertThat(events).hasSize(1);

    ILoggingEvent event = events.get(0);

    // 断言日志级别
    assertThat(event.getLevel()).isIn(Level.INFO, Level.DEBUG, Level.WARN, Level.ERROR);

    // 断言消息包含
    assertThat(event.getFormattedMessage()).contains("Processing request");

    // 断言参数
    assertThat(event.getArgumentArray()).contains("192.168.1.1", "10:00");

    // 断言无异常
    assertThat(event.getThrowableProxy()).isNull();

    // 断言有异常
    assertThat(event.getThrowableProxy()).isNotNull();
}
```

---

## 十八、常见问题与最佳实践

**本章节汇总了单元测试中的常见问题和最佳实践**，帮助开发者避免常见的测试陷阱。

### 18.1 测试隔离问题

```java
// 问题：静态变量共享
class BadTest {
    private static int counter = 0;

    @Test
    void test1() {
        counter++;
        assertThat(counter).isEqualTo(1); // 可能失败！
    }

    @Test
    void test2() {
        counter++; // 可能受 test1 影响
    }
}

// 解决：使用实例变量
class GoodTest {
    private int counter = 0; // 每个测试独立实例

    @Test
    void test1() {
        counter++;
        assertThat(counter).isEqualTo(1);
    }

    @Test
    void test2() {
        counter++; // 独立实例，不受影响
        assertThat(counter).isEqualTo(1);
    }
}
```

### 18.2 Mock 对象调用真实方法问题

```java
// 问题：when() 会先调用真实方法
class BadSpyTest {
    @Spy
    private List<String> spyList = new ArrayList<>();

    @Test
    void testBad() {
        when(spyList.size()).thenReturn(10); // 调用真实方法，可能有副作用
    }
}

// 解决：使用 doReturn().when()
class GoodSpyTest {
    @Spy
    private List<String> spyList = new ArrayList<>();

    @Test
    void testGood() {
        doReturn(10).when(spyList).size(); // 不会调用真实方法
    }
}
```

### 18.3 参数化测试参数不匹配

```java
// 问题：参数数量不匹配
@ParameterizedTest
@CsvSource({"Alice, 25"}) // 只有2个参数
void testBad(String name, int age, String email) { // 需要3个参数
    // 运行时错误
}

// 解决：确保参数匹配
@ParameterizedTest
@CsvSource({"Alice, 25, alice@example.com"})
void testGood(String name, int age, String email) {
    assertThat(name).isNotEmpty();
}
```

### 18.4 测试命名规范

```java
// 推荐：描述性名称
@Test
void shouldReturnUserWhenIdExists() { }

@Test
void shouldThrowExceptionWhenUserNotFound() { }

@Test
void shouldValidateEmailFormat() { }

// 或使用 @DisplayName
@Test
@DisplayName("当用户存在时，返回用户信息")
void testGetUser() { }
```

### 16.5 AAA 模式

```java
@Test
void testWithdrawMoney() {
    // Arrange - 准备测试数据
    Account account = new Account(BigDecimal.valueOf(1000));
    account.setFrozen(true);

    // Act - 执行被测试的方法
    account.withdraw(BigDecimal.valueOf(100));

    // Assert - 验证结果
    assertThat(account.getBalance())
        .isEqualByComparingTo(BigDecimal.valueOf(900));
    assertThat(account.isFrozen()).isTrue();
}
```

### 16.6 Maven Test 命令参数速查

Maven 通过 `maven-surefire-plugin` 执行测试，以下是常用命令参数。

#### 16.6.1 基本测试命令

```bash
# 运行所有测试
mvn test

# 运行特定模块的测试
mvn test -pl provider

# 运行多个模块的测试
mvn test -pl provider,gateway

# 跳过测试
mvn clean package -DskipTests
```

#### 16.6.2 指定测试类

```bash
# 运行单个测试类
mvn test -Dtest=ProductControllerTest

# 运行多个测试类（逗号分隔）
mvn test -Dtest=ProductControllerTest,OrderServiceTest

# 使用通配符匹配测试类
mvn test -Dtest="*ControllerTest"           # 匹配所有 ControllerTest 结尾的类
mvn test -Dtest="*Test"                    # 匹配所有 Test 结尾的类
mvn test -Dtest="**/*IT"                   # 匹配所有 IT 结尾的类（集成测试）

# 排除特定测试类
mvn test -Dtest="!*IntegrationTest"        # 排除所有 IntegrationTest 结尾的类
mvn test -Dtest="*Test,!*IntegrationTest"  # 运行 Test 结尾但排除 IntegrationTest
```

**注意**：`excludes` 配置只在不使用 `-Dtest` 参数时生效。`-Dtest` 会覆盖 pom.xml 中的 excludes 配置。

#### 16.6.3 测试分组（需要 JUnit 5 @Tag）

```bash
# 运行指定标签的测试
mvn test -Dgroups="unit"

# 排除指定标签的测试
mvn test -DexcludedGroups="integration"

# 运行多个标签
mvn test -Dgroups="unit,integration"
```

需要在 pom.xml 中配置：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <groups>unit</groups>  <!-- 只运行 unit 标签的测试 -->
    </configuration>
</plugin>
```

#### 16.6.4 跳过特定测试

```bash
# 跳过单元测试
mvn clean package -DskipTests

# 跳过特定测试类
mvn test -Dtest="!SkipThisTest"

# 跳过测试失败时继续
mvn test -Dmaven.test.failure.ignore=true
```

#### 16.6.5 输出控制

```bash
# 显示详细测试输出
mvn test -Dsurefire.useFile=false

# 只运行失败的测试
mvn test -Dsurefire.rerunFailingTestsCount=2

# 生成测试报告
mvn test -DgenerateReports=true

# 不生成测试报告
mvn test -DskipReports=true
```

#### 16.6.6 并行执行

```bash
# 启用并行测试
mvn test -Dparallel=methods

# 指定线程数
mvn test -DthreadCount=4

# 并行执行 + 线程数
mvn test -Dparallel=methods -DthreadCount=4
```

在 pom.xml 中配置：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <parallel>methods</parallel>
        <threadCount>4</threadCount>
        <perCoreThreadCount>true</perCoreThreadCount>
    </configuration>
</plugin>
```

#### 16.6.7 指定配置文件

```bash
# 使用指定 profile 运行测试
mvn test -Pci

# 使用指定 Spring profile
mvn test -Dspring.profiles.active=test
```

#### 16.6.8 与 JaCoCo 配合

```bash
# 运行测试并生成覆盖率报告
mvn clean test

# 跳过覆盖率检查（仅生成报告）
mvn test -Djacoco.skip=true

# 指定覆盖率报告输出目录
mvn test -Djacoco.outputDirectory=target/coverage
```

#### 16.6.9 常用命令组合

```bash
# CI/CD 流水线：跳过集成测试，快速反馈
mvn clean test

# 本地开发：运行所有测试
mvn test

# 本地开发：运行特定模块的所有测试
mvn test -pl provider

# 本地开发：运行特定测试类
mvn test -pl provider -Dtest="*ControllerTest"

# 调试：显示详细输出，运行单个测试
mvn test -pl provider -Dtest=ProductControllerTest -Dsurefire.useFile=false

# 调试：重新运行上次失败的测试
mvn test -pl provider -Dsurefire.rerunFailingTestsCount=2

# 预发布：跳过测试，只打包
mvn clean package -DskipTests
```

#### 16.6.10 Maven Test 参数速查表

| 参数 | 说明 | 示例 |
|------|------|------|
| `-Dtest=ClassName` | 运行指定测试类 | `-Dtest=ProductControllerTest` |
| `-Dtest=*Pattern*` | 使用通配符匹配 | `-Dtest="*Controller*"` |
| `-Dtest=!ClassName` | 排除指定测试类 | `-Dtest="!*IntegrationTest"` |
| `-DskipTests` | 跳过测试（不运行） | `mvn clean package -DskipTests` |
| `-Dgroups=tag` | 运行指定标签的测试 | `-Dgroups=unit` |
| `-DexcludedGroups=tag` | 排除指定标签的测试 | `-DexcludedGroups=integration` |
| `-Dparallel=mode` | 并行执行模式 | `-Dparallel=methods` |
| `-DthreadCount=n` | 并行线程数 | `-DthreadCount=4` |
| `-Dsurefire.useFile=false` | 显示详细输出 | `-Dsurefire.useFile=false` |
| `-Dmaven.test.failure.ignore=true` | 忽略测试失败 | `-Dmaven.test.failure.ignore=true` |
| `-Dsurefire.rerunFailingTestsCount=n` | 失败重试次数 | `-Dsurefire.rerunFailingTestsCount=2` |
| `-Djacoco.skip=true` | 跳过 JaCoCo | `-Djacoco.skip=true` |
| `-Pprofile` | 使用 Maven profile | `-Pci` |
| `-pl module` | 指定模块 | `-pl provider` |

---

## 十九、快速参考

**本章节提供测试相关知识的快速查阅**，将常用的注解、断言、方法等以速查表的形式呈现，方便在实际开发中快速查找。

### 19.1 常用注解速查

```java
// 生命周期:
@BeforeAll      // 所有测试前执行一次（必须是 static 方法）
@AfterAll       // 所有测试后执行一次（必须是 static 方法）
@BeforeEach     // 每个测试前执行
@AfterEach      // 每个测试后执行

// 测试执行:
@Test                       // 测试方法
@ParameterizedTest          // 参数化测试
@RepeatedTest(n)            // 重复测试 n 次
@Disabled                    // 禁用测试
@Tag("tag")                 // 测试分组

// 条件执行:
@EnabledOnOs(OS.LINUX)                // 只在 Linux 运行
@EnabledOnJre(JRE.JAVA_17)            // 只在 Java 17 运行
@EnabledIfEnvironmentVariable(named, value)  // 环境变量条件

// Mock:
@Mock            // Mockito Mock 对象（需 @ExtendWith(MockitoExtension)）
@Spy             // Mockito Spy 对象
@MockBean        // Spring Boot Mock Bean（注册到 Spring 容器）
@SpyBean         // Spring Boot Spy Bean
@InjectMocks     // 自动注入到被测试对象

// Spring 测试:
@SpringBootTest  // 完整应用测试
@WebMvcTest      // Web 层切片
@DataJpaTest     // JPA 切片
@JsonTest        // JSON 序列化测试
@Transactional    // 测试事务（自动回滚）
@ActiveProfiles  // 激活指定配置
```

### 19.2 AssertJ 常用断言

```
对象:
  isEqualTo()     - 相等
  isNotEqualTo()  - 不等
  isNull()        - 为空
  isNotNull()     - 不为空
  isSameAs()      - 同一引用
  isInstanceOf()  - 类型检查

字符串:
  contains()      - 包含
  startsWith()    - 开头
  endsWith()      - 结尾
  matches()       - 正则匹配
  isEmpty()       - 为空
  isBlank()       - 为空白

数字:
  isGreaterThan() - 大于
  isLessThan()   - 小于
  isBetween()    - 之间
  isPositive()   - 正数
  isNegative()   - 负数

集合:
  hasSize()       - 大小
  contains()      - 包含
  containsExactly()  // 精确包含
  isEmpty()         // 为空
  allMatch()        // 全部匹配
  anyMatch()        // 任意匹配

// 异常:
assertThatThrownBy(() -> {}).isInstanceOf()
assertThatExceptionOfType().isThrownBy()
```

### 19.3 Mockito 常用方法

Mockito 主要用于**模拟（Mock）依赖对象**，使测试更加专注和快速。

```java
// Stubbing - 设置方法返回值
when(mock.method()).thenReturn(value);           // 返回值
when(mock.method()).thenThrow(exception);       // 抛出异常
when(mock.method()).thenAnswer(invocation -> {}); // 动态返回值
doReturn(value).when(mock).method();            // doReturn 风格

// 验证 - 确认方法被调用
verify(mock).method();                           // 验证调用一次
verify(mock, times(n)).method();                 // 验证调用 n 次
verify(mock, never()).method();                  // 验证从未调用
verify(mock, atLeastOnce()).method();           // 至少调用一次
verify(mock, atMost(n)).method();               // 至多调用 n 次

// 复杂场景
when(mock.getUser().getAddress().getCity()).thenReturn("Beijing"); // 深度 Stub
verifyNoMoreInteractions(mock);                 // 验证无其他调用
verifyZeroInteractions(mock);                   // 验证从未调用
```

---

## 二十、分层架构测试最佳实践

### 20.1 各层测试职责概述

在典型的 Spring Boot 分层架构中，测试需要覆盖 Controller 层、Service 层和 DAO/Mapper 层。**每层测试的关注点不同**，合理分配测试资源可以提高测试效率和质量。

| 层级 | 测试重点 | 测试类型 | 执行速度 |
|------|----------|----------|----------|
| **Controller** | 请求响应、参数校验、异常处理 | 单元测试/集成测试 | 快 |
| **Service** | 业务逻辑、事务边界、复杂计算 | 单元测试 | 非常快 |
| **DAO/Mapper** | SQL 正确性、数据持久化 | 集成测试 | 较慢 |

### 20.2 Controller 层测试

#### 20.2.1 测试目标

Controller 层是系统的对外接口，测试重点包括：
- **HTTP 状态码**：返回是否符合预期（200、201、400、404、500等）
- **响应数据**：返回的 JSON 结构是否正确
- **参数校验**：无效参数是否被正确拒绝
- **异常处理**：异常情况是否返回友好的错误信息

#### 18.2.2 推荐方案：@WebMvcTest 切片测试

`@WebMvcTest` 是专门为 Controller 测试设计的切片测试注解，它**只加载 Web 层组件**，不加载完整的应用上下文，因此启动速度很快。

```java
@WebMvcTest(controllers = UserController.class)  // 只加载 UserController
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean          // 替换 Spring 容器中的 UserService
    private UserService userService;

    @MockBean
    private ValidationService validationService;

    @Test
    @DisplayName("GET /api/users/{id} - 用户存在时返回200")
    void testGetUser_Success() throws Exception {
        // 准备测试数据
        User user = new User(1L, "Alice", "alice@example.com");
        when(userService.findById(1L)).thenReturn(user);

        // 执行 GET 请求并验证
        mockMvc.perform(get("/api/users/1"))
            .andExpect(status().isOk())                    // 验证状态码
            .andExpect(jsonPath("$.id").value(1))           // 验证 JSON 结构
            .andExpect(jsonPath("$.name").value("Alice"))
            .andExpect(jsonPath("$.email").value("alice@example.com"));

        // 验证交互
        verify(userService).findById(1L);
    }

    @Test
    @DisplayName("GET /api/users/{id} - 用户不存在时返回404")
    void testGetUser_NotFound() throws Exception {
        when(userService.findById(999L)).thenReturn(null);

        mockMvc.perform(get("/api/users/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("用户不存在"));

        verify(userService).findById(999L);
    }

    @Test
    @DisplayName("POST /api/users - 参数校验失败返回400")
    void testCreateUser_ValidationError() throws Exception {
        when(validationService.validate(any()))
            .thenReturn(List.of(new ValidationError("email", "邮箱格式不正确")));

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"email\":\"invalid\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("email"));

        verify(validationService).validate(any());
    }
}
```

#### 18.2.3 为什么使用 @MockBean 而不是 @Mock？

```java
@MockBean   // 替换 Spring 容器中的 Bean，用于 @WebMvcTest、@DataJpaTest 等切片测试
private UserService userService;

@Mock       // 仅创建 Mock 对象，不注入 Spring 容器，用于纯单元测试
private UserService userService;
```

**关键区别**：`@MockBean` 会将 Mock 对象放入 Spring 容器中，替换原有的 Bean；而 `@Mock` 只是创建一个普通的 Mockito Mock 对象。

#### 18.2.4 常见的 MockMvc 请求验证方法

```java
// 状态码验证
.andExpect(status().isOk())
.andExpect(status().isCreated())
.andExpect(status().isBadRequest())
.andExpect(status().isNotFound())
.andExpect(status().isInternalServerError())

// JSON 路径验证
.andExpect(jsonPath("$.id").value(1))
.andExpect(jsonPath("$.name").exists())
.andExpect(jsonPath("$.address.city").value("Beijing"))
.andExpect(jsonPath("$").isArray())
.andExpect(jsonPath("$.length()").value(3))

// Header 验证
.andExpect(header().string("X-Request-Id", "12345"))
.andExpect(header().exists("Authorization"))

// ContentType 验证
.andExpect(content().contentType(MediaType.APPLICATION_JSON))

// Model 属性验证
.andExpect(model().attribute("user", user))
.andExpect(model().hasNoErrors())
```

### 18.3 Service 层测试

#### 18.3.1 测试目标

Service 层是业务逻辑的核心，测试重点包括：
- **业务逻辑**：计算、转换、规则判断是否正确
- **事务边界**：事务是否正确开启、提交或回滚
- **依赖调用**：是否正确调用了依赖的 DAO 或外部服务
- **边界条件**：空值、极值的处理

#### 18.3.2 推荐方案：纯 Mockito 单元测试

Service 层测试推荐使用**纯单元测试**方式，不启动 Spring 容器，使用 Mockito 模拟依赖。这种方式**执行速度最快**，且测试用例之间完全隔离。

```java
@ExtendWith(MockitoExtension.class)  // 使用 MockitoExtension，无需 Spring 容器
class OrderServiceTest {

    @Mock           // 模拟依赖的 DAO/Mapper
    private OrderMapper orderMapper;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks    // 自动注入 Mock 对象到 OrderService
    private OrderService orderService;

    @Test
    @DisplayName("创建订单 - 验证库存扣减和订单保存")
    void testCreateOrder() {
        // 准备测试数据
        OrderRequest request = new OrderRequest();
        request.setUserId(1L);
        request.setProductId(10L);
        request.setQuantity(2);

        Product product = new Product();
        product.setId(10L);
        product.setStock(100);
        product.setPrice(new BigDecimal("99.00"));

        Order order = new Order();
        order.setId(1L);
        order.setOrderNo("ORD20240101001");

        // Stub 行为
        when(productMapper.selectById(10L)).thenReturn(product);
        when(orderMapper.insert(any(Order.class))).thenReturn(1);

        // 执行
        Order result = orderService.createOrder(request);

        // 验证结果
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTotalAmount())
            .isEqualByComparingTo(new BigDecimal("198.00"));

        // 验证交互
        verify(productMapper).selectById(10L);
        verify(productMapper).updateStock(10L, 2);  // 验证库存扣减
        verify(orderMapper).insert(any(Order.class));
    }

    @Test
    @DisplayName("创建订单 - 库存不足时抛出异常")
    void testCreateOrder_InsufficientStock() {
        Product product = new Product();
        product.setId(10L);
        product.setStock(1);  // 库存不足

        when(productMapper.selectById(10L)).thenReturn(product);

        OrderRequest request = new OrderRequest();
        request.setProductId(10L);
        request.setQuantity(10);  // 需求量大于库存

        assertThatThrownBy(() -> orderService.createOrder(request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("库存不足");

        // 验证订单未被保存
        verify(orderMapper, never()).insert(any(Order.class));
    }
}
```

#### 18.3.3 何时使用 @Spy 而非 @Mock？

当需要**保留真实方法调用**，只覆盖部分行为时，使用 `@Spy`：

```java
@Spy
private OrderService orderService;  // 使用真实对象

@Test
void testWithPartialRealBehavior() {
    // stub 部分方法
    doReturn(true).when(orderService).isVipUser(anyLong());

    // 其他方法仍然调用真实实现
    Order result = orderService.calculateDiscount(order);

    assertThat(result.getDiscount()).isGreaterThan(0);
}
```

#### 18.3.4 事务测试

Service 层通常涉及事务管理，测试时需要注意：

```java
@Test
@DisplayName("批量操作 - 事务回滚测试")
void testTransactionRollback() {
    // 使用 Spring 容器测试才能验证事务
    // 此时需要使用 @SpringBootTest + @Transactional
}

@SpringBootTest
@Transactional  // 测试结束后自动回滚
class OrderServiceTransactionTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderMapper orderMapper;

    @Test
    @DisplayName("异常发生时事务回滚")
    void testTransactionRollback() {
        int countBefore = orderMapper.selectCount(null);

        assertThatThrownBy(() -> orderService.createOrderWithError())
            .isInstanceOf(RuntimeException.class);

        // 事务回滚，数据库记录不变
        int countAfter = orderMapper.selectCount(null);
        assertThat(countAfter).isEqualTo(countBefore);
    }
}
```

### 18.4 DAO/Mapper 层测试

#### 18.4.1 测试目标

DAO/Mapper 层直接与数据库交互，测试重点包括：
- **SQL 正确性**：查询条件、分页、排序是否正确
- **数据持久化**：新增、修改、删除是否成功
- **关联查询**：多表关联查询结果是否正确
- **事务处理**：批量操作的事务行为

#### 18.4.2 推荐方案：@DataJpaTest 或 @SpringBootTest + H2

MyBatis-Plus 的 Mapper 测试推荐使用**嵌入式数据库（如 H2）** 进行集成测试，避免对正式数据库的影响。

```java
@SpringBootTest
@ActiveProfiles("test")           // 激活测试配置，使用 H2 数据源
@Transactional                     // 测试结束后自动回滚
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductMapperTest {

    @Autowired
    private ProductMapper productMapper;

    @Test
    @Order(1)
    @DisplayName("插入商品 - 验证自增ID")
    void testInsert() {
        Product product = new Product();
        product.setName("Test Product");
        product.setPrice(new BigDecimal("99.00"));
        product.setStock(100);
        product.setCategory("测试分类");
        product.setStatus(1);

        int result = productMapper.insert(product);

        assertThat(result).isEqualTo(1);
        assertThat(product.getId()).isNotNull();  // 验证自增 ID
    }

    @Test
    @Order(2)
    @DisplayName("根据ID查询 - 验证返回对象完整性")
    void testSelectById() {
        Product product = productMapper.selectById(1L);

        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(1L);
        assertThat(product.getName()).isNotBlank();
        assertThat(product.getPrice()).isNotNull();
    }

    @Test
    @DisplayName("条件查询 - LambdaQueryWrapper")
    void testSelectByWrapper() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getCategory, "手机")
               .gt(Product::getPrice, new BigDecimal("5000"))
               .orderByDesc(Product::getCreateTime)
               .last("LIMIT 10");

        List<Product> products = productMapper.selectList(wrapper);

        assertThat(products).isNotEmpty();
        assertThat(products).allMatch(p -> p.getCategory().equals("手机"));
        assertThat(products).allMatch(p -> p.getPrice().compareTo(new BigDecimal("5000")) > 0);
    }

    @Test
    @DisplayName("分页查询 - 验证分页结果")
    void testSelectPage() {
        IPage<Product> page = new Page<>(1, 2);  // 第1页，每页2条

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Product::getId);

        IPage<Product> result = productMapper.selectPage(page, wrapper);

        assertThat(result.getCurrent()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
        assertThat(result.getTotal()).isGreaterThan(0);
    }

    @RepeatedTest(3)  // 重复执行3次，验证插入稳定性
    @DisplayName("批量插入 - 重复测试")
    void testBatchInsert(RepetitionInfo info) {
        for (int i = 0; i < 10; i++) {
            Product product = new Product();
            product.setName("Batch Product " + i);
            product.setPrice(new BigDecimal("10.00"));
            product.setStock(10);
            product.setStatus(1);

            productMapper.insert(product);
        }

        assertThat(productMapper.selectCount(null)).isGreaterThan(0);
    }

    @Test
    @DisplayName("更新商品 - 验证更新结果")
    void testUpdate() {
        Product product = productMapper.selectById(1L);
        String originalName = product.getName();
        String newName = "Updated " + originalName;

        product.setName(newName);
        int result = productMapper.updateById(product);

        assertThat(result).isEqualTo(1);

        Product updated = productMapper.selectById(1L);
        assertThat(updated.getName()).isEqualTo(newName);
    }

    @Test
    @DisplayName("删除商品 - 验证软删除")
    void testDelete() {
        // 先插入一条数据
        Product product = new Product();
        product.setName("To Be Deleted");
        product.setPrice(new BigDecimal("1.00"));
        product.setStock(1);
        product.setStatus(1);
        productMapper.insert(product);
        Long deletedId = product.getId();

        // 执行删除
        int result = productMapper.deleteById(deletedId);

        assertThat(result).isEqualTo(1);

        // 验证是否软删除（查询不到）
        Product deleted = productMapper.selectById(deletedId);
        assertThat(deleted).isNull();  // MyBatis-Plus 自动处理逻辑删除
    }
}
```

#### 18.4.3 测试数据配置

使用 `@Sql` 注解加载测试数据：

```java
@Sql(scripts = "/db/test-data.sql", executionPhase = BEFORE_TEST_METHOD)
@Sql(scripts = "/db/cleanup.sql", executionPhase = AFTER_TEST_METHOD)
@Test
void testWithTestData() {
    // 测试方法执行前加载数据，执行后清理
}
```

或者使用 `H2` 的 `data-h2.sql` 文件自动加载：

```properties
# application-test.yml
spring:
  datasource:
    url: jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
    driver-class-name: org.h2.Driver
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema-h2.sql
      data-locations: classpath:db/data-h2.sql
```

### 18.5 测试金字塔策略

#### 18.5.1 金字塔模型

```
                    ▲
                   /█\        UI/端到端测试 (少量)
                  /███\
                 /█████\     集成测试 (适量)
                /███████\
               /█████████\   单元测试 (大量)
              /███████████\
             ▔▔▔▔▔▔▔▔▔▔▔▔▔
```

#### 18.5.2 各层测试比例建议

| 层级 | 建议比例 | 说明 |
|------|----------|------|
| **单元测试** | 70% | Controller、Service 的纯逻辑测试 |
| **集成测试** | 20% | Mapper 测试、使用 H2 的 DAO 测试 |
| **端到端测试** | 10% | 关键业务流程、跨系统交互 |

#### 18.5.3 实际项目中的测试策略

```
┌─────────────────────────────────────────────────────────────┐
│                    Controller 层                            │
│  • @WebMvcTest 切片测试                                      │
│  • Mock 所有 Service 依赖                                   │
│  • 验证 HTTP 响应、状态码、参数校验                           │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼ (Mock)
┌─────────────────────────────────────────────────────────────┐
│                    Service 层                               │
│  • @ExtendWith(MockitoExtension.class) 纯单元测试            │
│  • Mock Mapper/其他 Service 依赖                            │
│  • 验证业务逻辑、计算、事务                                   │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼ (使用 H2)
┌─────────────────────────────────────────────────────────────┐
│                    Mapper/DAO 层                            │
│  • @SpringBootTest + @ActiveProfiles("test")                │
│  • 使用嵌入式 H2 数据库                                     │
│  • 验证 SQL 正确性、数据持久化                                │
└─────────────────────────────────────────────────────────────┘
```

### 18.6 常见问题与解决方案

#### 问题1：MockMvc 返回 404

**可能原因**：
- `@WebMvcTest` 未指定正确的 Controller
- Controller 未被扫描到（缺少 `@RestController` 注解）

**解决方案**：
```java
@WebMvcTest(controllers = UserController.class)
@Import(UserController.class)  // 显式导入
class UserControllerTest { }
```

#### 问题2：Mock 对象没有注入成功

**可能原因**：
- 使用了 `@Mock` 而不是 `@MockBean`（在 Spring 测试中）
- `@InjectMocks` 不支持构造函数注入

**解决方案**：
```java
// 错误：@Mock 用于纯单元测试
@Mock
private UserService userService;

// 正确：在 Spring 测试中使用 @MockBean
@MockBean
private UserService userService;
```

#### 问题3：Service 测试中 Mock 对象为 null

**可能原因**：
- 忘记添加 `@ExtendWith(MockitoExtension.class)`
- `@InjectMocks` 无法找到合适的构造函数

**解决方案**：
```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    // 显式构造函数
    private UserService userService;

    UserServiceTest() {
        userService = new UserService(userRepository);
    }

    // 或者使用 @InjectMocks 自动注入
}
```

#### 问题4：Mapper 测试数据不干净

**可能原因**：
- 测试之间数据相互影响
- 未使用 `@Transactional` 回滚

**解决方案**：
```java
@SpringBootTest
@Transactional  // 自动回滚
class ProductMapperTest {
    // 每个测试方法结束后数据回滚
}
```

### 18.7 测试代码规范

#### 命名规范

```java
// 推荐：描述性测试名称
@Test
void shouldReturnUserWhenUserIdExists() { }

@Test
void shouldThrowExceptionWhenUserNotFound() { }

@Test
@DisplayName("当用户已存在时，抛出重复注册异常")
void testDuplicateRegistration() { }

// 不推荐：模糊的名称
@Test
void testGetUser() { }  // 什么情况下的 getUser？

@Test
void test1() { }  // 完全不知道测试什么
```

#### 测试结构（AAA 模式）

```java
@Test
void testOrderCreation() {
    // Arrange - 准备测试数据（可选）
    OrderRequest request = new OrderRequest();
    request.setUserId(1L);
    request.setProductId(10L);

    Product product = createTestProduct(10L);
    when(productMapper.selectById(10L)).thenReturn(product);

    // Act - 执行被测试的方法
    Order order = orderService.createOrder(request);

    // Assert - 验证结果
    assertThat(order).isNotNull();
    assertThat(order.getId()).isNotNull();
    assertThat(order.getTotalAmount())
        .isEqualByComparingTo(product.getPrice());

    // Verify - 验证交互（可选）
    verify(orderMapper).insert(any(Order.class));
}
```

#### 测试隔离原则

```java
class BadTest {
    private static int counter = 0;  // ❌ 静态变量导致测试间共享

    @Test
    void test1() {
        counter++;
    }
}

class GoodTest {
    private int counter = 0;  // ✅ 实例变量，每个测试独立

    @Test
    void test1() {
        counter++;
    }
}
```

---

## 二十一、Testcontainers 容器化测试

**Testcontainers** 是一个 Java 库，它使用 Docker 容器为单元测试提供轻量级、可重复的数据库和服务依赖。与 H2 等内存数据库不同，Testcontainers 使用真实的数据库（如 MySQL、PostgreSQL）进行测试，更接近生产环境。

**核心优势**：

- 使用真实数据库，测试结果更可靠
- 自动管理容器生命周期
- 支持多种服务：MySQL、PostgreSQL、MongoDB、Redis、Kafka、Elasticsearch 等
- 可以在 CI/CD 中使用

### 21.1 Maven 依赖

```xml
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<!-- JUnit 5 支持 -->
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<!-- MySQL 支持 -->
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>mysql</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<!-- Maven plugin 用于 CI/CD -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <!-- 确保 Docker 可用 -->
        <environmentVariables>
            <DOCKER_HOST>unix:///var/run/docker.sock</DOCKER_HOST>
        </environmentVariables>
    </configuration>
</plugin>
```

### 21.2 基本使用：MySQL 容器测试

```java
@Testcontainers
@SpringBootTest
class UserRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("testdb")
        .withUsername("test")
        .withPassword("test")
        .withInitScript("db/schema-mysql.sql");  // 初始化脚本

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private UserRepository userRepository;

    @Test
    void testSaveAndFind() {
        User user = new User("Alice", "alice@example.com");
        userRepository.save(user);

        Optional<User> found = userRepository.findByEmail("alice@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Alice");
    }
}
```

### 21.3 更简洁的写法：@TestPropertySource

```java
@Testcontainers
@SpringBootTest
@ActiveProfiles("testcontainers")
class OrderRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("orders")
        .withUsername("root")
        .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    }

    @Autowired
    private OrderMapper orderMapper;

    @Test
    void testInsertBatch() {
        List<Order> orders = IntStream.range(0, 100)
            .mapToObj(i -> Order.builder()
                .orderNo("ORD-" + i)
                .userId((long) i)
                .totalAmount(BigDecimal.valueOf(i * 10))
                .build())
            .collect(Collectors.toList());

        orderMapper.insertBatch(orders);

        List<Order> found = orderMapper.selectList(null);
        assertThat(found).hasSize(100);
    }
}
```

### 20.4 服务依赖：同时启动多个容器

```java
@Testcontainers
@SpringBootTest
class ProductServiceIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("products");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
        .withExposedPorts(6379);

    @Container
    static GenericContainer<?> kafka = new GenericContainer<>("confluentinc/cp-kafka:7.5.0")
        .withExposedPorts(9092)
        .withEnv("KAFKA_ZOOKEEPER_CONNECT", "zookeeper:2181")
        .withEnv("KAFKA_ADVERTISED_LISTENERS", "PLAINTEXT://localhost:9092");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.kafka.bootstrap-servers", () ->
            kafka.getHost() + ":" + kafka.getMappedPort(9092));
    }

    @Autowired
    private ProductService productService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Test
    void testProductCache() {
        Product product = productService.getProductById(1L);

        // 验证 Redis 缓存
        String cached = (String) redisTemplate.opsForValue().get("product:1");
        assertThat(cached).isNotNull();
    }
}
```

### 20.5 共享容器（提升测试速度）

```java
public abstract class SharedMySQLTest {

    @Container
    protected static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("testdb")
        .withUsername("test")
        .withPassword("test")
        .withInitScript("db/schema.sql")
        .withReuse(true);  // 启用容器重用

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }
}

// 子类测试类
class UserRepositoryTest extends SharedMySQLTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testUser() {
        // 使用共享的 MySQL 容器
    }
}

class OrderRepositoryTest extends SharedMySQLTest {

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void testOrder() {
        // 使用同一个 MySQL 容器
    }
}
```

### 20.6 Testcontainers vs H2 对比

| 特性 | Testcontainers | H2 内存数据库 |
|------|---------------|--------------|
| 数据库类型 | 真实 MySQL/PostgreSQL | 模拟的 H2 |
| SQL 兼容 | 100% 兼容 | 可能存在差异 |
| 性能 | 较慢（容器启动） | 非常快 |
| 测试可靠性 | 高（接近生产） | 中等 |
| CI/CD 支持 | 需要 Docker | 原生支持 |
| 数据持久化 | 支持 | 不支持 |

**建议**：
- **单元测试**：使用 H2，快速反馈
- **集成测试**：使用 Testcontainers，更可靠
- **关键业务测试**：使用 Testcontainers，确保正确性

---

## 二十二、Spring Security 测试

Spring Security 提供了专门的测试支持，用于验证认证和授权逻辑。

### 22.1 Maven 依赖

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

### 22.2 @WithMockUser 模拟用户

```java
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void testAccessWithoutAuth() throws Exception {
        mvc.perform(get("/api/users/1"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void testAccessWithUserRole() throws Exception {
        mvc.perform(get("/api/users/1"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void testAccessWithAdminRole() throws Exception {
        mvc.perform(get("/api/admin/users"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void testAccessAdminEndpointWithUserRole() throws Exception {
        mvc.perform(get("/api/admin/users"))
            .andExpect(status().isForbidden());  // 403 Forbidden
    }
}
```

### 21.3 @WithMockUser 自定义用户属性

```java
@Test
@WithMockUser(
    username = "alice",
    password = "password",
    roles = {"USER", "ADMIN"},
    authorities = {"READ", "WRITE", "DELETE"}
)
void testCustomUser() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    assertThat(auth.getName()).isEqualTo("alice");
    assertThat(auth.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN", "READ", "WRITE", "DELETE");
}
```

### 21.4 @WithUserDetails 使用真实用户

```java
@SpringBootTest
class UserDetailsServiceTest {

    @Autowired
    private UserDetailsService userDetailsService;

    @Test
    @WithUserDetails("alice")  // 使用数据库中的真实用户
    void testWithRealUser() {
        UserDetails user = userDetailsService.loadUserByUsername("alice");
        assertThat(user.getUsername()).isEqualTo("alice");
    }
}
```

### 21.5 自定义 @WithSecurityContext

```java
// 定义自定义注解
@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithMockCustomUser.SecurityContextFactory.class)
public @interface WithMockCustomUser {
    String username() default "testuser";
    String role() default "USER";
}

// 实现 SecurityContextFactory
public class WithMockCustomUser.SecurityContextFactory
        implements WithSecurityContextFactory<WithMockCustomUser> {

    @Override
    public SecurityContext createSecurityContext(WithMockCustomUser annotation) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        UserDetails user = User.builder()
            .username(annotation.username())
            .password("{noop}password")
            .roles(annotation.role())
            .build();
        Authentication auth = new UsernamePasswordAuthenticationToken(
            user, null, user.getAuthorities()
        );
        context.setAuthentication(auth);
        return context;
    }
}

// 使用自定义注解
class ProductControllerTest {

    @Test
    @WithMockCustomUser(username = "merchant", role = "MERCHANT")
    void testMerchantAccess() {
        // 测试商家权限
    }
}
```

### 21.6 测试方法级安全 @PreAuthorize

```java
@Service
public class ProductService {

    @PreAuthorize("hasRole('ADMIN') or #product.owner == authentication.principal.username")
    public void updateProduct(Product product) {
        // 更新产品
    }

    @PreAuthorize("hasAuthority('WRITE')")
    public Product createProduct(Product product) {
        // 创建产品
        return product;
    }
}

@SpringBootTest
class ProductServiceSecurityTest {

    @Autowired
    private ProductService productService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void testAdminCanUpdateAnyProduct() {
        Product product = new Product();
        product.setOwner("other_user");
        // Admin 可以更新任何产品
        assertThatCode(() -> productService.updateProduct(product))
            .doesNotThrowAnyException();
    }

    @Test
    @WithMockUser(username = "alice")
    void testOwnerCanUpdateOwnProduct() {
        Product product = new Product();
        product.setOwner("alice");
        // 所有者可以更新自己的产品
        assertThatCode(() -> productService.updateProduct(product))
            .doesNotThrowAnyException();
    }

    @Test
    @WithMockUser(username = "alice")
    void testCannotUpdateOthersProduct() {
        Product product = new Product();
        product.setOwner("bob");
        // 非所有者不能更新产品
        assertThatThrownBy(() -> productService.updateProduct(product))
            .isInstanceOf(AccessDeniedException.class);
    }
}
```

### 21.7 CSRF 防护测试

```java
@SpringBootTest
@AutoConfigureMockMvc
class CsrfTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void testPostWithoutCsrfToken() throws Exception {
        mvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Alice\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void testPostWithCsrfToken() throws Exception {
        mvc.perform(post("/api/users")
                .with(csrf())  // 添加 CSRF Token
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Alice\"}"))
            .andExpect(status().isOk());
    }
}
```

### 21.8 Security 测试常用注解

| 注解 | 说明 |
|------|------|
| `@WithMockUser` | 模拟认证用户（内存用户） |
| `@WithUserDetails` | 使用真实 UserDetailsService 用户 |
| `@WithSecurityContext` | 自定义安全上下文 |
| `csrf()` | 添加 CSRF Token |
| `@TestExpectsDuplication` | 测试重复提交 |
| `@TestInOrder` | 测试执行顺序 |

---

## 二十三、测试数据构建

测试中需要大量测试数据，使用构建者模式和数据工厂可以大大简化测试代码。

### 23.1 Lombok @Builder 简化构建

```java
// 被测试类使用 @Builder
@Entity
@Builder
public class Order {
    private Long id;
    private String orderNo;
    private Long userId;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private LocalDateTime createTime;
}

// 测试中使用
@Test
void testOrderCreation() {
    Order order = Order.builder()
        .orderNo("ORD-123456")
        .userId(1001L)
        .totalAmount(BigDecimal.valueOf(299.99))
        .status(OrderStatus.PENDING)
        .build();

    orderService.createOrder(order);

    assertThat(order.getId()).isNotNull();
}
```

### 23.2 测试数据构建器封装

```java
// 集中管理测试数据构建
public class TestDataBuilder {

    public static Order buildOrder() {
        return Order.builder()
            .orderNo("ORD-" + UUID.randomUUID().toString().substring(0, 8))
            .userId(1001L)
            .totalAmount(BigDecimal.valueOf(100))
            .status(OrderStatus.PENDING)
            .createTime(LocalDateTime.now())
            .build();
    }

    public static Order buildOrder(Long userId, BigDecimal amount) {
        return Order.builder()
            .orderNo("ORD-" + UUID.randomUUID().toString().substring(0, 8))
            .userId(userId)
            .totalAmount(amount)
            .status(OrderStatus.PENDING)
            .build();
    }

    public static User buildUser() {
        return User.builder()
            .username("testuser-" + UUID.randomUUID().toString().substring(0, 6))
            .email("test@example.com")
            .age(25)
            .roles(List.of("USER"))
            .build();
    }

    public static Product buildProduct() {
        return Product.builder()
            .name("Test Product")
            .price(BigDecimal.valueOf(99.99))
            .stock(100)
            .category("Test Category")
            .status(ProductStatus.ACTIVE)
            .build();
    }
}

// 测试中使用
@Test
void testOrderWithBuilder() {
    Order order = TestDataBuilder.buildOrder(2001L, BigDecimal.valueOf(500));

    orderService.createOrder(order);

    assertThat(order.getUserId()).isEqualTo(2001L);
    assertThat(order.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(500));
}
```

### 22.3 Faker 生成随机测试数据

```xml
<dependency>
    <groupId>com.github.javafaker</groupId>
    <artifactId>javafaker</artifactId>
    <version>1.0.2</version>
    <scope>test</scope>
</dependency>
```

```java
class FakerDataTest {

    private Faker faker = new Faker();

    @Test
    void testRandomUser() {
        User user = User.builder()
            .username(faker.name().username())
            .email(faker.internet().emailAddress())
            .phone(faker.phoneNumber().cellPhone())
            .address(faker.address().fullAddress())
            .build();

        assertThat(user.getUsername()).isNotEmpty();
        assertThat(user.getEmail()).contains("@");
    }

    @Test
    void testRandomOrder() {
        Order order = Order.builder()
            .orderNo("ORD-" + faker.number().randomNumber(8, false))
            .userId(faker.number().randomNumber(6, false))
            .totalAmount(BigDecimal.valueOf(faker.number().randomDouble(2, 10, 1000)))
            .remark(faker.lorem().sentence())
            .build();

        assertThat(order.getOrderNo()).startsWith("ORD-");
    }

    @Test
    void testBulkInsert() {
        List<User> users = IntStream.range(0, 100)
            .mapToObj(i -> User.builder()
                .username(faker.name().username() + i)
                .email(faker.internet().emailAddress())
                .age(faker.number().numberBetween(18, 80))
                .build())
            .collect(Collectors.toList());

        userRepository.saveAll(users);

        assertThat(userRepository.count()).isGreaterThanOrEqualTo(100);
    }
}
```

### 22.4 Fixture Monkey（推荐）

**Fixture Monkey** 是韩国 NARU 公司开发的测试数据生成库，比 Faker 更强大，支持 Java 主流库的直接生成。

```xml
<dependency>
    <groupId>com.navercorp.fixturemonkey</groupId>
    <artifactId>fixture-monkey</artifactId>
    <version>0.4.14</version>
    <scope>test</scope>
</dependency>
```

```java
import com.navercorp.fixturemonkey.FixtureMonkey;
import com.navercorp.fixturemonkey.api.introspector.FieldReflectionIntrospector;

class FixtureMonkeyTest {

    FixtureMonkey fixture = FixtureMonkey.builder()
        .objectIntrospector(FieldReflectionIntrospector.INSTANCE)
        .build();

    @Test
    void testGenerateSimpleObject() {
        User user = fixture.giveMeOne(User.class);

        assertThat(user.getUsername()).isNotNull();
        assertThat(user.getEmail()).isNotNull();
    }

    @Test
    void testGenerateList() {
        List<User> users = fixture.giveMe(User.class, 10);

        assertThat(users).hasSize(10);
        assertThat(users).allMatch(u -> u.getUsername() != null);
    }

    @Test
    void testCustomizeFields() {
        User user = fixture.giveMeBuilder(User.class)
            .set("username", "fixed_user")
            .set("email", "fixed@example.com")
            .set("age", 25)
            .build();

        assertThat(user.getUsername()).isEqualTo("fixed_user");
        assertThat(user.getEmail()).isEqualTo("fixed@example.com");
        assertThat(user.getAge()).isEqualTo(25);
    }

    @Test
    void testWithNotNull() {
        // 生成非空对象（所有字段都有值）
        User user = fixture.giveMeBuilder(User.class)
            .notNull(User.class)
            .build();

        assertThat(user.getUsername()).isNotNull();
        assertThat(user.getEmail()).isNotNull();
        assertThat(user.getAge()).isNotZero();
    }

    @Test
    void testWithPostCondition() {
        // 生成后过滤
        User user = fixture.giveMeBuilder(User.class)
            .set("age", 25)
            .sample(
                it -> {
                    if (it.getAge() < 18) {
                        it.setAge(18);
                    }
                    return it;
                }
            );

        assertThat(user.getAge()).isGreaterThanOrEqualTo(18);
    }
}
```

### 22.5 测试数据构建策略对比

| 方式 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| `@Builder` | 简单、内联 | 需要在实体类添加注解 | 大部分场景 |
| 封装 Builder | 复用、可定制 | 需要维护额外类 | 复杂测试数据 |
| Faker | 真实感、随机 | 生成速度慢 | 压力测试 |
| Fixture Monkey | 强大、自动 | 需要额外依赖 | 大量测试数据 |

## 二十四、Sentinel 熔断限流测试

Sentinel 是阿里开源的流量控制、熔断降级组件，广泛应用于微服务架构中。Spring Cloud Alibaba 提供了与 Sentinel 的集成，测试时需要模拟流量控制、熔断降级等场景。

### 24.1 Maven 依赖

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-sentinel</artifactId>
</dependency>

<!-- Spring Boot Test 已包含 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- Sentinel 测试支持 -->
<dependency>
    <groupId>com.alibaba.csp</groupId>
    <artifactId>sentinel-core</artifactId>
    <scope>test</scope>
</dependency>
```

### 24.2 基本概念回顾

| 概念 | 说明 |
|------|------|
| **流控规则 (FlowRule)** | 限制QPS或并发线程数 |
| **降级规则 (DegradeRule)** | 熔断策略（响应时间、异常比例、异常数） |
| **热点规则 (ParamFlowRule)** | 热点参数限流 |
| **系统规则 (SystemRule)** | 系统负载、CPU 等限流 |

### 24.3 单元测试：使用 @MockBean 模拟 Sentinel

**被测试服务**：

```java
@Service
public class ProductService {

    @Autowired
    private ProductMapper productMapper;

    @SentinelResource(value = "getProduct",
        fallback = "getProductFallback",
        blockHandler = "getProductBlockHandler")
    public ProductDTO getProduct(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new ProductNotFoundException(id);
        }
        return convertToDTO(product);
    }

    // Fallback 方法
    public ProductDTO getProductFallback(Long id, Throwable throwable) {
        return ProductDTO.builder()
            .id(id)
            .name("Fallback Product")
            .price(BigDecimal.ZERO)
            .remark("Service unavailable: " + throwable.getMessage())
            .build();
    }

    // BlockHandler 方法
    public ProductDTO getProductBlockHandler(Long id, BlockException e) {
        throw new FlowException("Request blocked: " + e.getMessage());
    }
}
```

**单元测试**：

```java
@SpringBootTest
class ProductServiceSentinelTest {

    @MockBean
    private ProductMapper productMapper;

    @Autowired
    private ProductService productService;

    @Test
    @DisplayName("正常调用应返回商品信息")
    void testNormalCall() {
        Product product = Product.builder()
            .id(1L)
            .name("iPhone 15")
            .price(BigDecimal.valueOf(8999))
            .stock(100)
            .build();

        when(productMapper.selectById(1L)).thenReturn(product);

        ProductDTO result = productService.getProduct(1L);

        assertThat(result.getName()).isEqualTo("iPhone 15");
        assertThat(result.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(8999));
    }

    @Test
    @DisplayName("商品不存在时应调用 fallback")
    void testFallback() {
        when(productMapper.selectById(999L)).thenReturn(null);

        ProductDTO result = productService.getProduct(999L);

        assertThat(result.getName()).isEqualTo("Fallback Product");
        assertThat(result.getPrice()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getRemark()).contains("ProductNotFoundException");
    }
}
```

### 23.4 集成测试：配置 Sentinel 规则

**测试配置**：

```yaml
# application-integration-test.yml
spring:
  cloud:
    sentinel:
      enabled: true
      transport:
        port: 8719
      datasource:
        ds:
          file:
            file: classpath: sentinel-rules.json
            rule-type: flow
```

**Sentinel 规则配置**：

```json
[
  {
    "resource": "getProduct",
    "limitApp": "default",
    "grade": 1,
    "count": 10,
    "strategy": 0,
    "controlBehavior": 0,
    "clusterMode": false
  }
]
```

**集成测试**：

```java
@SpringBootTest
@ActiveProfiles("integration-test")
class ProductServiceSentinelIntegrationTest {

    @Autowired
    private ProductService productService;

    @Test
    @DisplayName("超过限流阈值应被拒绝")
    void testFlowControl() {
        int totalRequests = 100;
        AtomicInteger blockedCount = new AtomicInteger(0);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < totalRequests; i++) {
            try {
                productService.getProduct(1L);
                successCount.incrementAndGet();
            } catch (BlockException e) {
                blockedCount.incrementAndGet();
            }
        }

        assertThat(successCount.get()).isLessThan(totalRequests);
        assertThat(blockedCount.get()).isGreaterThan(0);
    }
}
```

### 23.5 熔断降级测试

```java
@TestConfiguration
public class SentinelDegradeConfig {

    @Bean
    public InitFunc sentinelDegradeInit() {
        return chain -> {
            DegradeRuleManager.loadRules(List.of(
                new DegradeRule("getProduct")
                    .setGrade(CircuitBreakerStrategy.ERROR_RATE.getType())
                    .setCount(0.5)
                    .setMinRequestAmount(5)
                    .setStatIntervalMs(10000)
                    .setRecoveryTimeoutMs(30000)
            ));
        };
    }
}

@SpringBootTest
@Import(SentinelDegradeConfig.class)
class SentinelCircuitBreakerTest {

    @MockBean
    private ProductMapper productMapper;

    @Autowired
    private ProductService productService;

    @Test
    @DisplayName("异常比例超过阈值应触发熔断")
    void testCircuitBreakerOpens() {
        when(productMapper.selectById(any()))
            .thenThrow(new RuntimeException("Database error"));

        AtomicInteger fallbackCount = new AtomicInteger(0);

        for (int i = 0; i < 10; i++) {
            try {
                ProductDTO result = productService.getProduct(1L);
                if (result.getName().equals("Fallback Product")) {
                    fallbackCount.incrementAndGet();
                }
            } catch (BlockException e) { }
        }

        assertThat(fallbackCount.get()).isGreaterThan(0);
    }
}
```

### 23.6 Sentinel + Feign 熔断测试

```java
@FeignClient(name = "product-service",
    fallback = ProductFeignClientFallback.class)
public interface ProductFeignClient {

    @GetMapping("/api/products/{id}")
    ProductDTO getProduct(@PathVariable("id") Long id);
}

@SpringBootTest
@AutoConfigureMockMvc
class FeignSentinelTest {

    @MockBean
    private ProductFeignClient productFeignClient;

    @Test
    @DisplayName("Feign 调用失败应触发降级")
    void testFeignFallback() {
        when(productFeignClient.getProduct(1L))
            .thenThrow(new FeignException.InternalServerError("Service unavailable"));

        ProductDTO result = productFeignClient.getProduct(1L);

        assertThat(result.getName()).isEqualTo("Fallback Product");
    }
}
```

### 23.7 Sentinel 测试常用技巧

#### 清理 Sentinel 规则

```java
@AfterEach
void clearSentinelRules() {
    FlowRuleManager.loadRules(Collections.emptyList());
    DegradeRuleManager.loadRules(Collections.emptyList());
}
```

#### 手动触发熔断

```java
@Test
void testManualCircuitBreaker() {
    CircuitBreaker breaker = circuitBreakerRegistry.circuitBreaker("test");
    breaker.open();

    assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
}
```

### 23.8 Sentinel 测试策略对比

| 策略 | 适用场景 | 优点 | 缺点 |
|------|---------|------|------|
| **@MockBean** | 单元测试 | 简单、快速 | 不测试真实熔断逻辑 |
| **规则文件配置** | 集成测试 | 接近生产配置 | 需要启动真实环境 |
| **MockWebServer** | 下游服务模拟 | 真实 HTTP 交互 | 配置复杂 |

---

## 二十五、Feign 客户端测试

在微服务架构中，服务间通过 Feign 客户端调用。测试 Feign 客户端需要拦截请求或使用 Mock 服务器。

### 25.1 Maven 依赖

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
```

### 25.2 定义 Feign 客户端

```java
@FeignClient(name = "product-service", url = "${product.service.url}")
public interface ProductFeignClient {

    @GetMapping("/api/products/{id}")
    ProductDTO getProduct(@PathVariable("id") Long id);

    @PostMapping("/api/products")
    ProductDTO createProduct(@RequestBody ProductRequest request);

    @GetMapping("/api/products")
    List<ProductDTO> listProducts(@RequestParam("category") String category);
}
```

### 25.3 使用 @MockBean 测试

```java
@SpringBootTest
@AutoConfigureMockMvc
class ProductFeignClientTest {

    @MockBean
    private ProductFeignClient productFeignClient;

    @Autowired
    private OrderService orderService;

    @Test
    void testCreateOrderWithFeignCall() {
        // Mock Feign 客户端返回
        ProductDTO mockProduct = ProductDTO.builder()
            .id(1L)
            .name("iPhone 15")
            .price(BigDecimal.valueOf(8999))
            .stock(100)
            .build();

        when(productFeignClient.getProduct(1L)).thenReturn(mockProduct);

        // 测试使用 Feign 客户端的服务
        Order order = orderService.createOrderWithProduct(1L, 2);

        assertThat(order.getProductName()).isEqualTo("iPhone 15");
        assertThat(order.getTotalAmount())
            .isEqualByComparingTo(BigDecimal.valueOf(17998));

        verify(productFeignClient, times(1)).getProduct(1L);
    }

    @Test
    void testFeignClientException() {
        when(productFeignClient.getProduct(999L))
            .thenThrow(new FeignException.NotFound("Product not found"));

        assertThatThrownBy(() -> orderService.createOrderWithProduct(999L, 1))
            .isInstanceOf(ProductNotFoundException.class);
    }
}
```

### 23.4 使用 MockWebServer（真实 HTTP 请求）

```java
@SpringBootTest
class ProductFeignClientMockServerTest {

    @Rule
    public MockWebServer mockWebServer = new MockWebServer();

    private ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void testWithMockWebServer() throws Exception {
        // 启动 Mock 服务器并设置预期响应
        mockWebServer.enqueue(new MockResponse()
            .setResponseCode(200)
            .setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON)
            .setBody(objectMapper.writeValueAsString(
                ProductDTO.builder()
                    .id(1L)
                    .name("Mock Product")
                    .price(BigDecimal.valueOf(99.99))
                    .build()
            ))
        );

        // 动态获取 Mock 服务器 URL
        String baseUrl = mockWebServer.url("/").toString();

        // 测试
        ProductFeignClient client = Feign.builder()
            .client(new OkHttpClient())
            .target(ProductFeignClient.class, baseUrl);

        ProductDTO product = client.getProduct(1L);

        assertThat(product.getName()).isEqualTo("Mock Product");

        // 验证请求
        RecordedRequest request = mockWebServer.takeRequest();
        assertThat(request.getPath()).isEqualTo("/api/products/1");
    }
}
```

### 23.5 Feign 降级测试

```java
// 定义降级类
@Component
public class ProductFeignClientFallback implements ProductFeignClient {

    @Override
    public ProductDTO getProduct(Long id) {
        return ProductDTO.builder()
            .id(id)
            .name("Fallback Product")
            .price(BigDecimal.ZERO)
            .build();
    }

    @Override
    public ProductDTO createProduct(ProductRequest request) {
        return null;
    }

    @Override
    public List<ProductDTO> listProducts(String category) {
        return Collections.emptyList();
    }
}

@SpringBootTest
class ProductFeignClientFallbackTest {

    @Autowired
    private ProductFeignClient productFeignClient;

    @MockBean
    private ProductFeignClientFallback productFeignClientFallback;

    @Test
    void testFallback() {
        // 模拟 Feign 调用失败，触发降级
        when(productFeignClient.getProduct(1L))
            .thenThrow(new RuntimeException("Connection failed"));

        ProductDTO result = productFeignClient.getProduct(1L);

        // 验证降级逻辑被调用
        verify(productFeignClientFallback, times(1)).getProduct(1L);
        assertThat(result.getName()).isEqualTo("Fallback Product");
    }
}
```

---

## 二十六、WebTestClient 响应式测试

WebTestClient 是 Spring WebFlux 提供的响应式 Web 测试客户端，也可以用于测试 Spring MVC。

### 26.1 Maven 依赖

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- Spring MVC 测试也可以使用 WebTestClient -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
</dependency>
```

### 26.2 Spring MVC WebTestClient 测试

```java
@SpringBootTest
@AutoConfigureWebTestClient
class UserControllerWebTestClientTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private UserService userService;

    @Test
    void testGetUser() {
        User user = User.builder()
            .id(1L)
            .name("Alice")
            .email("alice@example.com")
            .build();

        when(userService.getUserById(1L)).thenReturn(user);

        webTestClient.get().uri("/api/users/1")
            .exchange()
            .expectStatus().isOk()
            .expectBody(User.class)
            .value(u -> {
                assertThat(u.getName()).isEqualTo("Alice");
                assertThat(u.getEmail()).isEqualTo("alice@example.com");
            });
    }

    @Test
    void testCreateUser() {
        when(userService.createUser(any())).thenReturn(1L);

        webTestClient.post().uri("/api/users")
            .bodyValue(UserRequest.builder()
                .name("Bob")
                .email("bob@example.com")
                .build())
            .exchange()
            .expectStatus().isCreated()
            .expectHeader().exists(HttpHeaders.LOCATION);
    }

    @Test
    void testValidationError() {
        webTestClient.post().uri("/api/users")
            .bodyValue(UserRequest.builder()
                .name("")  // 无效名称
                .email("invalid-email")  // 无效邮箱
                .build())
            .exchange()
            .expectStatus().isBadRequest()
            .expectBody()
            .jsonPath("$.errors").exists();
    }
}
```

### 24.3 WebFlux 响应式测试

```java
@SpringBootTest
@AutoConfigureWebFlux
class ReactiveUserControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private ReactiveUserService userService;

    @Test
    void testGetUserReactive() {
        Mono<User> userMono = Mono.just(User.builder()
            .id(1L)
            .name("Alice")
            .email("alice@example.com")
            .build());

        when(userService.getUserById(1L)).thenReturn(userMono);

        webTestClient.get().uri("/api/users/{id}", 1)
            .exchange()
            .expectStatus().isOk()
            .expectBody(User.class)
            .value(user -> assertThat(user.getName()).isEqualTo("Alice"));
    }

    @Test
    void testListUsersReactive() {
        Flux<User> userFlux = Flux.just(
            User.builder().id(1L).name("Alice").build(),
            User.builder().id(2L).name("Bob").build()
        );

        when(userService.listUsers()).thenReturn(userFlux);

        webTestClient.get().uri("/api/users")
            .exchange()
            .expectStatus().isOk()
            .expectBodyList(User.class)
            .hasSize(2);
    }
}
```

### 24.4 WebTestClient 常用方法

```java
// HTTP 方法
webTestClient.get().uri("/api/users")
webTestClient.post().uri("/api/users")
webTestClient.put().uri("/api/users/{id}", 1)
webTestClient.delete().uri("/api/users/{id}", 1)

// 断言方法
.expectStatus().isOk()
.expectStatus().isCreated()
.expectStatus().isBadRequest()
.expectStatus().isNotFound()
.expectHeader().exists(HttpHeaders.LOCATION)
.expectHeader().value(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON)
.expectBody(User.class)
.expectBodyList(User.class)
.expectBody().isEmpty()
.jsonPath("$.name").isEqualTo("Alice")

// 体操作
.contentType(MediaType.APPLICATION_JSON)
.bodyValue(request)
.accept(MediaType.APPLICATION_JSON)
```

---

## 二十七、@Sql 脚本测试

Spring Test 支持通过 `@Sql` 注解在测试方法执行前后运行 SQL 脚本，方便测试数据准备和清理。

### 27.1 基本用法

```java
@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerSqlTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @Sql(statements = {
        "INSERT INTO product (id, name, price, stock) VALUES (1, 'iPhone', 8999, 100)",
        "INSERT INTO product (id, name, price, stock) VALUES (2, 'MacBook', 14999, 50)"
    })
    void testGetProduct() throws Exception {
        mockMvc.perform(get("/api/products/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("iPhone"));
    }

    @Test
    @Sql(statements = {
        "INSERT INTO product (id, name, price, stock) VALUES (3, 'iPad', 5999, 200)"
    })
    @Sql(statements = "DELETE FROM product WHERE id = 3", executionPhase = AFTER_TEST_METHOD)
    void testCreateOrder() throws Exception {
        // 测试后自动清理
    }
}
```

### 27.2 使用外部 SQL 文件

```java
@SpringBootTest
@Sql("/sql/test-data.sql")  // src/test/resources/sql/test-data.sql
class ProductMapperSqlTest {

    @Autowired
    private ProductMapper productMapper;

    @Test
    void testSelectAll() {
        List<Product> products = productMapper.selectList(null);
        assertThat(products).hasSizeGreaterThan(0);
    }
}
```

```sql
-- src/test/resources/sql/test-data.sql
INSERT INTO product (id, name, price, stock, category, status) VALUES
(1, 'iPhone 15', 8999.00, 100, '手机', 1),
(2, 'MacBook Pro', 14999.00, 50, '电脑', 1),
(3, 'iPad Air', 5999.00, 200, '平板', 1);
```

### 25.3 @SqlConfig 配置

```java
@Test
@Sql(
    scripts = "/sql/test-data.sql",
    config = @SqlConfig(
        dataSource = "dataSource",           // 指定数据源
        transactionManager = "transactionManager",  // 指定事务管理器
        encoding = "utf-8",                   // 编码
        separator = ";",                      // SQL 分隔符
        commentPrefix = "--",                 // 注释前缀
        errorMode = ERROR_MODE.CONTINUE_ON_ERROR  // 错误模式
    )
)
void testWithSqlConfig() {
    // 测试
}
```

### 25.4 多个脚本和执行阶段

```java
@Test
@SqlGroup({
    @Sql(
        scripts = "/sql/schema.sql",
        executionPhase = BEFORE_TEST_METHOD
    ),
    @Sql(
        scripts = "/sql/test-data.sql",
        executionPhase = BEFORE_TEST_METHOD
    ),
    @Sql(
        scripts = "/sql/cleanup.sql",
        executionPhase = AFTER_TEST_METHOD
    )
})
void testOrderFlow() {
    // 测试订单流程
}
```

### 25.5 与 @Transactional 结合

```java
@SpringBootTest
@Transactional  // 测试结束后自动回滚
@Sql("/sql/test-data.sql")
class OrderServiceTransactionTest {

    @Autowired
    private OrderService orderService;

    @Test
    void testOrderCreation() {
        // 创建订单 - 测试结束后自动回滚
        Order order = orderService.createOrder(createRequest());

        assertThat(order.getId()).isNotNull();
        assertThat(order.getOrderNo()).isNotEmpty();
    }

    // 即使没有 @Sql 的清理，@Transactional 也会回滚数据
}
```

---

## 二十八、多数据源测试

在动态数据源场景下（如使用 `dynamic-datasource-spring-boot-starter`），测试需要配置多个数据源并确保数据隔离。

### 28.1 多数据源配置

使用 H2 内存数据库配置多个独立的数据源：

```yaml
# application-test.yml
spring:
  datasource:
    dynamic:
      primary: master
      strict: false
      datasource:
        master:
          driver-class-name: org.h2.Driver
          url: jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL
          username: sa
          password:
        slave:
          driver-class-name: org.h2.Driver
          url: jdbc:h2:mem:slavedb;DB_CLOSE_DELAY=-1;MODE=MySQL
          username: sa
          password:
```

**关键配置说明**：
- `DB_CLOSE_DELAY=-1`：确保所有连接共享同一个内存数据库实例（详见二十九节）
- `MODE=MySQL`：H2 兼容 MySQL 语法
- 每个数据源使用**不同的数据库名称**（`testdb` vs `slavedb`），确保数据隔离

### 28.2 SQL 脚本目录结构

推荐按数据源名称组织 SQL 脚本：

```
src/test/resources/
├── sql/
│   ├── master/
│   │   ├── schema.sql    -- 主库表结构（DROP + CREATE）
│   │   └── data.sql      -- 主库测试数据
│   └── slave/
│       ├── schema.sql    -- 从库表结构
│       └── data.sql      -- 从库测试数据
```

### 28.3 自动初始化配置类

实现 `InitializingBean`，在 Spring 容器启动后自动初始化所有数据源：

```java
@Component
public class MultiDataSourceTestInitializer implements InitializingBean {

    private final DataSource dataSource;
    private final PathMatchingResourcePatternResolver resolver = 
        new PathMatchingResourcePatternResolver();
    private boolean initialized = false;

    public MultiDataSourceTestInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void afterPropertiesSet() {
        initAll();
    }

    /**
     * 初始化所有数据源（只执行一次）
     */
    public void initAll() {
        if (initialized) {
            return;
        }

        if (dataSource instanceof DynamicRoutingDataSource) {
            DynamicRoutingDataSource dynamicDataSource = 
                (DynamicRoutingDataSource) dataSource;
            dynamicDataSource.getDataSources()
                .forEach((dsName, ds) -> initDataSource(dsName, ds));
            initialized = true;
        }
    }

    /**
     * 重新初始化（用于测试隔离）
     */
    public void reinitialize() {
        initialized = false;
        initAll();
    }

    private void initDataSource(String dsName, DataSource ds) {
        try (Connection conn = ds.getConnection()) {
            String baseLocation = "classpath:sql/" + dsName + "/";

            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.setContinueOnError(true);
            populator.setIgnoreFailedDrops(true);

            // 自动加载 schema.sql 和 data.sql
            try {
                var schemaResources = resolver.getResources(baseLocation + "schema.sql");
                if (schemaResources.length > 0) {
                    populator.addScripts(schemaResources);
                }
            } catch (Exception ignored) {}

            try {
                var dataResources = resolver.getResources(baseLocation + "data.sql");
                if (dataResources.length > 0) {
                    populator.addScripts(dataResources);
                }
            } catch (Exception ignored) {}

            populator.populate(conn);
        } catch (SQLException e) {
            throw new RuntimeException("初始化数据源 " + dsName + " 失败", e);
        }
    }
}
```

### 28.4 测试类使用

```java
@SpringBootTest
@ActiveProfiles("test")
class MultiDataSourceMapperTest {

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private MultiDataSourceTestInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        dataInitializer.reinitialize(); // 每个测试前重新初始化，确保隔离
    }

    @Test
    @DisplayName("多数据源数据隔离测试")
    void testMultiDataSourceIsolation() {
        // 验证主库数据
        DynamicDataSourceContextHolder.push("master");
        List<Product> masterProducts;
        try {
            masterProducts = productMapper.selectList(null);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
        assertThat(masterProducts).hasSize(4);

        // 验证从库数据
        DynamicDataSourceContextHolder.push("slave");
        List<Product> slaveProducts;
        try {
            slaveProducts = productMapper.selectList(null);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
        assertThat(slaveProducts).hasSize(2);
    }
}
```

### 28.5 执行特定 SQL 脚本

扩展初始化器，支持执行自定义脚本：

```java
/**
 * 在指定数据源上执行 SQL 脚本
 */
public void executeSqlScript(String dsName, String scriptPath) {
    log.info("在数据源 [{}] 上执行脚本: {}", dsName, scriptPath);

    DynamicDataSourceContextHolder.push(dsName);
    try {
        DataSource ds = ((DynamicRoutingDataSource) dataSource).getDataSource(dsName);

        if (ds == null) {
            throw new RuntimeException("未找到数据源: " + dsName);
        }

        try (Connection conn = ds.getConnection()) {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.setContinueOnError(true);
            populator.setIgnoreFailedDrops(true);

            var resources = resolver.getResources(scriptPath);
            if (resources.length == 0) {
                throw new RuntimeException("未找到脚本文件: " + scriptPath);
            }

            populator.addScripts(resources);
            populator.populate(conn);
            log.info("脚本执行完成: {}", scriptPath);
        }
    } catch (Exception e) {
        throw new RuntimeException("执行脚本失败: " + scriptPath, e);
    } finally {
        DynamicDataSourceContextHolder.poll();
    }
}

/**
 * 在指定数据源上执行多个 SQL 脚本
 */
public void executeSqlScripts(String dsName, String... scriptPaths) {
    for (String scriptPath : scriptPaths) {
        executeSqlScript(dsName, scriptPath);
    }
}

/**
 * 在所有数据源上执行指定脚本
 */
public void executeSqlScriptOnAllDataSources(String scriptPath) {
    if (dataSource instanceof DynamicRoutingDataSource) {
        DynamicRoutingDataSource dynamicDataSource = (DynamicRoutingDataSource) dataSource;
        dynamicDataSource.getDataSources().keySet().forEach(dsName -> {
            String resolvedPath = scriptPath.replace("{dsName}", dsName);
            executeSqlScript(dsName, resolvedPath);
        });
    }
}

/**
 * 执行任意 SQL 语句
 */
public void executeSql(String dsName, String sql) {
    log.info("在数据源 [{}] 上执行 SQL: {}", dsName, sql);

    DynamicDataSourceContextHolder.push(dsName);
    try {
        DataSource ds = ((DynamicRoutingDataSource) dataSource).getDataSource(dsName);

        if (ds == null) {
            throw new RuntimeException("未找到数据源: " + dsName);
        }

        try (Connection conn = ds.getConnection()) {
            try (var stmt = conn.createStatement()) {
                stmt.execute(sql);
            }
            log.info("SQL 执行完成");
        }
    } catch (SQLException e) {
        throw new RuntimeException("执行 SQL 失败: " + sql, e);
    } finally {
        DynamicDataSourceContextHolder.poll();
    }
}
```

使用示例：

```java
@Test
void testExecuteSpecificScript() {
    // 执行单个自定义脚本
    dataInitializer.executeSqlScript("master", "classpath:sql/test_data.sql");
    
    // 执行多个脚本
    dataInitializer.executeSqlScripts("master", 
        "classpath:sql/master/schema.sql",
        "classpath:sql/master/data.sql"
    );
    
    // 在所有数据源上执行（自动替换 {dsName}）
    dataInitializer.executeSqlScriptOnAllDataSources("classpath:sql/{dsName}/clean.sql");
    
    // 执行单行 SQL
    dataInitializer.executeSql("master", "TRUNCATE TABLE product");
}
```

### 28.6 初始化时机对比

| 方式 | 执行时机 | 数据共享 | 测试隔离 |
|------|----------|----------|----------|
| `InitializingBean.afterPropertiesSet()` | 容器启动时一次 | 所有测试共享 | 较差 |
| `@BeforeEach + reinitialize()` | 每个测试方法前 | 独立数据 | **优秀** |

**推荐使用 `@BeforeEach + reinitialize()`**，确保测试方法之间完全隔离。

### 28.7 测试特定数据源的事务

```java
@Test
void testTransactionOnSpecificDataSource() {
    DynamicDataSourceContextHolder.push("master");
    try {
        Product product = Product.builder()
            .name("Test Product")
            .price(BigDecimal.valueOf(999))
            .build();
        productMapper.insert(product);
        
        // 验证插入成功
        List<Product> products = productMapper.selectList(null);
        assertThat(products).hasSize(5); // 4 条初始 + 1 条新插入
    } finally {
        DynamicDataSourceContextHolder.poll();
    }
}
```

## 二十九、Allure 测试报告

Allure 是一款轻量级、美观的测试报告框架，支持 JUnit 5。

### 29.1 Maven 依赖和配置

```xml
<plugin>
    <groupId>io.qameta.allure</groupId>
    <artifactId>allure-maven</artifactId>
    <version>2.12.0</version>
</plugin>

<dependency>
    <groupId>io.qameta.allure</groupId>
    <artifactId>allure-junit5</artifactId>
    <version>2.12.0</version>
    <scope>test</scope>
</dependency>
```

### 29.2 基础使用

```java
import io.qameta.allure.*;

@Feature("用户管理")
class UserServiceAllureTest {

    @Test
    @Story("创建用户")
    @Severity(SeverityLevel.CRITICAL)
    @Description("验证用户创建功能正常工作")
    void testCreateUser() {
        // 测试代码
    }

    @Test
    @Story("创建用户")
    @Severity(SeverityLevel.NORMAL)
    @Link(name = "需求文档", url = "https://wiki.example.com/requirement/123")
    void testCreateUserWithDuplicateEmail() {
        // 测试代码
    }
}
```

### 29.3 附件和步骤

```java
import io.qameta.allureAttachment;
import io.qameta.allureStep;

@Step("验证用户 {0} 是否存在")
void verifyUserExists(String username) {
    // 步骤实现
}

@Attachment(value = "响应内容", type = "text/json")
String saveResponse(String response) {
    return response;
}

@Test
void testWithStepsAndAttachments() {
    // 添加步骤
    step("准备测试数据");
    User user = prepareUser();

    step("执行创建操作");
    Long id = userService.createUser(user);

    step("验证返回结果");
    assertThat(id).isNotNull();

    // 添加附件
    saveResponse(objectMapper.writeValueAsString(user));
}
```

### 29.4 生成报告

```bash
# 运行测试
mvn test

# 生成报告
mvn allure:serve

# 或者只生成报告文件
mvn allure:report

# 报告输出到 target/site/allure-maven-plugin
```

### 29.5 Allure 常用注解

| 注解 | 说明 |
|------|------|
| `@Feature` | 功能模块 |
| `@Story` | 用户故事 |
| `@Severity` | 严重级别（BLOCKER, CRITICAL, NORMAL, MINOR, TRIVIAL）|
| `@Step` | 测试步骤 |
| `@Attachment` | 附件（截图、日志等）|
| `@Link` | 关联链接 |
| `@Issue` | 关联缺陷 |
| `@TmsLink` | 关联测试用例 |

### 29.6 Allure vs 默认 JUnit 报告

| 特性 | Allure | JUnit 默认 |
|------|--------|-----------|
| 报告美观度 | ⭐⭐⭐⭐⭐ | ⭐⭐ |
| 步骤记录 | ✅ | ❌ |
| 附件支持 | ✅ | ❌ |
| 历史趋势 | ✅ | ❌ |
| 缺陷关联 | ✅ | ❌ |
| 配置复杂度 | 中等 | 简单 |

---

## 三十、H2 内存数据库使用指南

H2 是一款轻量级的 Java 内存数据库，非常适合单元测试使用。理解 H2 的连接机制对于编写可靠的测试至关重要。

### 30.1 H2 内存数据库的连接问题

**核心问题**：H2 内存数据库默认是**按连接隔离**的，每个新连接可能创建新的数据库实例。

```
场景：使用 jdbc:h2:mem:testdb（没有 DB_CLOSE_DELAY=-1）

连接 1 (初始化脚本执行)          连接 2 (MyBatis 查询)           连接 3 (测试验证)
     │                              │                              │
     ▼                              ▼                              ▼
┌─────────┐                    ┌─────────┐                    ┌─────────┐
│ testdb  │                    │ testdb  │                    │ testdb  │
│ (数据A) │                    │ (空！)  │                    │ (空！)  │
└─────────┘                    └─────────┘                    └─────────┘
   创建并初始化                 新连接，创建了                  新连接，又创建了
   了自己的数据                  一个新的空数据库                另一个新的空数据库
```

**结果**：初始化脚本执行了，数据也插入了，但后续的查询连接访问的是另一个空数据库！

### 30.2 解决方案：DB_CLOSE_DELAY=-1

添加 `DB_CLOSE_DELAY=-1` 参数，让所有连接共享同一个数据库实例：

```yaml
url: jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL
```

| 参数 | 作用 |
|------|------|
| `DB_CLOSE_DELAY=-1` | 最后一个连接关闭后，数据库不关闭，数据保留 |
| `MODE=MySQL` | H2 兼容 MySQL 语法 |

```
场景：使用 jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1

连接 1 (初始化脚本执行) ──────────────────────► 连接 2 (MyBatis 查询) ──────────────────────► 连接 3 (测试验证)
     │                                              │                                              │
     ▼                                              ▼                                              ▼
┌─────────┐                                   ┌─────────┐                                   ┌─────────┐
│ testdb  │ ◄─────────────────────────────────│ testdb  │ ◄───────────────────────────────────│ testdb  │
│ (数据A) │            共享同一数据库           │ (数据A) │            共享同一数据库            │ (数据A) │
└─────────┘                                   └─────────┘                                   └─────────┘
   创建并初始化                                   共享数据                                      共享数据
```

**所有连接现在共享同一个数据库实例**，数据在所有连接间一致。

### 30.3 H2 常用连接模式

| 模式 | URL 格式 | 特点 | 适用场景 |
|------|----------|------|----------|
| **内存模式** | `jdbc:h2:mem:testdb` | 数据库在内存中，默认连接关闭后数据丢失 | 单连接测试 |
| **内存模式（持久）** | `jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1` | 数据库在内存中，连接关闭后数据保留 | **多连接测试（推荐）** |
| **文件模式** | `jdbc:h2:file:/data/testdb` | 数据库存储在文件中 | 需要持久化的测试 |
| **TCP 模式** | `jdbc:h2:tcp://localhost/~/testdb` | 通过 TCP 连接，可远程访问 | 多进程测试 |

### 30.4 H2 兼容模式

H2 支持多种数据库兼容模式，模拟不同数据库的语法：

```yaml
# MySQL 兼容模式
url: jdbc:h2:mem:testdb;MODE=MySQL

# PostgreSQL 兼容模式
url: jdbc:h2:mem:testdb;MODE=PostgreSQL

# Oracle 兼容模式
url: jdbc:h2:mem:testdb;MODE=Oracle

# SQL Server 兼容模式
url: jdbc:h2:mem:testdb;MODE=SqlServer
```

**常用兼容模式对比**：

| 兼容模式 | 支持的特性 | 注意事项 |
|----------|-----------|----------|
| MySQL | AUTO_INCREMENT、LIMIT、ON DUPLICATE KEY UPDATE | 部分 MySQL 8.0 特性不支持 |
| PostgreSQL | SERIAL、LIMIT/OFFSET、RETURNING | 不支持 PostgreSQL 特有的数组类型 |
| Oracle | SEQUENCE、DUAL 表、NVL 函数 | 不支持 PL/SQL |
| SQL Server | IDENTITY、TOP、GETDATE() | 不支持 T-SQL |

### 30.5 H2 初始化脚本

H2 支持在连接时自动执行初始化脚本：

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;INIT=RUNSCRIPT FROM 'classpath:db/schema.sql'
```

或者在 Spring Boot 配置中：

```yaml
spring:
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema.sql
      data-locations: classpath:db/data.sql
```

### 30.6 H2 控制台（调试用）

在测试环境中启用 H2 控制台，方便查看数据：

```yaml
spring:
  h2:
    console:
      enabled: true
      path: /h2-console
```

访问 `http://localhost:8080/h2-console`，使用以下连接信息：
- JDBC URL: `jdbc:h2:mem:testdb`
- User Name: `sa`
- Password: 空

### 30.7 H2 与 MySQL 语法差异

即使使用 `MODE=MySQL`，H2 与真实 MySQL 仍有一些差异：

| 特性 | MySQL | H2 | 解决方案 |
|------|-------|-----|----------|
| 自增主键 | `AUTO_INCREMENT` | `AUTO_INCREMENT` 或 `IDENTITY` | 使用 `AUTO_INCREMENT` |
| 时间类型 | `DATETIME`、`TIMESTAMP` | `TIMESTAMP` | 使用 `TIMESTAMP` |
| 文本类型 | `TEXT`、`LONGTEXT` | `CLOB` 或 `TEXT` | 使用 `TEXT` |
| 布尔类型 | `TINYINT(1)` | `BOOLEAN` | 使用 `TINYINT` |
| 索引命名 | 可重复 | 必须唯一 | 使用 `DROP TABLE IF EXISTS` 先删除表 |

### 30.8 最佳实践

1. **始终使用 `DB_CLOSE_DELAY=-1`**：确保多连接测试数据共享
2. **使用 `DROP TABLE IF EXISTS`**：避免重复创建表和索引冲突
3. **使用兼容模式**：`MODE=MySQL` 模拟生产环境数据库
4. **分离 schema 和 data 脚本**：便于维护和复用
5. **不同数据源使用不同数据库名称**：确保多数据源数据隔离

```yaml
# 推荐配置
spring:
  datasource:
    dynamic:
      datasource:
        master:
          url: jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL
        slave:
          url: jdbc:h2:mem:slavedb;DB_CLOSE_DELAY=-1;MODE=MySQL
```

