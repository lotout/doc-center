# AI 协作记录与人工校验痕迹

> 对应评分表「五、AI 合理应用与代码优化 / 过程痕迹」。
> 本文件记录每个阶段 AI 做了什么、人做了什么判断、以及**哪些结论是靠实测推翻了 AI 初版实现**。
> 版本历史可直接用 `git log --oneline --graph` 复核，每个模块一次提交。

## 0. 使用边界（先定规矩）

| 类别 | 交给 AI | 人工完成 |
|---|---|---|
| 样板代码 | 实体 getter/setter、Mapper 接口、DTO、JSP 骨架、CSS 变量 | 字段语义与约束的最终确认 |
| 重复改造 | 字段改名、方法签名批量化、注释补写 | 判断哪些调用点必须一起改 |
| 文档 | 需求/接口/报告初稿 | 事实核对（分数、接口路径、状态码） |
| 决策 | — | 数据模型、权限模型、可见性边界、验收标准 |
| 排错 | 提出假设与排查脚本 | 在真实环境复现、定位、确认修复 |

一条硬规则：**AI 给的结论必须能落到可复现的验证上**（curl 返回码 + 数据库查询结果），否则不算完成。

## 1. 阶段记录

### 阶段一：需求与计划（人工主导）

- 人工读《CMS 实施方案》，确定模块划分 M1–M8、分支与标签策略、验收清单；
- AI 协助把方案转成任务清单，人工删掉超出范围的内容（评论、静态化生成）。

**人工判断**：坚持不引入 Spring Boot 与前端框架，理由是要覆盖 SSM 原始配置；这一点在后续 6.2 的拦截器坑里被证明有价值（Boot 会隐藏该问题）。

### 阶段二：MyBatis-Plus 接入（AI 生成 + 人工排错）

- AI 完成 `pom.xml` 依赖、`MybatisSqlSessionFactoryBean` 配置、实体注解、`BaseMapper` 改造；
- **首次启动失败**：`NoClassDefFoundError: org/mybatis/logging/LoggerFactory`。
  人工定位到 `mybatis-plus` 把 `mybatis-spring` 标为 optional，Maven 不传递；补显式依赖后恢复。
- 同时把工厂类从 `SqlSessionFactoryBean` 换成 `MybatisSqlSessionFactoryBean`，避免后续 `Invalid bound statement`。

**痕迹**：提交 `feat(mp)`；`pom.xml` 注释里保留了「为什么必须显式声明 mybatis-spring」。

### 阶段三：数据库切换与安全加固

- AI 生成 `cms-schema.sql`（跨库搬表 + 扩字段 + 新表）、`cms-data.sql`；
- 人工决定「逻辑删除与业务状态分离」，并把 `@TableLogic` 只打在 `deleted` 上；
- XSS 净化器第一版有 bug：`href="javascript:alert(3)"` 被替换成 `href="#"alert(3)">`，HTML 直接坏掉。
  人工改写为「整个属性名=值一起替换」，并补单测 `HtmlSanitizerTest.javascriptUrlIsReplacedWhole` 固化。

**痕迹**：提交 `refactor(db)`、`fix(security)`；`src/test` 下 9 个用例，`mvn test` 全绿。

### 阶段四：后台功能（AI 生成，人工验边界）

- AI 生成登录/栏目/文章/附件/日志/改密六个后台模块；
- 人工补充三条硬规则：数据权限在 Service 强制、发布态写入发布时间、下载权限按「管理员或本人」判定；
- 实测中发现**读者登录后访问后台的响应**与方案预期不一致（302 而非 403），人工改为「允许登录但拦截后台访问」，得到可区分的两种状态。

### 阶段五：前台门户

- AI 生成首页/栏目页/详情页/搜索；
- 人工收敛可见性：所有前台取数必须经过 `portalQuery`，任何页面不得自拼 `status = 2`；
- 实测：`/detail/6`（已下架）与 `/detail/7`（草稿）均 404，`/detail/1..3` 200，浏览量两次访问 +2。

### 阶段六：多轮真实缺陷修复（本阶段 AI 初版实现被实测推翻最多）

| # | 现象 | AI 初版原因 | 人工定位与修法 |
|---|---|---|---|
| 1 | 操作日志把越权操作记成成功 | 用 `@AfterReturning` 切面读 flash 提示 | 切面跑在 flash 合并之前，读到的永远是空；改 `HandlerInterceptor#postHandle` 记账 |
| 2 | 编辑能打开日志页与用户管理页 | 切点只写 `@annotation` | 类级注解不触发；切点补 `@within` |
| 3 | 发布后立刻访问前台偶发 404 | 直接 `new Date()` 写 `publish_time` | `DATETIME` 无小数位，毫秒四舍五入到下一秒；写入前抹掉毫秒 |
| 4 | 首页接口随栏目数变慢 | 按栏目循环 `selectPage` | N+1；改窗口函数一次取完 |
| 5 | 下载审计查不到数据 | 实体、切面、Mapper 都在 | 建表脚本漏 `download_log`，插入异常被切面吞掉；补表 + 补升级脚本 |
| 6 | 新增校验器后全站 500 | 新建 `validator` 包 | `component-scan` 逐包声明，漏扫描；补扫描并注释提醒 |
| 7 | 新增权限注解后编辑仍能进日志页（第二次） | — | 复测确认修复：editor 403 / admin 200 |

**人工判断的关键点**：第 1、2 条都属于「安全控制看起来生效、实际没生效」，比直接报错更危险，因此每次改权限相关代码都补一条 curl 断言。

### 阶段七：文档与交付

- AI 起草需求分析、接口文档、结题报告、本记录；
- 人工核对：接口路径与返回码逐个 curl 验证、评分表条目逐条对照、DDL 与实际库 `SHOW CREATE TABLE` 比对。

## 2. 可复核的痕迹

```bash
git log --oneline --graph --decorate   # 每模块一次提交，提交信息写明「为什么」
git tag -n1                            # v1.0 / v1.1 / v1.1.1 / v2.0
mvn test                               # 9 个单测：净化器 5 + 口令 4
```

代码中的注释统一解释**为什么**而不是**是什么**，例如：

- `PermissionAspect`：为什么权限判定放切面而不是拦截器路径清单；
- `OperationLogInterceptor`：为什么不用 `@AfterReturning`；
- `ArticleServiceImpl#publishNow`：为什么要把毫秒抹掉；
- `spring-mvc.xml`：为什么不能出现 `<mvc:annotation-driven/>`。

## 3. 自评：AI 用得对不对

| 评分点 | 自评 |
|---|---|
| AI 仅用于基础配置/通用片段/接口模板 | 是。样板与重复改造交给 AI，模型设计与安全边界人工定 |
| 逐行人工校验 | 是。关键类逐行读过，改动都跑过真实请求 |
| 复杂逻辑自主完成 | 是。RBAC 模型、审核流状态机、可见性出口、N+1 优化由人工定方案 |
| 排错自主完成 | 是。8 个缺陷均由实测发现，其中 4 个是 AI 初版逻辑漏洞 |
| 过程材料完整 | git 提交按模块拆分 + 本文件 + 各文档「已知限制」章节 |
