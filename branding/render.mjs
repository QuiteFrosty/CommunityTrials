// Renders the branding sources to PNG with headless Chromium (Playwright).
// Usage: node branding/render.mjs [filter...]
// Needs Playwright with Chromium: a local install, or a global one via NODE_PATH.
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";
import path from "node:path";

const { chromium } = createRequire(import.meta.url)("playwright");

const here = path.dirname(fileURLToPath(import.meta.url));

// [source, output, width, height, transparent]
const jobs = [
  ["logo.svg", "icon.png", 512, 512, true],
  ["logo.svg", "icon-256.png", 256, 256, true],
  ["logo.svg", "icon-128.png", 128, 128, true],
  ["src/banner.html", "banner.png", 1280, 400, false],
  ["src/social-preview.html", "social-preview.png", 1280, 640, false],
  ["src/gallery-goal.html", "gallery/1-community-goal.png", 1920, 1080, false],
  ["src/gallery-quests.html", "gallery/2-side-quests.png", 1920, 1080, false],
  ["src/gallery-vote.html", "gallery/3-plugin-democracy.png", 1920, 1080, false],
  ["src/gallery-border.html", "gallery/4-world-border.png", 1920, 1080, false],
  ["src/gallery-admin.html", "gallery/5-admin-panel.png", 1920, 1080, false],
];

const only = process.argv.slice(2);
const browser = await chromium.launch();
try {
  for (const [src, out, width, height, transparent] of jobs) {
    if (only.length && !only.some((o) => src.includes(o) || out.includes(o))) continue;
    const page = await browser.newPage({ viewport: { width, height }, deviceScaleFactor: 1 });
    const url = pathToFileURL(path.join(here, src)).href;
    await page.goto(url, { waitUntil: "load" });
    if (src.endsWith(".svg")) {
      await page.evaluate(([w, h]) => {
        document.documentElement.setAttribute("width", String(w));
        document.documentElement.setAttribute("height", String(h));
      }, [width, height]);
    }
    await page.evaluate(() => document.fonts.ready);
    await page.screenshot({ path: path.join(here, out), omitBackground: transparent });
    await page.close();
    console.log(`rendered ${out} (${width}x${height})`);
  }
} finally {
  await browser.close();
}
