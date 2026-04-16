export const developerProjectPlaygroundMock = [
  {
    id: 1,
    name: 'AI聊天网站',
    xpReward: 50,
    steps: [
      {
        id: 1,
        title: '启动AI服务',
        description: '点击按钮启动服务（模拟），准备后续聊天接口。',
        hint: '真实场景可执行：uvicorn main:app --reload',
        type: 'manual',
        status: 'pending',
      },
      {
        id: 2,
        title: '测试API接口',
        description: '点击测试按钮，模拟 axios 请求并返回 Hello AI。',
        hint: '目标响应：{ message: "Hello AI" }',
        type: 'api_check',
        api: '/hello',
        status: 'pending',
      },
      {
        id: 3,
        title: '创建聊天UI',
        description: '在聊天区域输入文本，准备发送给AI。',
        hint: '先输入任意文本，确保输入框可交互。',
        type: 'ui_task',
        status: 'pending',
      },
      {
        id: 4,
        title: '接入AI回复',
        description: '点击发送后，展示 AI 回复内容。',
        hint: '使用 fakeAIResponse(input) 返回文本。',
        type: 'chat_logic',
        status: 'pending',
      },
      {
        id: 5,
        title: '完成聊天界面',
        description: '检查聊天记录里同时有用户和 AI 消息。',
        hint: '至少一组用户消息 + AI消息。',
        type: 'final',
        status: 'pending',
      },
    ],
  },
]

