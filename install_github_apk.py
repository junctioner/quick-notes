
import argparse
import os
import re
import subprocess
import sys
from pathlib import Path

import requests


DEFAULT_REPO = "junctioner/quick-notes"
DEFAULT_RELEASE_ASSET = "app-debug.apk"
API_BASE = "https://api.github.com"


def log(message):
    print(f"\n[INFO] {message}")


def fail(message):
    print(f"\n[ERROR] {message}")
    sys.exit(1)


def create_session(use_token=False):
    session = requests.Session()
    session.headers.update({
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
    })

    if use_token:
        token = os.environ.get("GITHUB_TOKEN")

        if not token:
            fail(
                "已指定 --use-token，但没有找到 GITHUB_TOKEN 环境变量。"
            )

        session.headers["Authorization"] = f"Bearer {token}"
        log("访问方式：GitHub Token")

    else:
        log("访问方式：匿名访问")

    return session

def github_get(session, url, params=None):
    response = session.get(url, params=params, timeout=60)
    if response.status_code == 404:
        fail("GitHub 资源不存在，或当前 Token 无权访问。")
    if response.status_code == 401:
        fail("GitHub Token 无效或已过期。")
    if response.status_code == 403:
        fail("GitHub API 访问受限，请检查权限或 API 限额。")
    response.raise_for_status()
    return response


def find_run(session, repo, run_number=None, run_id=None):
    if run_id:
        log(f"查询 Actions Run ID：{run_id}")
        url = f"{API_BASE}/repos/{repo}/actions/runs/{run_id}"
        return github_get(session, url).json()

    log(f"查询 Actions 构建编号：#{run_number}")

    url = f"{API_BASE}/repos/{repo}/actions/runs"
    page = 1

    while page <= 10:
        data = github_get(
            session,
            url,
            params={"per_page": 100, "page": page}
        ).json()

        runs = data.get("workflow_runs", [])

        for run in runs:
            if run.get("run_number") == run_number:
                return run

        if len(runs) < 100:
            break

        page += 1

    fail(f"没有找到构建编号 #{run_number}。")


def find_release_asset(session, repo, run_number, asset_name):
    tag = f"build-{run_number}"
    log(f"查找 GitHub Release：{tag}")

    url = f"{API_BASE}/repos/{repo}/releases/tags/{tag}"
    response = session.get(url, timeout=60)

    if response.status_code == 404:
        fail(
            f"没有找到 Release：{tag}。"
            "请确认该构建由新版 workflow 运行、构建成功，"
            "且不是 Pull Request 构建。"
        )

    if response.status_code == 401:
        fail("查询 Release 时认证失败，请检查 Token。")

    if response.status_code == 403:
        fail("查询 Release 被拒绝，请检查 API 限额或 Token 权限。")

    response.raise_for_status()
    release = response.json()

    if release.get("draft"):
        fail(f"Release {tag} 仍是草稿，不能下载。")

    matches = [
        asset for asset in release.get("assets", [])
        if asset.get("name") == asset_name
    ]

    if not matches:
        available = [
            asset.get("name") for asset in release.get("assets", [])
        ]
        fail(
            f"Release {tag} 中没有找到文件：{asset_name}\n"
            f"当前附件：{available}"
        )

    if len(matches) != 1:
        fail(f"Release {tag} 中存在多个同名附件，无法确定下载目标。")

    return matches[0]


def download_release_asset(asset, output_dir):
    download_url = asset.get("browser_download_url")
    asset_name = asset.get("name")

    if not download_url or not asset_name:
        fail("Release 附件缺少有效的下载地址或文件名。")

    log(f"正在匿名下载 Release 附件：{asset_name}")

    # 使用独立的匿名请求，不向 Release 资产存储服务器发送 GitHub Token。
    response = requests.get(
        download_url,
        stream=True,
        timeout=180
    )

    try:
        response.raise_for_status()
        output_dir.mkdir(parents=True, exist_ok=True)
        apk_path = output_dir / Path(asset_name).name

        with open(apk_path, "wb") as file:
            for chunk in response.iter_content(chunk_size=1024 * 1024):
                if chunk:
                    file.write(chunk)

    finally:
        response.close()

    if not apk_path.is_file() or apk_path.stat().st_size == 0:
        fail("Release 附件下载后为空文件。")

    log(f"APK 下载完成：{apk_path}")
    return apk_path


def get_adb_devices(adb_path):
    log("检查 ADB 设备...")

    try:
        result = subprocess.run(
            [adb_path, "devices"],
            capture_output=True,
            text=True,
            timeout=30
        )
    except FileNotFoundError:
        fail("找不到 adb，请安装 Android Platform Tools 并配置 PATH。")

    if result.returncode != 0:
        fail(result.stderr.strip() or "ADB 执行失败。")

    devices = []

    for line in result.stdout.splitlines()[1:]:
        parts = line.strip().split()
        if len(parts) >= 2 and parts[1] == "device":
            devices.append(parts[0])

    return devices


def install_apk(adb_path, apk_path, serial=None):
    devices = get_adb_devices(adb_path)

    if not devices:
        fail("没有检测到已授权且在线的 Android 设备。")

    if serial:
        if serial not in devices:
            fail(f"指定设备 {serial} 不在线或未授权。")
        selected = serial
    elif len(devices) == 1:
        selected = devices[0]
    else:
        fail(
            "检测到多台设备，请使用 --serial 指定设备：\n"
            + "\n".join(devices)
        )

    log(f"准备安装到设备：{selected}")
    log(f"APK：{apk_path}")

    command = [
        adb_path,
        "-s", selected,
        "install",
        "-r",
        str(apk_path)
    ]

    result = subprocess.run(
        command,
        capture_output=True,
        text=True,
        timeout=180
    )

    if result.stdout:
        print(result.stdout)

    if result.stderr:
        print(result.stderr)

    if result.returncode != 0:
        fail(
            "APK 安装失败。请检查签名是否一致、"
            "设备空间和 Android 版本兼容性。"
        )

    log("APK 安装成功！")


def main():
    parser = argparse.ArgumentParser(
        description="下载指定 GitHub Actions 构建的 APK 并通过 ADB 安装"
    )

    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument(
        "--run-number",
        type=int,
        help="GitHub Actions 构建编号，例如 99"
    )
    group.add_argument(
        "--run-id",
        type=int,
        help="GitHub Actions Run ID，例如 47713909136"
    )

    parser.add_argument(
        "--repo",
        default=DEFAULT_REPO,
        help=f"GitHub 仓库，默认 {DEFAULT_REPO}"
    )
    parser.add_argument(
        "--asset",
        default=DEFAULT_RELEASE_ASSET,
        help=f"GitHub Release 附件名称，默认 {DEFAULT_RELEASE_ASSET}"
    )
    parser.add_argument(
        "--serial",
        help="ADB 设备序列号，多台设备时需要指定"
    )
    parser.add_argument(
        "--adb-path",
        default="adb",
        help="ADB 可执行文件路径，默认 adb"
    )
    parser.add_argument(
        "--output-dir",
        default="build_apk",
        help="APK 下载目录，默认 build_apk"
    )
    parser.add_argument(
        "--use-token",
        action="store_true",
        help="使用 GITHUB_TOKEN 环境变量进行身份验证，默认匿名访问"
    )
    args = parser.parse_args()

    if not re.fullmatch(r"[^/\s]+/[^/\s]+", args.repo):
        fail("仓库格式错误，应为 owner/repository。")

    output_dir = Path(args.output_dir).resolve()
    session = create_session(use_token=args.use_token)

    try:
        run = find_run(
            session,
            args.repo,
            run_number=args.run_number,
            run_id=args.run_id
        )

        log(f"构建编号：#{run.get('run_number')}")
        log(f"Run ID：{run.get('id')}")
        log(f"构建状态：{run.get('status')}")
        log(f"构建结果：{run.get('conclusion')}")

        if run.get("status") != "completed":
            fail("该次构建尚未完成，暂不下载和安装。")

        if run.get("conclusion") != "success":
            fail("该次构建未成功，暂不下载和安装。")

        release_asset = find_release_asset(
            session,
            args.repo,
            run["run_number"],
            args.asset
        )

        apk_path = download_release_asset(
            release_asset,
            output_dir
        )

        install_apk(
            args.adb_path,
            apk_path,
            args.serial
        )

        print("\n================================")
        print("全部完成：APK 下载并安装成功")
        print(f"APK 文件：{apk_path}")
        print("================================")

    except requests.RequestException as error:
        fail(f"网络或 GitHub API 请求失败：{error}")
    except subprocess.TimeoutExpired:
        fail("操作超时，请检查网络或 ADB 设备状态。")


if __name__ == "__main__":
    main()
