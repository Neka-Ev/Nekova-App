export const knowledgePlaygroundConfigMock = [
  {
    id: 'python',
    title: 'Python 知识训练副本',
    description: '基于 Python 基础知识的快速巩固训练。',
    source: {
      type: 'mock_file_bundle',
      files: ['python_basics.md'],
      generatedBy: 'agent',
    },
    questions: [
      {
        id: 1,
        type: 'choice',
        title: '变量作用域',
        description: '以下哪个描述正确？',
        options: ['局部变量可在任何函数读取', '局部变量只在定义函数内有效', 'global 会创建局部变量'],
        correct: '局部变量只在定义函数内有效',
        references: [
          {
            title: 'Python 作用域规则',
            file: 'python_basics.md',
            anchor: 'scope-rules',
            lineStart: 12,
            lineEnd: 20,
            snippet: 'Local variables are only visible within the function scope.',
          },
        ],
      },
      {
        id: 2,
        type: 'ordering',
        title: '循环执行顺序',
        description: '请按执行顺序排列。',
        items: ['执行循环体', '更新迭代变量', '初始化变量', '判断循环条件'],
        correct_order: ['初始化变量', '判断循环条件', '执行循环体', '更新迭代变量'],
        references: [
          {
            title: 'for/while 执行流程',
            file: 'python_basics.md',
            anchor: 'loop-flow',
            lineStart: 34,
            lineEnd: 47,
            snippet: 'Initialize -> check condition -> execute body -> update iterator.',
          },
        ],
      },
      {
        id: 3,
        type: 'code_fill',
        title: '代码补全',
        description: '补全返回值。',
        code: 'def greet():\n    return ___',
        language: 'python',
        answer: '"hello"',
        references: [
          {
            title: '函数返回值',
            file: 'python_basics.md',
            anchor: 'function-return',
            lineStart: 58,
            lineEnd: 66,
            snippet: 'Use return to pass values back to caller.',
          },
        ],
      },
      {
        id: 4,
        type: 'subjective',
        title: '调试思路说明',
        description: '当函数返回结果不符合预期时，你会如何定位问题？',
        rubricHint: '建议包含：复现步骤、日志定位、最小化用例、修复验证。',
        rubric: {
          requiredKeywords: ['复现', '日志', '验证'],
          minLength: 40,
        },
        references: [
          {
            title: '调试建议',
            file: 'python_basics.md',
            anchor: 'debug-workflow',
            lineStart: 80,
            lineEnd: 95,
            snippet: 'Reproduce issue, inspect logs, isolate failing case, then verify fix.',
          },
        ],
      },
    ],
  },
  {
    id: 'fastapi',
    title: 'FastAPI 知识训练副本',
    description: '围绕 FastAPI 开发流程的答题训练。',
    source: {
      type: 'mock_file_bundle',
      files: ['fastapi_flow.md'],
      generatedBy: 'agent',
    },
    questions: [
      {
        id: 1,
        type: 'choice',
        title: '启动阶段',
        description: '联调前最先完成哪一步？',
        options: ['直接请求接口', '启动后端服务', '压测数据库'],
        correct: '启动后端服务',
        references: [
          {
            title: 'FastAPI 启动命令',
            file: 'fastapi_flow.md',
            anchor: 'boot-service',
            lineStart: 6,
            lineEnd: 13,
            snippet: 'Use uvicorn main:app --reload before frontend integration testing.',
          },
        ],
      },
      {
        id: 2,
        type: 'ordering',
        title: '请求链路',
        description: '将请求处理顺序排好。',
        items: ['业务处理', '路由匹配', '参数校验', '返回响应'],
        correct_order: ['路由匹配', '参数校验', '业务处理', '返回响应'],
        references: [
          {
            title: '请求生命周期',
            file: 'fastapi_flow.md',
            anchor: 'request-lifecycle',
            lineStart: 24,
            lineEnd: 41,
            snippet: 'Router match -> validation -> handler logic -> JSON response.',
          },
        ],
      },
      {
        id: 3,
        type: 'code_fill',
        title: '接口返回',
        description: '补全 FastAPI 返回值。',
        code: 'from fastapi import FastAPI\napp = FastAPI()\n\n@app.get("/hello")\ndef hello():\n    return ___',
        language: 'python',
        answer: '{"message": "Hello"}',
        references: [
          {
            title: '返回 JSON 结构',
            file: 'fastapi_flow.md',
            anchor: 'response-json',
            lineStart: 56,
            lineEnd: 64,
            snippet: 'Return dict payload and let FastAPI serialize it to JSON.',
          },
        ],
      },
      {
        id: 4,
        type: 'subjective',
        title: '异常处理策略',
        description: '请说明 FastAPI 接口在联调阶段如何设计异常处理与错误响应。',
        rubricHint: '建议包含：异常分类、HTTP 状态码、统一错误体、日志与追踪。',
        rubric: {
          requiredKeywords: ['状态码', '异常', '日志'],
          minLength: 60,
        },
        references: [
          {
            title: '异常处理规范',
            file: 'fastapi_flow.md',
            anchor: 'error-handling',
            lineStart: 78,
            lineEnd: 98,
            snippet: 'Use HTTPException with consistent response schema and request trace id.',
          },
        ],
      },
    ],
  },
]

