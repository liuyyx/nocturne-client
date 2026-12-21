# P12.1 版本与加载器清点矩阵

官方正式版范围 1.8.9..26.4，共 67 个版本；清点行 804 = 67 版本 × 4 加载环境 × 3 平台。
抓取日期 2026-12-16。原始来源快照在 [sources/](sources/)，逐行数据在 [inventory.jsonl](inventory.jsonl)。

## 来源与锁定

- 官方版本：[version_manifest_v2.json](sources/version_manifest_v2.json)，`latest.release=26.4`；清单新增 26.4（旧计划 66 项未列），无计划内版本缺失。
- Forge：[forge-maven-metadata.xml](sources/forge-maven-metadata.xml)；按 `版本-构建` 精确前缀锁定每个版本的现有构建。
- Fabric：[fabric-games.json](sources/fabric-games.json) + `fabric-loaders.json`；Fabric 官方游戏列表不含的版本记 N/A。
- NeoForge：`neoforge-status.json` 记录抓取失败（TLS/timeout），未证实项一律 UNKNOWN，未用默认零值。
- JDK：从每个官方版本 JSON 的 `javaVersion.majorVersion` 提取；本机仅检测 `/usr/lib/jvm/java-*-openjdk`。

## 统计

- loader: fabric=201, forge=201, neoforge=201, vanilla=201
- platform: linux=268, macos=268, windows=268
- applicability: UNKNOWN=201, applicable=510, n/a=93
- status: BLOCKED=201, N/A=93, UNKNOWN=510

## 逐版本锁定（构建摘要/实例/测试结果仍 UNKNOWN）

| 版本 | Java | Forge 构建 | Fabric Loader | 本机 JDK |
|---|---|---|---|---|
| 1.8.9 | 8 | 1.8.9-11.15.1.2318-1.8.9 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.9 | 8 | 1.9-12.16.1.1938-1.9.0 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.9.1 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.9.2 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.9.3 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.9.4 | 8 | 1.9.4-12.17.0.2317-1.9.4 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.10 | 8 | 1.10-12.18.0.2000-1.10.0 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.10.1 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.10.2 | 8 | 1.10.2-12.18.3.2511 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.11 | 8 | 1.11-13.19.1.2199 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.11.1 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.11.2 | 8 | 1.11.2-13.20.1.2588 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.12 | 8 | 1.12-14.21.1.2443 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.12.1 | 8 | 1.12.1-14.22.1.2485 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.12.2 | 8 | 1.12.2-14.23.5.2864 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.13 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.13.1 | 8 | n/a | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.13.2 | 8 | 1.13.2-25.0.223 | n/a | /usr/lib/jvm/java-8-openjdk |
| 1.14 | 8 | n/a | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.14.1 | 8 | n/a | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.14.2 | 8 | 1.14.2-26.0.63 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.14.3 | 8 | 1.14.3-27.0.60 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.14.4 | 8 | 1.14.4-28.2.30 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.15 | 8 | 1.15-29.0.4 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.15.1 | 8 | 1.15.1-30.0.51 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.15.2 | 8 | 1.15.2-31.2.62 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.16 | 8 | n/a | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.16.1 | 8 | 1.16.1-32.0.108 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.16.2 | 8 | 1.16.2-33.0.61 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.16.3 | 8 | 1.16.3-34.1.42 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.16.4 | 8 | 1.16.4-35.1.37 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.16.5 | 8 | 1.16.5-36.2.42 | 0.20.1 | /usr/lib/jvm/java-8-openjdk |
| 1.17 | 16 | n/a | 0.20.1 | /home/liuyyx/.cache/nocturne-jre16 |
| 1.17.1 | 16 | 1.17.1-37.1.1 | 0.20.1 | /home/liuyyx/.cache/nocturne-jre16 |
| 1.18 | 17 | 1.18-38.0.17 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.18.1 | 17 | 1.18.1-39.1.2 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.18.2 | 17 | 1.18.2-40.3.12 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.19 | 17 | 1.19-41.1.0 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.19.1 | 17 | 1.19.1-42.0.9 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.19.2 | 17 | 1.19.2-43.5.2 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.19.3 | 17 | 1.19.3-44.1.23 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.19.4 | 17 | 1.19.4-45.4.5 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.20 | 17 | 1.20-46.0.14 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.20.1 | 17 | 1.20.1-47.4.29 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.20.2 | 17 | 1.20.2-48.1.0 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.20.3 | 17 | 1.20.3-49.0.2 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.20.4 | 17 | 1.20.4-49.2.13 | 0.20.1 | /usr/lib/jvm/java-17-openjdk |
| 1.20.5 | 21 | n/a | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.20.6 | 21 | 1.20.6-50.2.15 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21 | 21 | 1.21-51.0.33 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.1 | 21 | 1.21.1-52.1.21 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.2 | 21 | n/a | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.3 | 21 | 1.21.3-53.1.16 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.4 | 21 | 1.21.4-54.1.22 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.5 | 21 | 1.21.5-55.1.18 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.6 | 21 | 1.21.6-56.0.9 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.7 | 21 | 1.21.7-57.0.3 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.8 | 21 | 1.21.8-58.1.26 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.9 | 21 | 1.21.9-59.0.5 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.10 | 21 | 1.21.10-60.1.18 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 1.21.11 | 21 | 1.21.11-61.2.5 | 0.20.1 | /usr/lib/jvm/java-21-openjdk |
| 26.1 | 25 | 26.1-62.0.9 | 0.20.1 | /usr/lib/jvm/java-25-openjdk |
| 26.1.1 | 25 | 26.1.1-63.0.2 | 0.20.1 | /usr/lib/jvm/java-25-openjdk |
| 26.1.2 | 25 | 26.1.2-64.1.7 | 0.20.1 | /usr/lib/jvm/java-25-openjdk |
| 26.2 | 25 | 26.2-65.1.9 | 0.20.1 | /usr/lib/jvm/java-25-openjdk |
| 26.3 | 25 | 26.3-66.1.12 | 0.20.1 | /usr/lib/jvm/java-25-openjdk |
| 26.4 | 25 | 26.4-67.0.6 | 0.20.1 | /usr/lib/jvm/java-25-openjdk |

状态说明：vanilla 适用行因无受支持宿主入口记 BLOCKED；其他可用组合尚未在 P12.3 验收，状态保持 UNKNOWN；不存在官方加载器组合为 N/A，原因见 JSONL 行。
