一、你是一个资深Vue3前端架构师，现在请打通整个“技能树 → 项目副本 → 能力成长”的前端系统。

----------------------------------

【目标】

实现一个完整的AI开发学习闭环系统，仅支持四个主线技能：

- Python（无Demo，仅题目）
- FastAPI（API流程模拟）
- RAG（检索流程模拟）
- Agent（多步骤决策模拟）

----------------------------------

【系统结构】

1️⃣ SkillTree.vue

- 显示技能树（Python → FastAPI → RAG → Agent）
- 根据用户能力判断解锁状态
- 点击技能 → 触发 loadProject(skill)，硬加载对应项目JSON文件，后续再写这些JSON，先模拟数据

----------------------------------

2️⃣ ProjectPlayground.vue（核心引擎）

- 接收项目JSON
- 渲染步骤
- 控制流程
- 计算XP

----------------------------------

3️⃣ DemoRenderer.vue（状态机驱动🔥）

根据 skill 渲染不同 Demo，Demo详细参考见第二条：

----------------------------------

FastAPI：

state = {
serverStarted: false,
endpointDefined: false,
responseReady: false
}

----------------------------------

RAG：

state = {
docLoaded: false,
chunked: false,
embedded: false,
retrieved: false,
answered: false
}

----------------------------------

Agent：

state = {
taskParsed: false,
toolSelected: false,
executed: false,
resultGenerated: false
}

----------------------------------

【要求】

1. 所有Demo必须是“状态机驱动”
2. 用户行为只能改变状态
3. UI根据状态变化展示结果

----------------------------------

4️⃣ Step系统（统一）

支持：

- decision
- ordering
- system_design
- api_check
- chat（模拟）
- （去除code_filling）
----------------------------------

5️⃣ 能力系统

userProfile = {
coding: number,
AI: number,
system: number,
theory: number,
totalXP: number,
level: number
}
详细成长体系见第三条
----------------------------------

完成步骤：

- 增加 ability XP
- 更新 totalXP
- 自动计算 level

----------------------------------

6️⃣ 技能解锁

根据 ability 判断：

- Python → 默认解锁
- FastAPI → coding >= 20
- RAG → system >= 40
- Agent → AI >= 50 && system >= 50

----------------------------------

7️⃣ 支线任务（可选）

- 根据用户弱项生成简单任务
- 不影响主线

----------------------------------

【最终效果】

用户体验：

点击技能 → 进入模拟 → 完成任务 → 获得XP → 解锁新技能

----------------------------------

【产生】

- SkillTree.vue（联动能力值）
- ProjectPlayground.vue（完整引擎）
- DemoRenderer.vue（状态机实现）
- ability系统逻辑
- 技能解锁逻辑

二、Demo设计要求
🟢 1️⃣ Python（无Demo）

👉 只用：

decision

ordering

示例：
变量赋值顺序
循环执行流程

👉 不需要任何运行环境 ✔

🔵 2️⃣ FastAPI Demo（API状态机）
🎯 Demo结构：
state = {
serverStarted: false,
endpointDefined: false,
responseReady: false
}
🎮 用户行为：
操作	状态变化
点击启动	serverStarted = true
定义接口	endpointDefined = true
请求API	responseReady = true
🖥 UI表现：
点击“请求API”
↓
返回 JSON

👉 ❗ 重点：

💥 用户不是在调用API，而是在“触发状态变化”

🟣 3️⃣ RAG Demo（检索流程模拟🔥）
🎯 Demo结构：
state = {
docLoaded: false,
chunked: false,
embedded: false,
retrieved: false,
answered: false
}
🎮 用户流程：
Step1：上传文档（模拟）

👉 docLoaded = true

Step2：文本切分（ordering）

👉 chunked = true

Step3：向量化（decision）

👉 embedded = true

Step4：提问

👉 输入问题 → 点击

👉 retrieved = true

Step5：生成回答

👉 answered = true

🖥 Demo展示：
问题：xxx

检索结果：
[段落1]
[段落2]

最终回答：
...

👉 💥 用户学到：

RAG是“流程”，不是黑盒

🔴 4️⃣ Agent Demo（最核心🔥）
🎯 Demo本质：
多步决策流程模拟
🎮 示例：
用户目标：
帮我总结一篇文章
Agent流程：
Step1：选择工具（decision）
Step2：调用检索（system_design）
Step3：生成回答（chat模拟）
🧠 Demo状态：
state = {
taskParsed: false,
toolSelected: false,
executed: false,
resultGenerated: false
}
🖥 UI：
用户输入 → Agent思考（展示步骤） → 输出结果

👉 💥 用户学到：

Agent = 流程 orchestration

三、成长体系
👤 用户能力
{
"coding": 0,
"AI": 0,
"system": 0,
"theory": 0,
"level": 1,
"xp": 0
}
📊 XP规则
每Step：
{
"ability": "system",
"xp": 10
}
🧮 计算：
user[ability] += xp
user.totalXP += xp
🎯 等级公式
level = Math.floor(totalXP / 100) + 1
🌳 技能解锁
{
"FastAPI": {
"unlock": {
"coding": 20
}
},
"RAG": {
"unlock": {
"system": 40
}
},
"Agent": {
"unlock": {
"AI": 50,
"system": 50
}
}
}
🎮 支线任务

👉 由Agent生成：

{
"type": "decision",
"ability": "coding",
"xp": 5
}

👉 用来：

补短板

刷经验