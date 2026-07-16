import { readdir, readFile, writeFile, mkdir } from 'node:fs/promises';
import path from 'node:path';
import { createWatermarkedPreview } from '../src/watermark.mjs';

const inputDir = process.argv[2] ?? '/Users/jong/Desktop/watermark-test';
const outputDir = path.join(inputDir, 'out');
await mkdir(outputDir, { recursive: true });

const files = (await readdir(inputDir)).filter((f) => /\.(png|jpe?g)$/i.test(f)).sort();

let totalMs = 0;
for (const file of files) {
    const source = await readFile(path.join(inputDir, file));
    const start = performance.now();
    const result = await createWatermarkedPreview(source);
    const elapsed = performance.now() - start;
    totalMs += elapsed;

    const outName = file.replace(/\.[^.]+$/, '.png');
    await writeFile(path.join(outputDir, outName), result);
    console.log(`${file}: 원본 ${(source.length / 1024).toFixed(0)}KB -> 결과 ${(result.length / 1024).toFixed(0)}KB, ${elapsed.toFixed(0)}ms`);
}
console.log(`총 ${files.length}개 처리, ${totalMs.toFixed(0)}ms (평균 ${(totalMs / files.length || 0).toFixed(0)}ms)`);