import { mkdtemp, readFile, rm, writeFile } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { stitch } from "@google/stitch-sdk";

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const projectId = process.env.STITCH_PROJECT_ID?.trim();
const apiKey = process.env.STITCH_API_KEY?.trim();

if (!apiKey) {
  throw new Error("Missing STITCH_API_KEY environment variable.");
}
if (!projectId) {
  throw new Error("Missing STITCH_PROJECT_ID environment variable.");
}

const includeDocs = process.env.INCLUDE_REFERENCE_DOCS !== "false";
const includeDesign = process.env.INCLUDE_DESIGN_ASSETS !== "false";

const referenceDocs = [
  "06-Stitch设计资料/01-Stitch页面索引.md",
  "06-Stitch设计资料/02-设计规范说明.md",
  "06-Stitch设计资料/03-页面与PRD对应表.md",
  "06-Stitch设计资料/04-MVP开发范围.md",
  "06-Stitch设计资料/05-设计验收报告.md",
];

const designAssets = [
  ...Array.from({ length: 9 }, (_, index) => {
    const page = "_" + (index + 1);
    return [
      "06-Stitch设计资料/design/" + page + "/code.html",
      "06-Stitch设计资料/design/" + page + "/screen.png",
    ];
  }).flat(),
  "06-Stitch设计资料/design/serene_note_canvas/DESIGN.md",
];

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function titleFor(filePath) {
  return filePath
    .replace(/^06-Stitch设计资料\//, "")
    .replace(/\/code\.html$/i, " · 页面 HTML")
    .replace(/\/screen\.png$/i, " · 页面截图")
    .replace(/\.md$/i, "");
}

async function uploadMarkdown(project, filePath, tempDir) {
  const markdown = await readFile(path.join(ROOT, filePath), "utf8");
  const title = titleFor(filePath);
  const html = [
    "<!doctype html>",
    '<html lang="zh-CN"><head><meta charset="utf-8">',
    '<meta name="viewport" content="width=device-width,initial-scale=1">',
    "<title>" + escapeHtml(title) + "</title>",
    "<style>",
    "body{font-family:Arial,sans-serif;margin:32px;color:#202124;line-height:1.65}",
    "main{max-width:1000px;margin:0 auto}",
    "pre{white-space:pre-wrap;overflow-wrap:anywhere;font:14px/1.7 ui-monospace,Consolas,monospace}",
    "</style></head><body><main><h1>" + escapeHtml(title) + "</h1><pre>",
    escapeHtml(markdown),
    "</pre></main></body></html>",
  ].join("");
  const htmlPath = path.join(tempDir, path.basename(filePath, ".md") + ".html");
  await writeFile(htmlPath, html, "utf8");
  const screens = await project.upload(htmlPath, { title });
  return screens;
}

async function main() {
  const project = stitch.project(projectId);
  const files = [
    ...(includeDocs ? referenceDocs : []),
    ...(includeDesign ? designAssets : []),
  ];
  const tempDir = await mkdtemp(path.join(os.tmpdir(), "quick-notes-stitch-"));
  const failures = [];

  console.log("Target Stitch project ID:", projectId);
  console.log("Files selected:", files.length);

  try {
    for (let index = 0; index < files.length; index++) {
      const filePath = files[index];
      const absolutePath = path.join(ROOT, filePath);
      try {
        const screens = filePath.toLowerCase().endsWith(".md")
          ? await uploadMarkdown(project, filePath, tempDir)
          : await project.upload(absolutePath, { title: titleFor(filePath) });
        const ids = screens.map((screen) => screen.id).filter(Boolean).join(", ");
        console.log(
          "[" + (index + 1) + "/" + files.length + "] OK " + filePath +
          (ids ? " -> screen " + ids : "")
        );
      } catch (error) {
        const message = error instanceof Error ? error.message : String(error);
        failures.push({ filePath, message });
        console.error("[" + (index + 1) + "/" + files.length + "] FAILED " + filePath + ": " + message);
      }
    }
  } finally {
    await rm(tempDir, { recursive: true, force: true });
  }

  console.log("Upload finished:", files.length - failures.length, "succeeded;", failures.length, "failed.");
  if (failures.length) process.exitCode = 1;
}

main().catch((error) => {
  console.error(error instanceof Error ? error.message : String(error));
  process.exitCode = 1;
});
