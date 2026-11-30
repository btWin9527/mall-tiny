---
description: mall-tiny 的文档分工与写法：README.md 只放项目说明/技术栈/目录/新增接口步骤，study.md 放知识点笔记且示例优先；新增或修改文档时参考
alwaysApply: false
enabled: true
---

# 文档约定

- `README.md`：项目定位、技术栈版本、目录结构与文件作用、第四节「如何开发一组新接口」。**知识类内容不要写进 README**
- `study.md`：学习知识点笔记，按 MyBatis / Controller / Redis 分节；示例优先，少叙述，同一知识点只讲一次，用表格和代码块代替长段文字
- 新增知识写 `study.md` 合适位置；只有目录结构、技术栈版本或接口流程变化时才改 `README.md`
- `.codebuddy/rules/` 描述项目既有约定，不重复 README / study 的教程内容；需要时用 `@路径` 引用
- 规则文件改完需**新建对话**才会生效，当前对话不会自动加载
