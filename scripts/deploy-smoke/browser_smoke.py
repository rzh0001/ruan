#!/usr/bin/env python3
"""部署后登录态浏览器冒烟（Chromium 1440×900）。

用法：
  python3 scripts/deploy-smoke/browser_smoke.py \
    --base-url http://10.0.0.27:8805 \
    --credentials /path/to/credentials.json

凭据来源（二选一，禁止硬编码）：
  1. --credentials 指定的 JSON 文件，包含 LOGIN_NAME / PASSWORD（可选 BASE_URL）；
     Unix 下要求文件权限不向同组/其他用户开放（chmod 600）。
  2. 环境变量 RUAN_SMOKE_LOGIN_NAME / RUAN_SMOKE_PASSWORD。

覆盖：仪表盘、系统管理、文件、运维、API 密钥、Linear 风格 PM 工作区四页
（全部项目 / 收件箱 / 我的任务 / Bad Case）、/pm 父路由与 RSC 预取、旧 /pm/task 重定向、
项目工作区看板（状态字典列、仅顶栏新建入口、纯文本优先级标签）与独立任务详情页
`/pm/task/{taskId}`（核心区块、属性栏、任务上下文包、非安全上下文复制降级；测试库无项目/任务数据时显式跳过）、
侧栏高亮、返回导航。
新增 `/system/app` 应用管理页；支持 `init-test-bot-credentials.sh` 产出的 `bots[]` 凭据
（`--bot <loginName>`），按 v4 口径将 5 bot 登录首落 `/dashboard` 的「未授权访问」
视为预期，并通过应用切换器进入 `pm-workspace.default_path=/pm/project`。
逐条归因 console/pageerror 与 HTTP>=400：未登录阶段 /api/system/sys-menu/navigation 401
与未登录跳转 /login 属已知允许，其余均判失败；/pm 任何 404 均判失败。
脚本不打印任何口令/secret；退出码 0 表示无失败，仅确认项目/任务列表为空时详情步骤显式计为 SKIP。
"""

import argparse
import json
import os
import re
import sys
import time
from urllib.parse import urlparse

try:
    from playwright.sync_api import sync_playwright, TimeoutError as PlaywrightTimeoutError
except ImportError:
    print("缺少 Python Playwright 依赖：请先执行 python3 -m pip install playwright && python3 -m playwright install chromium", file=sys.stderr)
    sys.exit(2)


VIEWPORT = {"width": 1440, "height": 900}

# 覆盖部署验收要求的分组代表页；全部使用登录态直达并校验页面标题
PAGES = [
    ("/dashboard", "仪表板"),
    ("/system/account", "账户管理"),
    ("/system/app", "应用管理"),
    ("/system/sysMenu", "菜单管理"),
    ("/file", "我的文件"),
    ("/job/job-info", "定时任务管理"),
    ("/api-key", "API 密钥"),
    ("/pm/project", "全部项目"),
    ("/pm/inbox", "收件箱"),
    ("/pm/my-tasks", "我的任务"),
    ("/pm/bad-case", "Bad Case"),
]

# v4 bot 口径：5 个 bot 仅具 PM 与登录可见页权限，后台管理页显式跳过
BOT_PAGES = [
    ("/api-key", "API 密钥"),
    ("/pm/project", "全部项目"),
    ("/pm/inbox", "收件箱"),
    ("/pm/my-tasks", "我的任务"),
    ("/pm/bad-case", "Bad Case"),
]
ADMIN_ONLY_PAGES = [item for item in PAGES if item not in BOT_PAGES]

TASK_DETAIL_SECTIONS = ["描述", "子任务", "验收标准", "活动流", "附件与上下文"]
PRIORITY_LABELS = {"最高", "高", "中", "低", "最低"}
TASK_DETAIL_CHECK_NAME = "项目工作区看板可用，点击卡片进入独立任务详情页且核心区块齐全"
TASK_DETAIL_EMPTY_REASON = "测试库无项目或任务数据，跳过看板与独立任务详情页检查；如需完整覆盖请先建冒烟种子项目/任务"


def parse_args():
    parser = argparse.ArgumentParser(description="ruan 部署后登录态 Chromium 1440x900 冒烟")
    parser.add_argument("--base-url", default=os.environ.get("RUAN_SMOKE_BASE_URL", ""))
    parser.add_argument("--credentials", default=os.environ.get("RUAN_SMOKE_CREDENTIALS", ""))
    parser.add_argument("--bot", default=os.environ.get("RUAN_SMOKE_BOT", ""),
                        help="从 bot 凭据文件 bots[] 中按 loginName 选择账号（v4 bot 口径）")
    parser.add_argument("--allow-unauthorized-landing", action="store_true",
                        help="允许登录首落 default_path 显示未授权页（v4 默认拒绝口径）")
    parser.add_argument("--screenshot-dir", default="")
    parser.add_argument("--timeout-ms", type=int, default=20000)
    parser.add_argument("--headed", action="store_true")
    return parser.parse_args()


def load_credentials(path, bot_name=""):
    data = {}
    if path:
        if not os.path.isfile(path):
            raise SystemExit("凭据文件不存在: %s" % path)
        if os.name != "nt" and (os.stat(path).st_mode & 0o077):
            raise SystemExit("凭据文件权限过宽，请执行 chmod 600 后重试: %s" % path)
        with open(path, "r", encoding="utf-8") as handle:
            data = json.load(handle)
    bots = data.get("bots") if isinstance(data, dict) else None
    if isinstance(bots, list) and bots:
        selected_name = bot_name or bots[0].get("loginName")
        selected = next((b for b in bots if b.get("loginName") == selected_name), None)
        if not selected or not selected.get("password"):
            raise SystemExit("凭据文件 bots[] 中未找到 bot: %s" % selected_name)
        return str(selected["loginName"]), str(selected["password"]), str(data.get("BASE_URL", "")), True
    login_name = os.environ.get("RUAN_SMOKE_LOGIN_NAME") or data.get("LOGIN_NAME")
    password = os.environ.get("RUAN_SMOKE_PASSWORD") or data.get("PASSWORD")
    if not login_name or not password:
        raise SystemExit("缺少登录凭据：请通过 --credentials JSON（LOGIN_NAME/PASSWORD）或 RUAN_SMOKE_LOGIN_NAME/RUAN_SMOKE_PASSWORD 提供")
    return str(login_name), str(password), str(data.get("BASE_URL", "")), False


class SmokeRunner:
    def __init__(self, base_url, timeout_ms, screenshot_dir, bot_mode=False, allow_unauthorized_landing=False):
        self.base_url = base_url.rstrip("/")
        self.timeout_ms = timeout_ms
        self.screenshot_dir = screenshot_dir
        self.bot_mode = bot_mode
        self.allow_unauthorized_landing = allow_unauthorized_landing
        self.step = "初始化"
        self.phase = "pre-login"
        self.events = []
        self.responses = []
        self.checks = []
        self.skips = []
        self.failures = []

    # ---------- 事件采集与归因 ----------

    def on_console(self, message):
        if message.type not in ("error", "warning"):
            return
        self.events.append({
            "kind": "console",
            "level": message.type,
            "text": (message.text or "")[:500],
            "url": message.location.get("url", "") if isinstance(message.location, dict) else "",
            "step": self.step,
            "phase": self.phase,
        })

    def on_pageerror(self, error):
        self.events.append({
            "kind": "pageerror",
            "text": (getattr(error, "stack", None) or str(error))[:800],
            "url": "",
            "step": self.step,
            "phase": self.phase,
        })

    def on_response(self, response):
        try:
            path = urlparse(response.url).path
        except ValueError:
            path = ""
        item = {
            "kind": "http",
            "status": response.status,
            "method": response.request.method,
            "url": response.url,
            "path": path,
            "step": self.step,
            "phase": self.phase,
        }
        self.responses.append(item)
        if response.status >= 400:
            self.events.append(dict(item))

    def attribute(self, event, index):
        """返回 (处置, 原因)。处置：allow / fail / info。"""
        kind = event["kind"]
        phase = event.get("phase", "post-login")
        path = event.get("path") or urlparse(event.get("url", "")).path
        if kind == "http":
            if event["status"] == 404 and (path == "/pm" or path.startswith("/pm/")):
                return "fail", "/pm 路由出现 404（本次修复目标，必须为 0）"
            if phase == "pre-login" and event["status"] == 401 and path == "/api/system/sys-menu/navigation":
                return "allow", "已知：未登录阶段 GET /api/system/sys-menu/navigation 401"
            if phase == "pre-login" and path == "/login" and event["status"] in (401, 403):
                return "allow", "已知：未登录跳转 /login（401/403）"
            return "fail", "未预期的 HTTP>=400"
        if kind == "pageerror":
            return "fail", "未捕获的页面异常"
        if kind == "console":
            level = event.get("level", "")
            text = event.get("text", "")
            if level == "warning":
                return "info", "console.warning（已记录，不阻断）"
            if level != "error":
                return "info", "console.%s" % level
            if phase == "pre-login" and "401" in text and ("Failed to load resource" in text or "Request failed" in text):
                allowed_nav = sum(
                    1 for prior in self.events[:index]
                    if prior["kind"] == "http" and prior.get("phase") == "pre-login"
                    and prior.get("status") == 401 and prior.get("path") == "/api/system/sys-menu/navigation"
                )
                used = sum(
                    1 for prior in self.events[:index]
                    if prior["kind"] == "console" and prior.get("level") == "error"
                    and prior.get("phase") == "pre-login" and "401" in prior.get("text", "")
                    and ("Failed to load resource" in prior.get("text", "") or "Request failed" in prior.get("text", ""))
                )
                if used < allowed_nav:
                    return "allow", "已知：未登录阶段导航接口 401 派生的资源加载失败（对应 /api/system/sys-menu/navigation 401）"
                return "fail", "console.error 401 未关联到已知的未登录导航接口 401"
            return "fail", "未预期的 console.error"
        return "info", "其他"

    # ---------- 断言与输出 ----------

    def check(self, name, detail=""):
        self.checks.append({"name": name, "ok": True, "detail": detail})
        print("PASS | %s%s" % (name, (" | " + detail) if detail else ""), flush=True)

    def fail(self, name, reason):
        self.failures.append((name, reason))
        self.checks.append({"name": name, "ok": False, "detail": reason})
        print("FAIL | %s | %s" % (name, reason), flush=True)

    def skip(self, name, reason):
        self.skips.append((name, reason))
        print("SKIP | %s | %s" % (name, reason), flush=True)

    def settle(self, page):
        try:
            page.wait_for_load_state("networkidle", timeout=8000)
        except PlaywrightTimeoutError:
            pass
        page.wait_for_timeout(400)

    def screenshot(self, page, name):
        if not self.screenshot_dir:
            return ""
        os.makedirs(self.screenshot_dir, exist_ok=True)
        path = os.path.join(self.screenshot_dir, name + ".png")
        page.screenshot(path=path, full_page=False)
        return path

    def assert_heading(self, page, marker):
        # 旧列表页使用 h1；Linear 工作区视图（PmViewHead / 项目概览）使用 h3
        try:
            page.locator("h1, h2, h3").filter(has_text=marker).first.wait_for(state="visible", timeout=self.timeout_ms)
        except PlaywrightTimeoutError:
            if page.get_by_text("未授权访问").count() > 0:
                raise AssertionError("页面显示「未授权访问」（冒烟账号缺少权限码）")
            raise AssertionError("未渲染预期页面标题「%s」，当前 URL=%s" % (marker, page.url))

    def navigate(self, page, path, marker):
        self.step = path
        response = page.goto(self.base_url + path, wait_until="domcontentloaded", timeout=self.timeout_ms)
        status = response.status if response is not None else 0
        if status >= 400:
            raise AssertionError("HTTP %s" % status)
        self.assert_heading(page, marker)
        self.settle(page)
        if page.get_by_text("未授权访问").count() > 0:
            raise AssertionError("页面显示「未授权访问」")

    def wait_for_entry_or_empty(self, page, visible_locator, empty_marker):
        """等待列表行或空态文案出现，返回 (locator_or_None, is_empty)。

        两者都未出现时返回 (None, False)，由调用方判为加载失败而非静默跳过。
        """
        deadline = time.monotonic() + self.timeout_ms / 1000.0
        while True:
            if visible_locator.is_visible():
                return visible_locator, False
            if page.get_by_text(empty_marker, exact=True).count() > 0:
                return None, True
            if time.monotonic() >= deadline:
                return None, False
            page.wait_for_timeout(200)

    def open_first_project_overview(self, page):
        """进入第一个可见项目的工作区概览；返回 False 表示确认测试库无项目。

        项目列表已按规范将行操作收敛为标准 ActionMenu（DropdownMenu），
        「进入工作区」需先展开行内菜单再点选菜单项。
        """
        entry, is_empty = self.wait_for_entry_or_empty(
            page, page.locator('tbody button[aria-haspopup="menu"]').first, "暂无数据"
        )
        if is_empty:
            return False
        if entry is None:
            raise AssertionError("项目列表未出现行操作菜单，且未显示「暂无数据」（可能加载异常或超时）")
        entry.click()
        workspace_item = page.get_by_role("menuitem", name="进入工作区").first
        workspace_item.wait_for(state="visible", timeout=self.timeout_ms)
        workspace_item.click()
        page.wait_for_url(
            lambda url: re.match(r"^/pm/project/[^/]+/overview$", urlparse(url).path) is not None,
            timeout=self.timeout_ms,
        )
        page.get_by_text("近 7 天完成趋势").wait_for(state="visible", timeout=self.timeout_ms)
        return True

    # ---------- 冒烟主流程 ----------

    def run(self, page, login_name, password):
        self.step = "登录"
        page.goto(self.base_url + "/login", wait_until="domcontentloaded", timeout=self.timeout_ms)
        login_input = page.locator('input[name="loginName"], input[placeholder="请输入登录名"]').first
        login_input.wait_for(state="visible", timeout=self.timeout_ms)
        password_input = page.locator('input[type="password"]').first
        login_input.fill(login_name)
        password_input.fill(password)
        page.locator('button[type="submit"]').first.click()
        try:
            page.wait_for_url(lambda url: "/login" not in url, timeout=self.timeout_ms)
        except PlaywrightTimeoutError:
            raise AssertionError("登录后仍停留在 /login（可能是凭据错误或账号被要求强制改密）")
        self.phase = "post-login"
        self.settle(page)
        if page.get_by_text("未授权访问").count() > 0 and (
                self.bot_mode or self.allow_unauthorized_landing) and urlparse(page.url).path == "/dashboard":
            self.check("登录首落 default_path=/dashboard 显示「未授权访问」（v4 预期，无首个可达菜单兜底）",
                       urlparse(page.url).path)
            self.step = "应用切换器进入项目管理"
            page.get_by_role("button", name=re.compile("切换应用")).first.click(timeout=self.timeout_ms)
            page.get_by_role("menuitem", name=re.compile("项目管理")).first.click(timeout=self.timeout_ms)
            page.wait_for_url(lambda url: urlparse(url).path == "/pm/project", timeout=self.timeout_ms)
            self.assert_heading(page, "全部项目")
            self.check("应用切换器跳转 pm-workspace.default_path=/pm/project")
        elif page.get_by_text("未授权访问").count() > 0 or "/login" in page.url:
            raise AssertionError("登录后状态异常，当前 URL=%s" % page.url)
        else:
            self.check("登录成功并离开 /login", urlparse(page.url).path)

        # 1) 覆盖仪表盘、系统管理、文件、运维、API 密钥、Linear 风格 PM 四页
        use_bot_pages = self.bot_mode or self.allow_unauthorized_landing
        if use_bot_pages:
            for path, marker in ADMIN_ONLY_PAGES:
                self.skip("%s 渲染正常（%s）" % (path, marker), "v4 bot/低权限口径：后台菜单未授权，由 RoutePermissionGuard 显示未授权页")
        pm_page_paths = {path for path, _ in PAGES if path.startswith("/pm/")}
        for path, marker in (BOT_PAGES if use_bot_pages else PAGES):
            try:
                self.navigate(page, path, marker)
                self.check("%s 渲染正常（%s）" % (path, marker), "HTTP<400")
                if path in pm_page_paths:
                    self.screenshot(page, "pm" + path.replace("/", "-"))
                elif path == "/api-key":
                    self.screenshot(page, "api-key")
            except Exception as exc:  # noqa: BLE001 - 汇总全部页面结果后统一退出
                self.fail("%s 渲染正常（%s）" % (path, marker), str(exc))

        # 2) /pm 父路由：RSC 预取、直接访问、侧栏高亮、返回导航、旧路由重定向
        try:
            self.step = "/pm/project（侧栏固定入口高亮）"
            self.navigate(page, "/pm/project", "全部项目")
            highlight = page.evaluate(
                """() => {
                  const nav = document.querySelector('nav[aria-label="项目管理菜单"]');
                  const pick = (href) => nav ? nav.querySelector('a[href="' + href + '"]') : null;
                  const all = pick('/pm/project');
                  const inbox = pick('/pm/inbox');
                  return {
                    all: all ? all.className : '',
                    inbox: inbox ? inbox.className : '',
                  };
                }"""
            )
            if "text-primary" not in highlight["all"] or "bg-primary/10" not in highlight["all"]:
                raise AssertionError("侧栏「全部项目」未高亮: %s" % highlight["all"])
            if "bg-primary/10" in highlight["inbox"]:
                raise AssertionError("非当前入口「收件箱」不应高亮: %s" % highlight["inbox"])
            self.check("Linear 侧栏固定入口高亮正确（全部项目 bg-primary/10）")
        except Exception as exc:  # noqa: BLE001
            self.fail("Linear 侧栏固定入口高亮正确（全部项目 bg-primary/10）", str(exc))

        try:
            self.step = "/pm?_rsc=1（RSC 预取）"
            rsc = page.evaluate(
                """async () => {
                  const rsc = await fetch('/pm?_rsc=1', { credentials: 'include', headers: { RSC: '1' } });
                  const rscBody = await rsc.text();
                  const plain = await fetch('/pm', { credentials: 'include' });
                  return {
                    rsc: { status: rsc.status, url: rsc.url, redirected: rsc.redirected, body: rscBody.slice(0, 20000) },
                    plain: { status: plain.status, url: plain.url, redirected: plain.redirected },
                  };
                }"""
            )
            if rsc["rsc"]["status"] >= 400:
                raise AssertionError("GET /pm?_rsc=1 返回 HTTP %s" % rsc["rsc"]["status"])
            if rsc["plain"]["status"] >= 400:
                raise AssertionError("GET /pm 返回 HTTP %s" % rsc["plain"]["status"])
            rsc_body = rsc["rsc"].get("body", "")
            rsc_redirects = (
                urlparse(rsc["rsc"]["url"]).path == "/pm/project"
                or ("NEXT_REDIRECT" in rsc_body and "/pm/project" in rsc_body)
            )
            if not rsc_redirects:
                raise AssertionError("GET /pm?_rsc=1 响应未包含 /pm/project 重定向（RSC 预取将无法跳转）")
            self.check(
                "GET /pm 与 /pm?_rsc=1 均非 404，RSC 预取载荷含 /pm/project 重定向",
                "rsc=%s plain=%s" % (rsc["rsc"]["status"], rsc["plain"]["status"]),
            )
        except Exception as exc:  # noqa: BLE001
            self.fail("GET /pm 与 /pm?_rsc=1 均非 404，RSC 预取载荷含 /pm/project 重定向", str(exc))

        try:
            self.step = "直接访问 /pm"
            page.goto(self.base_url + "/pm", wait_until="domcontentloaded", timeout=self.timeout_ms)
            page.wait_for_url(lambda url: urlparse(url).path == "/pm/project", timeout=self.timeout_ms)
            self.assert_heading(page, "全部项目")
            self.settle(page)
            self.check("直接访问 /pm 重定向到 /pm/project 并正常渲染")
        except Exception as exc:  # noqa: BLE001
            self.fail("直接访问 /pm 重定向到 /pm/project 并正常渲染", str(exc))

        try:
            self.step = "旧 /pm/task 兼容重定向"
            page.goto(self.base_url + "/pm/task", wait_until="domcontentloaded", timeout=self.timeout_ms)
            page.wait_for_url(lambda url: urlparse(url).path == "/pm/project", timeout=self.timeout_ms)
            self.assert_heading(page, "全部项目")
            self.settle(page)
            self.check("旧 /pm/task 重定向到 /pm/project 并正常渲染")
        except Exception as exc:  # noqa: BLE001
            self.fail("旧 /pm/task 重定向到 /pm/project 并正常渲染", str(exc))

        try:
            self.step = "侧栏入口点击与返回导航"
            self.navigate(page, "/pm/bad-case", "Bad Case")
            link = page.locator('nav[aria-label="项目管理菜单"] a[href="/pm/project"]').first
            link.wait_for(state="visible", timeout=self.timeout_ms)
            link.click()
            page.wait_for_url(lambda url: urlparse(url).path == "/pm/project", timeout=self.timeout_ms)
            self.assert_heading(page, "全部项目")
            self.settle(page)
            page.go_back(wait_until="domcontentloaded", timeout=self.timeout_ms)
            page.wait_for_timeout(800)
            if urlparse(page.url).path != "/pm/bad-case":
                raise AssertionError("返回导航落到 %s，预期 /pm/bad-case" % urlparse(page.url).path)
            self.assert_heading(page, "Bad Case")
            self.settle(page)
            self.check("侧栏「全部项目」点击直达项目列表，返回可回到 Bad Case 页")
        except Exception as exc:  # noqa: BLE001
            self.fail("侧栏「全部项目」点击直达项目列表，返回可回到 Bad Case 页", str(exc))

        # 3) 项目工作区二级菜单高亮 + 任务详情弹窗与 4 个标签
        try:
            self.step = "项目工作区侧栏高亮"
            self.navigate(page, "/pm/project", "全部项目")
            if not self.open_first_project_overview(page):
                self.skip("项目工作区侧栏高亮正确（父级 bg-primary/5 + 概览 bg-primary/10）", TASK_DETAIL_EMPTY_REASON)
            else:
                highlight = page.evaluate(
                    """() => {
                      const nav = document.querySelector('nav[aria-label="项目管理菜单"]');
                      const buttons = nav ? Array.from(nav.querySelectorAll('button')) : [];
                      const activeProject = buttons.find(
                        (btn) => btn.getAttribute('aria-expanded') === 'true' && btn.className.includes('bg-primary/5')
                      );
                      const links = activeProject && activeProject.parentElement
                        ? Array.from(activeProject.parentElement.querySelectorAll('a')) : [];
                      const activeSub = links.find((link) => link.className.includes('bg-primary/10'));
                      return {
                        parent: activeProject ? activeProject.className : '',
                        sub: activeSub ? activeSub.className : '',
                      };
                    }"""
                )
                if "text-primary" not in highlight["parent"] or "bg-primary/5" not in highlight["parent"]:
                    raise AssertionError("侧栏当前项目未高亮: %s" % highlight["parent"])
                if "text-primary" not in highlight["sub"] or "bg-primary/10" not in highlight["sub"]:
                    raise AssertionError("侧栏当前项目二级菜单未高亮: %s" % highlight["sub"])
                self.check("项目工作区侧栏高亮正确（父级 bg-primary/5 + 概览 bg-primary/10）")
        except Exception as exc:  # noqa: BLE001
            self.fail("项目工作区侧栏高亮正确（父级 bg-primary/5 + 概览 bg-primary/10）", str(exc))

        try:
            self.step = "项目工作区看板与独立任务详情页"
            self.navigate(page, "/pm/project", "全部项目")
            if not self.open_first_project_overview(page):
                self.skip(TASK_DETAIL_CHECK_NAME, TASK_DETAIL_EMPTY_REASON)
                return
            board_link = page.locator('nav[aria-label="项目管理菜单"] a[href$="/board"]').first
            board_link.wait_for(state="visible", timeout=self.timeout_ms)
            board_link.click()
            page.wait_for_url(
                lambda url: re.match(r"^/pm/project/[^/]+/board$", urlparse(url).path) is not None,
                timeout=self.timeout_ms,
            )
            page.get_by_role("heading", name=re.compile("看板")).first.wait_for(
                state="visible", timeout=self.timeout_ms
            )
            self.settle(page)
            if page.locator("[data-status]").count() < 1:
                raise AssertionError("看板未渲染任何状态列（应来自项目状态字典）")
            if page.get_by_role("button", name=re.compile("新建任务")).count() != 1:
                raise AssertionError("看板「新建任务」入口应仅顶栏 1 个")
            if page.locator('[data-status] button:has-text("新建")').count() != 0:
                raise AssertionError("看板列内不应出现新建任务入口")
            priority_nodes = page.locator('[title^="priority "]')
            if priority_nodes.count() < 1:
                raise AssertionError("看板卡片未展示纯文本优先级标签")
            priority_labels = priority_nodes.evaluate_all(
                "(els) => els.map((el) => (el.textContent || '').trim())"
            )
            if any(label not in PRIORITY_LABELS for label in priority_labels):
                raise AssertionError("看板优先级标签文本不在预期集合内: %s" % priority_labels)
            card = page.locator('a[href^="/pm/task/"]').first
            try:
                card.wait_for(state="visible", timeout=8000)
            except PlaywrightTimeoutError:
                self.skip(TASK_DETAIL_CHECK_NAME, TASK_DETAIL_EMPTY_REASON)
                return
            self.screenshot(page, "pm-board")
            card.click()
            page.wait_for_url(
                lambda url: re.match(r"^/pm/task/[^/]+$", urlparse(url).path) is not None,
                timeout=self.timeout_ms,
            )
            self.settle(page)
            for section in TASK_DETAIL_SECTIONS:
                page.get_by_text(section, exact=True).first.wait_for(state="visible", timeout=5000)
            page.get_by_text("任务上下文包", exact=True).first.wait_for(state="visible", timeout=5000)
            detail_priority = page.locator('[title^="priority "]').first
            detail_priority.wait_for(state="visible", timeout=5000)
            if (detail_priority.text_content() or "").strip() not in PRIORITY_LABELS:
                raise AssertionError("详情页优先级标签文本异常: %s" % detail_priority.text_content())
            page.get_by_role("button", name="复制任务链接").first.click()
            page.get_by_text("任务链接已复制").first.wait_for(state="visible", timeout=5000)
            self.screenshot(page, "pm-task-detail")
            self.check(TASK_DETAIL_CHECK_NAME, "看板列/新建入口/优先级标签 + 详情页区块/上下文包/复制降级")
        except Exception as exc:  # noqa: BLE001
            self.fail(TASK_DETAIL_CHECK_NAME, str(exc))

    def finish(self, page):
        # 等待末轮异步请求收尾
        try:
            page.wait_for_load_state("networkidle", timeout=5000)
        except PlaywrightTimeoutError:
            pass

        print("\n== 控制台/网络逐条归因 ==")
        counts = {"allow": 0, "fail": 0, "info": 0}
        if not self.events:
            print("（无 console warning/error、pageerror 或 HTTP>=400 事件）")
        for index, event in enumerate(self.events):
            disposition, reason = self.attribute(event, index)
            counts[disposition] += 1
            if event["kind"] == "http":
                row = "HTTP %s %s %s" % (event["status"], event.get("method", ""), event.get("url", ""))
            elif event["kind"] == "pageerror":
                row = "pageerror: %s" % event.get("text", "").replace("\n", " ")
            else:
                row = "console.%s: %s" % (event.get("level", ""), event.get("text", "").replace("\n", " "))
            tag = {"allow": "允许", "fail": "故障", "info": "提示"}[disposition]
            print("[%s] [%s] %s | %s" % (tag, event.get("step", ""), row[:400], reason))
            if disposition == "fail":
                self.failures.append(("事件归因", row[:400]))

        # 额外硬断言：整个会话内 /pm 与 /pm?_rsc=1 不得出现 404
        pm_404 = [
            r for r in self.responses
            if r["status"] == 404 and (r["path"] == "/pm" or r["path"].startswith("/pm/"))
        ]
        if pm_404:
            for item in pm_404:
                self.failures.append(("事件归因", "/pm 出现 404: %s" % item["url"]))
            print("[故障] /pm 404 共 %d 条: %s" % (len(pm_404), ", ".join(i["url"] for i in pm_404)))

        print("\n== 冒烟结果 ==")
        passed = sum(1 for c in self.checks if c["ok"])
        print("检查项: 通过 %d、跳过 %d / 共 %d；事件归因: 允许 %d、提示 %d、故障 %d" % (
            passed, len(self.skips), len(self.checks) + len(self.skips),
            counts["allow"], counts["info"], counts["fail"]))
        if self.failures:
            print("失败项:")
            for name, reason in self.failures:
                print("  - %s: %s" % (name, reason))
            return 1
        print("无失败（跳过 %d 项）" % len(self.skips) if self.skips else "全部通过")
        return 0


def main():
    args = parse_args()
    login_name, password, base_from_file, bot_mode = load_credentials(args.credentials, args.bot)
    base_url = args.base_url or base_from_file
    if not base_url:
        raise SystemExit("缺少 --base-url（或凭据文件 BASE_URL / RUAN_SMOKE_BASE_URL）")

    runner = SmokeRunner(base_url, args.timeout_ms, args.screenshot_dir,
                         bot_mode=bot_mode, allow_unauthorized_landing=args.allow_unauthorized_landing)
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=not args.headed)
        context = browser.new_context(viewport=VIEWPORT, device_scale_factor=1)
        page = context.new_page()
        page.on("console", runner.on_console)
        page.on("pageerror", runner.on_pageerror)
        page.on("response", runner.on_response)
        exit_code = 1
        try:
            try:
                runner.run(page, login_name, password)
            except Exception as exc:  # noqa: BLE001 - 登录等阻断性失败
                runner.fail("冒烟主流程", str(exc))
            exit_code = runner.finish(page)
        finally:
            context.close()
            browser.close()
    sys.exit(exit_code)


if __name__ == "__main__":
    main()
