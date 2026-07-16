# DefectPDA — 纺织厂瑕疵检测 PDA 客户端

面向手持 PDA 设备的 Android 客户端，供班组长在产线现场创建生产时段、录入生产数量、查看瑕疵统计与不良率。配合 [defect-pda-backend](https://github.com/ALUnit7/defect-pda-backend) 后台使用。

## 技术栈

| 分类 | 选型 |
|------|------|
| 语言 | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| 架构 | MVVM + Clean Architecture（data / domain / presentation 分层）|
| DI | Koin 4（替代 Hilt）|
| 网络 | Retrofit + Moshi + OkHttp |
| 本地存储 | Room（离线缓存）+ DataStore（Token）|
| 异步 | Kotlin Coroutines + Flow |
| 后台任务 | WorkManager（离线同步、设备轮询）|
| 扫码 | 东集 SEUIC ScannerAPI.jar |
| minSdk / targetSdk | 30 / 36 |

## 目标设备

东集 SEUIC CRUISE 系列工业 PDA（Android 11），内置扫码引擎与 NFC/RFID 读卡能力。

## 功能模块

- **登录认证** — 工号 + 密码，JWT，设备停用检测
- **生产时段** — 下拉选供应商 / 款号 / 映射预设创建时段；创建后弹窗引导录入数量
- **数量录入** — 颜色 / 尺码从时段预设下拉选择，直接提交后端，多次追加累加
- **款式夹映射** — 查看本时段载体映射、编码规则
- **瑕疵统计** — 生产数量、不良率、TOP 瑕疵、颜色尺码分析
- **异常处理** — 待处理异常列表、批量处理、历史记录
- **离线支持** — 断网时本地缓存，恢复后自动同步
- **应用内自动更新** — 启动检查版本，提示下载安装新 APK

## 核心业务逻辑

> 详见后台 README。客户端与后台口径一致：

- **生产数量** = 手动录入汇总（非刷卡次数）
- **不良率** = 有瑕疵衣服件数 ÷ 录入生产数量
- **颜色 / 尺码** 录入时提交名称（如「白色 / XL」），与款式夹刷卡记录口径统一

## 项目结构

```
app/src/main/java/com/DefectTrack/defectpda/
├── data/
│   ├── local/          # Room 数据库、DAO、Entity、TokenStore
│   ├── remote/         # Retrofit API、DTO、拦截器
│   └── repository/     # Repository 实现
├── domain/
│   ├── model/          # 领域模型
│   ├── repository/     # Repository 接口
│   └── usecase/        # 用例
├── presentation/       # Compose 界面 + ViewModel（按功能分包）
├── di/                 # Koin 模块
├── hardware/           # ScannerManager（扫码 SDK 封装）
└── worker/             # WorkManager 后台任务
```

## 构建

```bash
# Debug APK
JAVA_HOME="<Android Studio>/jbr" ./gradlew assembleDebug

# Release APK（需签名后才能安装）
JAVA_HOME="<Android Studio>/jbr" ./gradlew assembleRelease
```

`BASE_URL` 在 `app/build.gradle.kts` 的 `buildConfigField` 中配置。

### 签名

Release APK 需签名。当前使用 debug keystore：

```bash
apksigner sign --ks ~/.android/debug.keystore \
  --ks-pass pass:android --key-pass pass:android \
  --out app-release-signed.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk
```

> ⚠️ 覆盖升级要求新旧 APK 签名一致，否则 Android 拒绝安装。

## 安装到 PDA

三种方式：

1. **应用内自动更新** — 已装旧版时，启动会提示更新
2. **浏览器下载** — PDA 浏览器打开 `http://<后台>:8080/api/v1/app/download`（永远指向最新版）
3. **ADB** — `adb install -r app-release-signed.apk`

## 版本

当前 `versionCode 10` / `versionName 1.9`。

## License

私有项目，仅供内部使用。
