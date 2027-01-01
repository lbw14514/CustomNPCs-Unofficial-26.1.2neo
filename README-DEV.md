# 第二部分 开发者

## 环境要求

- Java 25
- Gradle 使用仓库自带 `gradlew.bat`
- 目标 Minecraft 26.1.2，NeoForge 26.1.2.130，ModDevGradle 2.0.150

## 构建

PowerShell 前台同步执行 日志写到临时位置 结束后清理守护进程

```powershell
.\gradlew.bat build --console=plain --no-daemon *> build.log
.\gradlew.bat --stop
```

产物位于 `build/libs`。

## 常用验证

```powershell
.\gradlew.bat compileJava --console=plain --no-daemon
.\gradlew.bat runServer --console=plain --no-daemon
.\gradlew.bat runClient --console=plain --no-daemon
```

服务端停止可在游戏控制台执行 `stop`，客户端可用 quickPlay 参数进入本地服务器。

## 项目结构

- `src/main/java/noppes/npcs` 主模组代码
- `src/main/java/noppes/npcs/compat` 与 `client/compat` NeoForge 26.1 兼容层
- `src/main/java/noppes/npcs/mixin` 原版行为混入
- `src/main/java/noppes/npcs/packets` 网络封包
- `src/main/resources/assets/customnpcs` 资源、模型与语言文件

## 许可证

MIT，版权归 宇佐煎香鱼 (lbw14514) 所有，详见 `LICENSE`。
