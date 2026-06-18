# ACME 最小会计引擎

这个模块是自定义最小会计引擎的占位模块，用于后续逐步实现独立的记账能力。

## 当前范围

- Gradle 模块骨架
- Spring Boot 自动配置入口
- 占位服务 Bean
- 为后续新表预留命名规范
- 开发用借贷速查表
- 最小账户、凭证、分录功能

## 表名前缀约定

- `acme_acc_`

后续在这个模块里新增的数据库表，统一使用 `acme_acc_` 前缀，用来和 Apache Fineract 原有会计相关表明确区分。

## 文档

- `docs/程序员版借贷速查表.md`
- `docs/最小会计引擎数据库设计图.md`
- `docs/最小会计引擎测试案例.md`

## 当前接口

- `POST /acme/accounting/accounts`
- `GET /acme/accounting/accounts`
- `GET /acme/accounting/accounts/{accountId}`
- `GET /acme/accounting/accounts/{accountId}/balance`
- `GET /acme/accounting/accounts/{accountId}/ledger`
- `POST /acme/accounting/journal-entries`
- `GET /acme/accounting/journal-entries`
- `GET /acme/accounting/journal-entries/{entryId}`
