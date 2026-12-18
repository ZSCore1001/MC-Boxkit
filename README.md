# MC盒子（BoxKit）

![MC盒子封面](MC盒子-720x450.png)

适用于 Minecraft Java 版 1.21.1 的 Fabric 辅助模组。按 B 打开面板，可使用坐标与路标导航、物品检索、附魔和状态效果等功能。模组在游戏中显示为「方块随身盒」。

## 安装 1.3.0

1. 准备 Java 21、Fabric Loader 0.16.0 或以上版本，以及适配 Minecraft 1.21.1 的 [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=1.21.1)。
2. 下载 [BoxKit 1.3.0 模组 JAR](./BoxKit-1.3.0+mc1.21.1.jar)，与 Fabric API 一起放入实例的 mods 文件夹。升级时先移出其他版本的 BoxKit。
3. 单机直接进入世界。联机若需神模式及两种附魔，服务端也要安装 BoxKit 1.3.0 和 Fabric API。详见[使用说明](使用说明.md)。

默认进入平民模式，附魔消耗经验。神模式允许免费取物及添加互斥附魔，需要服务端授权和玩家确认。服务器管理员可以在 config/boxkit-server.properties 中设置 enabled=false 关闭神模式。

## 构建和验证

使用 Java 21 和 Gradle 8.12，在仓库根目录运行以下命令。构建产物位于 build/libs。

```sh
gradle build
```

仓库附带的 JAR 使用 Java 21 和 Tiny Remapper 构建。已运行权限、等级换算和物品附魔测试，尚未完成游戏界面及多人联机实测。

## 开源许可

Copyright © 2026 zwy2006.

MC盒子（BoxKit）采用 GNU 通用公共许可证第 3 版（GPL-3.0-only，仅限第 3 版）。分发修改版时，请按该许可证提供对应源码并保留版权及许可声明。Fabric API、Minecraft 和其他第三方资源仍适用各自的许可。

[许可证全文](LICENSE) · [模组源码](src)

封面由 AI 生成。
