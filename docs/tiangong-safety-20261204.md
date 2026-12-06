# 天工下界生态修复

基于原天工分支 `8908223`。本次保持物品 ID、配方、净化值和生长/杂交概率，修正实际改块、耗材与传送的交接。

- 杂交检查中间格的放置权限及已有 SF 记录；一个方向堵住时继续检查其他方向。没有成功放出子株就不登记发现。
- 灵魂土等原版方块的额外掉落在 `MONITOR` 且未取消时处理，不抢在领地取消前产种子。
- 地基转换保留原数据到提交时，延迟一刻后重读方块状态、原记录身份与权限；目标已变成箱子、新机器或权限已撤回就放弃。生态群系变化仅在实际转换成功后执行。普通净化之种不把同材质的 SF 机器当原版地形。
- 晶化之种尊重先前取消的伤害事件；转化一次仅使用一个种子，余量留在同一实体中，保留物品元数据并清除这次燃烧状态。
- 信标/基座失去净化供给后清除旧功率；拆除清理其净化消耗。信标检查真正要移除的顶层方块，而不是它下方的空气格。
- 收获产物被取消时保留成熟植株和工具次数。分析仪对缺失或无效拥有者显示“未知”。

## 末影蛋糕使用资源世界服务

依赖本轮 MiaoSkyCore 的 `ResWorldService.goAsync(Player, ResKind, BooleanSupplier)`，按当前轮换路由进入资源末地。原资源准入、世界开关、赛季门槛及实际进过末地门的发现条件全部由核心判定。

蛋糕仍要求下界、区块净化值至少 1500 和目标交互权限。它取消原版食用，等待真实传送成功才扣一口；一块七口，失败不扣。寻找期间同一块不能重复使用或挖走。核心未启用、缺接口或拒绝进入时不回退到其他末地，不再铺设旧固定平台。

Netheopoiesis 与新的 MiaoSkyCore 应同批安装。接口文档见 MSC `docs/resworld-consumable-route.md`。

## 回归入口

`lab/ecosystem-regressions` 使用当前天工 SF fork、Paper 1.21.11 API 与 MockBukkit。候选 JAR 由完整 Maven 构建产生；测试加载这些 JAR，不用测试类替换业务实现。

```powershell
gradle -p lab/ecosystem-regressions test --offline --no-daemon --console=plain `
  -PlabJars=<依赖目录> -PcandidateDir=<候选目录>
```

`<依赖目录>` 放 `GuizhanLibPlugin.jar` 与 `authlib-6.0.58.jar`；`<候选目录>` 放待测的 `Netheopoiesis-tiangong.jar`、`Wildernether-tiangong.jar` 与 `MiaoSkyCore.jar`。加 `-Pbaseline` 时，`<候选目录>/baseline/` 中的旧版 JAR 排在类路径前面，用于复现修复前的行为。

测试替身只提供内存 SF 方块数据、ItemMock 缺失的 thrower 字段以及无 NMS 的头颅纹理适配器。它验证取消、数量、权限、状态和回调顺序，不作为真实客户端画面、核心落点或数据库停启验收。
