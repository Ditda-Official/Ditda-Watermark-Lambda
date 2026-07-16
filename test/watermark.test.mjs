import { describe, expect, it } from 'vitest';
import sharp from 'sharp';
import { createWatermarkedPreview, ERROR_CODES } from '../src/watermark.mjs';

async function pngBuffer(width, height) {
    return sharp({
        create: { width, height, channels: 3, background: { r: 40, g: 40, b: 40 } },
    }).png().toBuffer();
}

describe('createWatermarkedPreview', () => {
    it('목표보다 큰 이미지는 긴 변이 목표 크기로 축소된다', async () => {
        const result = await createWatermarkedPreview(await pngBuffer(3200, 2400));

        const meta = await sharp(result).metadata();
        expect(meta.width).toBe(1600);
        expect(meta.height).toBe(1200);
        expect(meta.format).toBe('png');
    });

    it('목표보다 작은 이미지는 축소 없이 처리된다', async () => {
        const result = await createWatermarkedPreview(await pngBuffer(800, 600));

        const meta = await sharp(result).metadata();
        expect(meta.width).toBe(800);
        expect(meta.height).toBe(600);
    });

    it('이미지가 아닌 입력은 IMAGE_NOT_READABLE 오류가 발생한다', async () => {
        const fake = Buffer.from('this is not an image');

        await expect(createWatermarkedPreview(fake)).rejects.toMatchObject({
            code: ERROR_CODES.IMAGE_NOT_READABLE,
        });
    });

    it('픽셀 제한 초과 시 IMAGE_RESOLUTION_EXCEEDED 오류가 발생한다', async () => {
        const input = await pngBuffer(200, 200); // 40,000 px

        await expect(createWatermarkedPreview(input, { maxPixels: 10_000 }))
            .rejects.toMatchObject({ code: ERROR_CODES.IMAGE_RESOLUTION_EXCEEDED });
    });

    it('워터마크가 실제로 픽셀을 변경한다', async () => {
        const plain = await pngBuffer(800, 600);
        const result = await createWatermarkedPreview(plain);

        const before = await sharp(plain).raw().toBuffer();
        const after = await sharp(result).raw().toBuffer();
        expect(Buffer.compare(before, after)).not.toBe(0);
    });
});