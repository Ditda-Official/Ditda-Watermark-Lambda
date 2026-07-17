package ditda.watermark;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.RequestHandler;

import ditda.watermark.image.WatermarkImageProcessor;
import ditda.watermark.image.WatermarkedImage;
import ditda.watermark.image.exception.ImageProcessingException;
import ditda.watermark.s3.S3FileManager;

public class WatermarkHandler implements RequestHandler<WatermarkRequest, Void> {

	private static final String PNG_CONTENT_TYPE = "image/png";

	private final S3FileManager s3FileManager = new S3FileManager();
	private final WatermarkImageProcessor watermarkImageProcessor = new WatermarkImageProcessor();

	@Override
	public Void handleRequest(WatermarkRequest request, Context context) {

		LambdaLogger logger = context.getLogger();
		logger.log("워터마크 처리 시작. draftFileId=%d, originalKey=%s"
			.formatted(request.draftFileId(), request.originalKey()));

		long start = System.nanoTime();
		try {
			byte[] original = s3FileManager.download(request.bucket(), request.originalKey());
			WatermarkedImage watermarked =
				watermarkImageProcessor.createWatermarkedPreview(new ByteArrayInputStream(original));
			s3FileManager.upload(request.bucket(), request.outputKey(), watermarked.bytes(), PNG_CONTENT_TYPE);

			logger.log("워터마크 완료. draftFileId=%d, elapsedMs=%d"
				.formatted(request.draftFileId(), elapsedMs(start)));
			notifyResult(logger, request, "COMPLETED", null);
		} catch (ImageProcessingException e) {
			logger.log("워터마크 영구 실패(이미지 문제). draftFileId=%d, code=%s, message=%s"
				.formatted(request.draftFileId(), e.getErrorCode(), e.getMessage()));
			notifyResult(logger, request, "FAILED_PERMANENT", e.getErrorCode().name());
		} catch (Exception e) {
			logger.log("워터마크 실패. draftFileId=%d, elapsedMs=%d, error=%s"
				.formatted(request.draftFileId(), elapsedMs(start), stackTrace(e)));
			notifyResult(logger, request, "FAILED_TRANSIENT", null);
		}
		return null;
	}

	// TODO: HMAC 서명 콜백으로 교체
	private void notifyResult(LambdaLogger logger, WatermarkRequest request, String result, String errorCode) {
		logger.log("콜백 (스텁). url=%s, draftFileId=%d, result=%s, errorCode=%s"
			.formatted(request.callbackUrl(), request.draftFileId(), result, errorCode));
	}

	private String stackTrace(Exception e) {
		StringWriter sw = new StringWriter();
		e.printStackTrace(new PrintWriter(sw));
		return sw.toString();
	}

	private long elapsedMs(long start) {
		return (System.nanoTime() - start) / 1_000_000;
	}
}
