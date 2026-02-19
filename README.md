# QQMusicAPI

QQMusicApi Java Spring Boot Web Port

---

> [!IMPORTANT]
> 本仓库的所有内容仅供学习和参考之用，**禁止用于商业用途**
> **音乐平台不易，请尊重版权，支持正版。**

---

## 目录

- 项目简介
- 功能概览
- 快速开始
- 配置说明
- 接口说明
- 本地处理器与聚合接口
- 典型调用示例
- 运维与部署建议
- 常见问题排查
- 安全与合规提示
- 版本与兼容性

## 项目简介

本项目是<https://github.com/L-1124/QQMusicApi>项目的Java版实现，功能相较于存在部分缺失

本项目提供 QQ 音乐接口的统一访问层，核心思路是将“模块 module / 方法 method / 参数 param”的调用模型以 HTTP 形式对外暴露。

提供两类使用方式：

1. Web Port：通过 GET /{module}/{func} 访问，适合快速调试或轻量调用。
2. RPC：通过 POST /api/rpc 以 JSON 指定 module、method、params，适合复杂参数与批量调用。

本项目使用 operations.json 维护预置映射表，使常用 endpoint 可直接以更短路径访问，并支持 localHandler 用于本地组合逻辑与聚合分页。

## 功能概览

- Web Port：GET /{module}/{func}
- 通用 RPC：POST /api/rpc
- 批量调用：POST /api/batch
- Cookie 管理：POST/GET/DELETE /api/credential
- Python Credential JSON 兼容：POST /api/credential/json
- 注册表：GET /api/registry
- Swagger：/swagger
- UI：/、/ui/rpc、/ui/cookie
- QQ 扫码登录（QQ）：GET /api/login/qq/qrcode、GET /api/login/qq/check、POST /api/login/qq/confirm
- QIMEI36：GET /api/qimei、POST /api/qimei/refresh

operations.json 统计：模块数 11，端点数 67，localHandler 条目数 8

## 快速开始

### 环境要求

- Java：17
- Spring Boot：3.3.5

### 构建

在项目根目录执行：

```bash
mvnw.cmd -DskipTests clean package
```

### 运行

```bash
java -jar target/qqmusicapi-0.3.0.jar
```

默认访问地址：

- 首页：<http://localhost:3100/>
- Swagger：<http://localhost:3100/swagger>

## 配置说明

配置文件：src/main/resources/application.yml

常用配置：

- server.port：3100
- qqmusic.baseUrl：<https://u.y.qq.com>
- qqmusic.endpoint：/cgi-bin/musicu.fcg
- qqmusic.encEndpoint：/cgi-bin/musics.fcg
- qqmusic.platform：yqq.json
- qqmusic.qimei36：已配置

说明：QIMEI36 建议通过 /api/qimei/refresh 获取后写回配置并重启，以保证后续请求稳定携带该字段。

## 接口说明

### 1) Web Port

- 方法：GET
- 路径：/{module}/{func}
- 行为：
  - 若 operations.json 中存在 module/func 映射，优先使用映射的 remoteModule/remoteMethod。
  - 若映射包含 localHandler，则执行本地处理器逻辑。
  - 若不存在映射，则将 module/func 直接作为远端 module/method 调用。
- 参数：
  - Query 参数支持自动类型转换（布尔、数字、列表）。

### 2) 通用 RPC

- POST /api/rpc
- 请求体字段：module、method、params、enableSign（可选）、cookie（可选）。

### 3) 批量调用

- POST /api/batch
- 说明：一次请求合并多个 module.method 调用，返回按请求顺序组成的结果。

### 4) Cookie 与 Credential

- POST /api/credential：设置 Cookie
- GET /api/credential：查看是否已设置
- DELETE /api/credential：清空
- POST /api/credential/json：提交 credential JSON（兼容 Python 侧导出）

### 5) 注册表与 Swagger

- GET /api/registry：返回 operations 注册表
- Swagger：/swagger

### 6) QQ 扫码登录（QQ）

- GET /api/login/qq/qrcode：获取二维码，返回 qrsig 与二维码图片 base64
- GET /api/login/qq/check?qrsig=...：轮询状态
- POST /api/login/qq/confirm：状态到 DONE 后调用，换取 QQMusic credential

### 7) QIMEI36 刷新

- GET /api/qimei：查看当前 q36
- POST /api/qimei/refresh?version=13.2.5.8：刷新并返回 q36/q16

## 本地处理器与聚合接口

localHandler 用于实现本地逻辑或聚合分页。以下为自动识别到的 localHandler 端点（按 handler 聚合）：

- album_get_cover
  - album/get_cover

- search_quick_search
  - search/quick_search

- singer_album_list_all
  - singer/get_album_list_all

- singer_list_index_all
  - singer/get_singer_list_index_all

- singer_mv_list_all
  - singer/get_mv_list_all

- singer_songs_list_all
  - singer/get_songs_list_all

- songlist_songlist_all
  - songlist/get_songlist

- user_get_euin
  - user/get_euin

## 路由总览

以下为从 Controller 注解中扫描到的路由（用于快速定位入口，具体参数以 Swagger 为准）：

- GetMapping: /（HomeController.java）
- RequestMapping: /api/api（ApiController.java）
- PostMapping: /api/batch（ApiController.java）
- DeleteMapping: /api/credential（ApiController.java）
- GetMapping: /api/credential（ApiController.java）
- PostMapping: /api/credential（ApiController.java）
- RequestMapping: /api/login/api/login（LoginController.java）
- GetMapping: /api/login/qq/check（LoginController.java）
- PostMapping: /api/login/qq/confirm（LoginController.java）
- GetMapping: /api/login/qq/qrcode（LoginController.java）
- RequestMapping: /api/qimei/api/qimei（QimeiController.java）
- PostMapping: /api/qimei/refresh（QimeiController.java）
- GetMapping: /api/registry（ApiController.java）
- PostMapping: /api/rpc（ApiController.java）
- GetMapping: /ui/cookie（HomeController.java）
- GetMapping: /ui/rpc（HomeController.java）
- GetMapping: /{module:^(?!ui$|swagger$|api$).+}/{func}（WebPortController.java）

## 典型调用示例

### Web Port 示例

```bash
curl "http://localhost:3100/lyric/get_lyric?value=0039MnYb0qxYhV"
```

### 通用 RPC 示例

```bash
curl -X POST "http://localhost:3100/api/rpc"   -H "Content-Type: application/json"   -d '{
    "module": "music.musichallSong.PlayLyricInfo",
    "method": "GetPlayLyricInfo",
    "params": {"songMid": "0039MnYb0qxYhV", "qrc": false, "trans": false, "roma": false},
    "enableSign": false
  }'
```

### 批量调用示例

```bash
curl -X POST "http://localhost:3100/api/batch"   -H "Content-Type: application/json"   -d '{
    "enableSign": false,
    "requests": [
      {"module": "music.musichallSong.PlayLyricInfo", "method": "GetPlayLyricInfo", "params": {"songMid": "0039MnYb0qxYhV"}},
      {"module": "music.smartboxCgi.SmartBoxCgi", "method": "GetSmartBoxResult", "params": {"key": "周杰伦"}}
    ]
  }'
```

### Cookie 设置示例

```bash
curl -X POST "http://localhost:3100/api/credential"   -H "Content-Type: application/json"   -d '{"cookie":"<从 y.qq.com 复制的 Cookie>"}'
```

### QQ 扫码登录示例

```bash
curl "http://localhost:3100/api/login/qq/qrcode"
curl "http://localhost:3100/api/login/qq/check?qrsig=<qrsig>"
curl -X POST "http://localhost:3100/api/login/qq/confirm" -H "Content-Type: application/json" -d '{"qrsig":"<qrsig>"}'
```

### QIMEI36 刷新示例

```bash
curl -X POST "http://localhost:3100/api/qimei/refresh?version=13.2.5.8"
```

## 免责声明

- 由于使用本项目产生的包括由于本协议或由于使用或无法使用本项目而引起的任何性质的任何直接、间接、特殊、偶然或结果性损害（包括但不限于因商誉损失、停工、计算机故障或故障引起的损害赔偿，或任何及所有其他商业损害或损失）由使用者负责
