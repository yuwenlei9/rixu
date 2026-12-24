# 日序原生模块（多语言分工）
| 模块 | 语言 | 为什么 | 状态 |
|---|---|---|---|
| scripts/rixu_backup_check.py | Python | 零依赖离线校验/修复，跨平台 | 已落地实测 |
| scripts/rixu_repair.py | Python | 数据修复+合并规则镜像测试 | 已落地实测 |
| native/rust-merge | Rust | 合并/加密核心性能与内存安全，可编双端原生库 | 原型源码，构建机无 Rust 工具链未编译；规则经 Python 镜像验证 |
| native/go-lansync | Go | 单二进制局域网同步服务，标准库 HTTP | 原型源码，构建机无 Go 工具链未编译 |
| Android Java / Windows C# | 原生壳 | 系统 API 必须原生 | 现有 |
原则：不为多语言堆砌；新模块先独立 CLI 验证，再嵌入应用；包体增量须换来功能。
