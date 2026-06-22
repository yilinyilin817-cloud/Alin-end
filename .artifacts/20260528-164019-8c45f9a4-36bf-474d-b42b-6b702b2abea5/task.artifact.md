# 任务管理

- [x] 调查 Gemma 引擎错误原因
- [/] 准备修复方案
	- [x] 研究 LiteRT-LM 后端选项
	- [x] 编写实现计划
- [x] 执行修复
	- [x] 修改 `GemmaLocalService.kt` 实现 CPU 回退
	- [x] 优化错误状态显示
- [x] 验证修复
	- [x] 验证编译正确性
	- [x] 模拟 GPU 失败测试回退逻辑
