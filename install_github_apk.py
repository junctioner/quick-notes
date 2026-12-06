
import argparse
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

import requests


DEFAULT_REPO = "junctioner/quick-notes"
DEFAULT_ARTIFACT = "quick-notes-debug-apk"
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


def get_artifact(session, repo, run_id, artifact_name):
    log(f"查找 Artifact：{artifact_name}")

    url = f"{API_BASE}/repos/{repo}/actions/runs/{run_id}/artifacts"
    data = github_get(
        session,
        url,
        params={"per_page": 100}
    ).json()

    matches = [
        item for item in data.get("artifacts", [])
        if item.get("name") == artifact_name
        and not item.get("expired", False)
    ]

    if not matches:
        available = [
            item.get("name")
            for item in data.get("artifacts", [])
        ]
        fail(
            f"没有找到可用 Artifact：{artifact_name}\n"
            f"当前构建的 Artifact：{available}"
        )

    if len(matches) > 1:
        fail("发现多个同名 Artifact，无法确定要下载哪一个。")

    return matches[0]


def download_artifact(session, repo, artifact_id, output_dir):
    log("正在请求 GitHub Artifact 下载地址...")

    url = (
        f"{API_BASE}/repos/{repo}/actions/artifacts/"
        f"{artifact_id}/zip"
    )

    # 先请求 GitHub API，但不自动跟随重定向。
    # GitHub 通常会返回 302，并在 Location 中提供临时下载地址。
    response = session.get(
        url,
        allow_redirects=False,
        timeout=60
    )

    if response.status_code == 401:
        details = response.text[:2000]
        fail(
            "GitHub 拒绝访问 Artifact（HTTP 401）。"
            "请确认仓库公开状态；如果使用 --use-token，"
            "请检查 Token 是否有效且具有 Actions: Read 权限。"
            f"\nGitHub 返回信息：{details}"
        )

    if response.status_code == 403:
        details = response.text[:2000]
        fail(
            "GitHub 禁止访问 Artifact（HTTP 403），"
            "可能是 Token 权限不足或 API 限额已用尽。"
            f"\nGitHub 返回信息：{details}"
        )

    if response.status_code == 404:
        fail("Artifact 不存在，或当前身份无权访问该 Artifact。")

    # 兼容 GitHub 返回重定向地址，以及直接返回 ZIP 内容的情况。
    if response.status_code in (301, 302, 303, 307, 308):
        download_url = response.headers.get("Location")
        response.close()

        if not download_url:
            fail("GitHub 返回了重定向，但没有提供下载地址。")

        log("已获取临时下载地址，正在下载 Artifact...")

        # 临时存储地址不需要 GitHub Token，避免将认证信息
        # 带到 GitHub 以外的下载主机。
        download_response = requests.get(
            download_url,
            stream=True,
            timeout=180
        )
    elif response.status_code == 200:
        # 某些响应可能直接返回 ZIP 文件。
        download_response = response
    else:
        details = response.text[:2000]
        status = response.status_code
        response.close()
        fail(
            f"获取 Artifact 下载地址失败（HTTP {status}）。"
            f"\nGitHub 返回信息：{details}"
        )

    try:
        download_response.raise_for_status()

        output_dir.mkdir(parents=True, exist_ok=True)
        zip_path = output_dir / "github-artifact.zip"

        with open(zip_path, "wb") as file:
            for chunk in download_response.iter_content(
                chunk_size=1024 * 1024
            ):
                if chunk:
                    file.write(chunk)

    finally:
        download_response.close()

    log(f"下载完成：{zip_path}")
    return zip_path


def extract_apk(zip_path, output_dir):
    log("正在检查 Artifact 并提取 APK...")

    try:
        with zipfile.ZipFile(zip_path, "r") as archive:
            apk_names = [
                name for name in archive.namelist()
                if name.lower().endswith(".apk")
                and not name.startswith("/")
                and ".." not in Path(name).parts
            ]

            if not apk_names:
                fail("Artifact 压缩包中没有 APK 文件。")

            if len(apk_names) != 1:
                fail(
                    "Artifact 中发现多个 APK，无法自动选择：\n"
                    + "\n".join(apk_names)
                )

            apk_name = apk_names[0]
            apk_path = output_dir / Path(apk_name).name

            with archive.open(apk_name) as source:
                with open(apk_path, "wb") as target:
                    while True:
                        chunk = source.read(1024 * 1024)
                        if not chunk:
                            break
                        target.write(chunk)

    except zipfile.BadZipFile:
        fail("下载的 Artifact 不是有效 ZIP 文件。")

    log(f"APK 已提取：{apk_path}")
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
        "--artifact",
        default=DEFAULT_ARTIFACT,
        help=f"Artifact 名称，默认 {DEFAULT_ARTIFACT}"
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

        artifact = get_artifact(
            session,
            args.repo,
            run["id"],
            args.artifact
        )

        zip_path = download_artifact(
            session,
            args.repo,
            artifact["id"],
            output_dir
        )

        apk_path = extract_apk(zip_path, output_dir)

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
