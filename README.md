# 基于 RAG 的毕业生档案管理与 AI 助手平台

面向高校毕业生、辅导员、学院审核人员和档案馆工作人员，覆盖档案材料上传、学院初审、档案馆终审与归档，以及调档申请、转递和签收。学生端还支持 AI 简历润色与 Word 导出。

智能问答由 Java 后端鉴权并调用 Python 检索服务。检索服务结合 BGE 中文向量和 BM25，对当前角色可访问的知识进行排序；Java 将检索结果与当前用户可访问的业务信息交给 DeepSeek，通过 SSE 将回答流式返回给 Vue 前端。

| 目录 | 技术栈与职责 |
| --- | --- |
| `backend/` | Java 17、Spring Boot、Spring Security、JWT、MyBatis-Plus、MySQL。负责业务接口、权限校验和 AI 服务编排。 |
| `frontend/` | Vue 3、Vite、Element Plus、Pinia。提供学生端与管理端页面。 |
| `rag_service/` | Python、FastAPI、FastEmbed、BGE、BM25。负责知识索引构建和混合检索。 |

## 在线演示

[打开在线演示](https://web-production-4498f545.up.railway.app/login)

| 登录项 | 值 |
| --- | --- |
| 学生演示账号 | student1 |
| 演示密码 | g1fHMowSPg1NSDk5ePuR |

登录后可以查看个人档案和归档进度、向智能助手查询调档规则，以及下载 Word 简历。可以试问「学生申请调档需要满足什么条件？」

演示使用示例档案。智能助手展示知识库检索结果，简历由本地规则生成。

## 本地启动（Windows PowerShell）

准备 JDK 17、Maven、MySQL 8.0、Python 3.12，以及 Node.js 20.19+（20.x）或 22.12+。启动 MySQL，并在项目根目录执行下列命令。

### 1. 初始化数据库

```powershell
mysql --default-character-set=utf8mb4 -u root -p -e "source backend/src/main/resources/init.sql"
```

初始化脚本用于首次安装。已有数据库时跳过这一步。若 MySQL 连接信息与默认配置不同，启动 Java 服务前在同一终端设置 `SPRING_DATASOURCE_USERNAME` 和 `SPRING_DATASOURCE_PASSWORD`，需要变更连接地址时设置 `SPRING_DATASOURCE_URL`。

### 2. 启动 Python RAG 服务

在一个 PowerShell 窗口中，从项目根目录执行：

```powershell
cd rag_service
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe scripts/build_index.py
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8001
```

首次构建索引会下载 `BAAI/bge-small-zh-v1.5`。服务启动后可访问 [RAG 健康检查](http://127.0.0.1:8001/internal/rag/health)。

### 3. 启动 Java 后端

另开一个 PowerShell 窗口，从项目根目录执行：

```powershell
cd backend
$env:SPRING_DATASOURCE_PASSWORD = '<本地 MySQL 密码>'
$env:DEEPSEEK_API_KEY = '<你的 DeepSeek API Key>'
mvn spring-boot:run
```

后端监听 `8080`。仅体验基础档案功能时，可以将设置 API Key 的一行换成 `$env:DEEPSEEK_ENABLED = 'false'`。

### 4. 启动 Vue 前端

另开一个 PowerShell 窗口，从项目根目录执行：

```powershell
cd frontend
npm ci
npm run dev
```

访问 [http://localhost:5173](http://localhost:5173)。Vite 会将 `/api` 请求代理到 Java 后端。首次体验可参考 [交接指南](HANDOVER_GUIDE.md) 中的测试账号与角色说明。
