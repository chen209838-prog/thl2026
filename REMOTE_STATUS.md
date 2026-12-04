# Remote import status — alpha.4

本仓库已实际包含 alpha.4 独立小队策略源码 `kubejs/startup_scripts/02_tln_combat_policy.js`、独立模拟测试 `tests/check_policy_core.js` 和针对 alpha.3 的服务端集成脚本 `tools/apply_alpha4_server.py`。三份文件的 Git blob SHA 已与本地文件核对一致。

独立测试可运行 `node tests/check_policy_core.js`。完整本地 alpha.4 已通过 Node 静态和模拟回归检查，尚未执行 NeoForge 游戏运行。远程并不包含全部旧版源码，不能直接作为完整整合包或独立模组安装。

完整本地历史交付物为 `TLN-Combat-Intelligence-alpha4.bundle`，包含 alpha.1–alpha.4 标签与 main。要保留双方历史，可在具备网络和账户授权的电脑上克隆 bundle，将 origin 指向本仓库，执行 `git fetch origin`、`git merge origin/main --allow-unrelated-histories --no-edit`，检查后 `git push -u origin main` 与 `git push origin --tags`。不要 force push。

保持取消枪声感知和换弹事件的范围决定。世界 Boss 完整技能、职业技能完整覆盖、突变雪傀儡机制、深层模组兼容和 NeoForge 实机验收均未完成。
