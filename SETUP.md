# 组员环境配置手册

适用对象：已被组长加入 `cms-mis` 仓库的组员。全程约 10 分钟，Windows 环境。

---

## 第 1 步 · 接受邀请（必须最先做）

组长把你加为 collaborator 后，你会收到邀请，**接受之前打开仓库是 404**。

1. 打开 `https://github.com/notifications`
2. 找到 `Wang-11-22 invited you to collaborate`，点 **Accept invitation**
   （也可以点邮箱里的邀请邮件里的按钮）
3. 打开 `https://github.com/Wang-11-22/cms-mis`，能看到文件列表，说明已加入

---

## 第 2 步 · 安装 Git（已装可跳过）

1. 打开 `https://git-scm.com/download/win`，下载 64 位安装包
2. 一路默认下一步（不用改任何选项）
3. 新开一个 PowerShell 窗口验证：

```powershell
git --version
```

能看到 `git version 2.x.x` 即可。

---

## 第 3 步 · 配置提交身份

**作者名要写成「姓名 学号」**，否则老师看 Git 记录时对不上人。

```powershell
git config --global user.name  "聂文韬 20241882"
git config --global user.email "你的GitHub邮箱"
git config --global init.defaultBranch main
git config --global core.quotepath false
```

验证：

```powershell
git config --global user.name
```

> 三个人各自替换：`马孜彧 20241881`、`聂文韬 20241882`、`任俊涛 20241883`

---

## 第 4 步 · 生成 SSH 密钥

```powershell
ssh-keygen -t ed25519 -C "姓名 学号"
```

三个提示全部**直接回车**：

| 提示 | 怎么答 |
|---|---|
| `Enter file in which to save the key` | 回车（用默认路径） |
| `Enter passphrase` | 回车（不设密码） |
| `Enter same passphrase again` | 回车 |

生成后复制公钥到剪贴板：

```powershell
Get-Content $env:USERPROFILE\.ssh\id_ed25519.pub | Set-Clipboard
```

> 如果提示文件已存在（`already exists`），说明以前配过：不要覆盖，直接执行上面这条复制命令复用旧密钥。

---

## 第 5 步 · 把公钥添加到 GitHub

1. 浏览器打开 GitHub → 右上角**头像** → **Settings**
2. 左侧 **SSH and GPG keys** → 绿色 **New SSH key**
3. 填写：
   - **Title**：`cms-mis`
   - **Key type**：`Authentication Key`
   - **Key**：粘贴剪贴板内容（必须是完整一行，以 `ssh-ed25519` 开头，以 `姓名 学号` 结尾）
4. 点 **Add SSH key**

添加成功后，页面上会出现这把钥匙，并显示指纹。

---

## 第 6 步 · 配置 SSH 走 443 端口

学校网络封了 22 端口，直连 `github.com:443` 也不稳定，所以要让 SSH 走 `ssh.github.com:443`。

```powershell
notepad $env:USERPROFILE\.ssh\config
```

会出现"文件不存在，是否新建"→ 点**是**，然后把下面内容原样粘进去、保存：

```ini
Host github.com
  HostName ssh.github.com
  Port 443
  User git
  IdentityFile ~/.ssh/id_ed25519
  StrictHostKeyChecking accept-new
```

> 如果文件里已经有内容，在末尾追加这 6 行即可，不要删掉原有内容。

---

## 第 7 步 · 验证 SSH 连通

```powershell
ssh -T git@github.com
```

第一次连接会问：

```
Are you sure you want to continue connecting (yes/no/[fingerprint])?
```

输入 `yes` 回车。

成功输出：

```
Hi 你的用户名! You've successfully authenticated, but GitHub does not provide shell access.
```

> 注意：**这条命令成功时退出码也是 1**，别看到红色就以为失败，以上面的文字为准。

---

## 第 8 步 · 克隆仓库

```powershell
cd D:\
git clone git@github.com:Wang-11-22/cms-mis.git
cd cms-mis
git log --oneline
```

- 地址必须是 `git@github.com:` 开头的 **SSH 地址**，不能用 `https://` 开头的（会超时）
- `git log` 能看到条提交记录，说明克隆成功

---

## 第 9 步 · 验证推送权限

```powershell
cd D:\cms-mis
git checkout -b test/2024188X
git commit --allow-empty -m "test: 验证推送权限"
git push -u origin test/2024188X
git checkout main
```

推送成功（输出里有 `new branch`）即可，测试分支**由组长统一删除**，你不用管。

---

## 第 10 步 · 在 IDEA 里打开

1. IDEA → **Open** → 选 `D:\cms-mis`（含 `pom.xml` 那一层）
2. 右下角提示 **Load Maven Project** → 点它，等依赖下载完
3. `Ctrl+Alt+Shift+S` → **Project** → SDK 选 **21**，Language level 选 **21**
4. Settings → Build Tools → Maven → Runner → JRE 选 **21**

---

## 第 11 步 · 前端环境（改页面的同学必做）

1. 安装 **Node.js 20+**（自带 npm），终端执行 `node -v`、`npm -v` 能打印版本即可
2. 进入前端目录装依赖（只需一次）：

```powershell
cd D:\cms-mis\frontend
npm install
```

3. 开发调试：

```powershell
npm run dev        # 打开 http://localhost:5173，/api 自动代理到 8080
```

4. 提交前必须构建一次，产物会写入 `src/main/webapp` 并随 war 部署：

```powershell
npm run build      # 会先清空 assets 再构建
```

> IDEA 里建议把 `frontend/node_modules` 标为 **Excluded**（右键 → Mark Directory as），
> 避免索引几万个第三方文件导致卡顿。

---

## 完成标准

做完后把这三点发给组长：

1. 你的 GitHub 用户名
2. `ssh -T git@github.com` 的第一行输出
3. 第 9 步 `git push` 的结果截图

---

## 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 打开仓库 404 | 还没接受邀请 | 回第 1 步 |
| `Permission denied (publickey)` | 公钥没加、或粘贴时漏了开头 | 回第 5 步，确认整行完整 |
| `Connection timed out` / `Connection refused` | 第 6 步 config 没生效 | 确认文件名是 `config`（无后缀）、路径是 `C:\Users\你的用户名\.ssh\config` |
| `Repository not found` | 登录的 GitHub 账号不对 | 退出重登正确账号 |
| `Permission to ... denied` | 组长加错用户名 | 找组长核对 GitHub 用户名 |
| clone 卡住不动 | 用了 https 地址 | 换成 `git@github.com:...` |
| 中文文件名乱码 | 未配置 quotepath | 回第 3 步 |