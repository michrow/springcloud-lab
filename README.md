# springcloud-lab

微服务开发示例项目

## 项目结构

```
springcloud-lab/
├── gateway/          # 网关服务
└── provider/         # 服务提供者
    ├── controller/    # 控制器层
    ├── service/      # 业务逻辑层
    ├── mapper/       # 数据访问层
    ├── entity/       # 实体类
    └── dto/          # 数据传输对象
```

## 模块说明

### Gateway Service
网关服务模块

### Provider Service
服务提供者，包含商品、订单等业务功能

## 运行测试

```bash
mvn test
```

## 技术栈

- Spring Cloud
- MyBatis-Plus
- Dynamic Datasource (多数据源)
- H2 Database (测试用)
- JUnit 5