package ditda.watermark;

// 백엔드 LambdaWatermarkProcessor가 보내는 invoke payload
public record WatermarkRequest(
	Long draftFileId,
	String bucket,
	String originalKey,
	String outputKey,
	String callbackUrl
) {
}
