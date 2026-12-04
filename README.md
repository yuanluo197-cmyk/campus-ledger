# 校园账本

Android 期末项目。模拟常见记账应用的主要交互，面向学生的日常开销。应用标题为「罗元2024110827」。

- 账本支持收入和支出、分类、日期、备注以及编辑和删除。
- 统计页汇总当前月份的支出，点击分类可查看账单。
- 预算按月单独保存。使用达到 80% 时提示，超过预算显示差额。
- 应用离线运行，数据保存在设备内的 SQLite 数据库。

## 安装与开发

在 Android 8.0 或更高版本的设备上安装交付包里的 APK。演示全程可以关闭网络。

在 Android Studio 打开本工程根目录。工程使用 Android SDK 37 编译，使用 Gradle wrapper、Jetpack Compose 和 Material 3。首次在另一台未配置的电脑编译，需要预先备齐 SDK 和 Gradle 依赖。已具备缓存时可在 PowerShell 运行：

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest --offline
```

## 源码定位

| 文件 | 职责 |
|---|---|
| MainActivity.kt | 账本、共享月份和页面跳转 |
| LedgerEditor.kt | 记账表单、金额输入、编辑与删除确认 |
| LedgerData.kt | 金额与账单模型、SQLite 读写 |
| Analytics.kt | 分类汇总、预算状态和结余 |
| InsightsScreen.kt | 统计、分类明细和预算页面 |

## 演示顺序

设置当月预算 100 元，录入支出 18 元和 65 元，查看统计及预算提醒。把 65 元改成 85 元，检查三页显示支出 103 元、预算超出 3 元。切换月份并重开应用检查隔离和保存。

两人共用一个仓库。由组员实际复核、修改或测试后，分别用自己的身份记录工作。期末报告中的仓库地址、成员贡献和演示记录以最终实际记录为准。
