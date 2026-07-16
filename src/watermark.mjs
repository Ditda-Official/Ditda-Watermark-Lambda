import sharp from 'sharp';

const WATERMARK_TEXT = 'ditda';          // 워터마크 텍스트
const TARGET_LONG_SIDE = 1600;          // 출력물의 최대 길이
const MAX_PIXELS = 200_000_000;         // 이미지 픽셀 제한
const OPACITY = 0.25;                   // 워터마크 투명도
const ROTATION_DEGREES = -45;           // 워터마크 텍스트 기울기
const FONT_SIZE_RATIO = 32;             // 폰트 크기 (이미지 폭 대비 비율)
const WATERMARK_COLOR = '#F5F5F5';       // 폰트 색상 (White Smoke)
const FONT_FAMILY = 'LINE Seed Sans';    // 폰트 패밀리

const CHAR_WIDTH_RATIO = 0.6;           // 텍스트 가로 폭
const LINE_HEIGHT_RATIO = 1.2;          // 텍스트 세로 폭

export const ERROR_CODES = {
    IMAGE_NOT_READABLE: 'IMAGE_NOT_READABLE',
    IMAGE_RESOLUTION_EXCEEDED: 'IMAGE_RESOLUTION_EXCEEDED'
};

export class ImageProcessingError extends Error {
    constructor(code, message) {
        super(message);
        this.code = code;
    }
}

export async function createWatermarkedPreview(inputBuffer, {maxPixels = MAX_PIXELS} = {}) {

    // 1. 메타데이터 검증
    let metadata;
    try {
        metadata = await sharp(inputBuffer).metadata();
    } catch {
        throw new ImageProcessingError(ERROR_CODES.IMAGE_NOT_READABLE, '이미지 파일을 읽을 수 없습니다.');
    }
    // 크기를 알 수 없는 이미지는 읽을 수 없는 것으로 간주
    if (!metadata.width || !metadata.height) {
        throw new ImageProcessingError(ERROR_CODES.IMAGE_NOT_READABLE, '이미지 파일을 읽을 수 없습니다.');
    }
    if (metadata.width * metadata.height > maxPixels) {
        throw new ImageProcessingError(ERROR_CODES.IMAGE_RESOLUTION_EXCEEDED, '이미지 해상도가 제한을 초과했습니다.');
    }

    // 2. 리사이즈
    const resized = await sharp(inputBuffer, {limitInputPixels: maxPixels})
        .rotate()
        .resize(TARGET_LONG_SIDE, TARGET_LONG_SIDE, {fit: 'inside', withoutEnlargement: true})
        .raw()
        .toBuffer({resolveWithObject: true});

    const {width, height, channels} = resized.info;

    // 3. 워터마크 합성 후 PNG 인코딩
    return sharp(resized.data, {raw: {width, height, channels}})
        .composite([{input: Buffer.from(buildOverlaySvg(width, height))}])
        .png()
        .toBuffer();
}

// 회전 타일 SVG 생성
function buildOverlaySvg(width, height) {
    const fontSize = Math.max(1, Math.floor(width / FONT_SIZE_RATIO));
    const textWidth = Math.ceil(WATERMARK_TEXT.length * fontSize * CHAR_WIDTH_RATIO);
    const stepX = Math.max(1, textWidth * 2);
    const stepY = Math.max(1, Math.ceil(fontSize * LINE_HEIGHT_RATIO) * 4);

    const texts = [];
    for (let y = -height; y < height * 2; y += stepY) {
        for (let x = -width; x < width * 2; x += stepX) {
            texts.push(`<text x="${x}" y="${y}">${WATERMARK_TEXT}</text>`);
        }
    }

    return `<svg width="${width}" height="${height}" xmlns="http://www.w3.org/2000/svg">
  <g transform="rotate(${ROTATION_DEGREES} ${width / 2} ${height / 2})"
     fill="${WATERMARK_COLOR}" fill-opacity="${OPACITY}"
     font-family="${FONT_FAMILY}" font-size="${fontSize}" font-weight="bold">
    ${texts.join('\n    ')}
  </g>
</svg>`;
}