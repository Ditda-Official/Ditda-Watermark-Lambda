package ditda.watermark.callback;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class CallbackNotifier {

	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private static final String TIMESTAMP_HEADER = "X-Timestamp";
	private static final String SIGNATURE_HEADER = "X-Signature";
	private static final Duration TIMEOUT = Duration.ofSeconds(5);
	private static final int MAX_ATTEMPTS = 3;
	private static final long RETRY_DELAY_MILLIS = 500L;

	private final HttpClient httpClient = HttpClient.newBuilder()
		.connectTimeout(TIMEOUT)
		.build();

	private final String secret;

	public CallbackNotifier(String secret) {

		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException("CALLBACK_SECRET 환경변수가 설정되지 않았습니다.");
		}
		this.secret = secret;
	}

	// 5xx·네트워크 오류만 재시도
	public CallbackResponse send(
		String callbackUrl,
		Long draftFileId,
		String result,
		String watermarkedKey,
		String errorCode
	) throws Exception {

		String body = toJson(draftFileId, result, watermarkedKey, errorCode);

		IOException lastFailure = null;
		CallbackResponse lastResponse = null;

		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

			if (attempt > 1) {
				Thread.sleep(RETRY_DELAY_MILLIS);
			}

			try {
				lastResponse = post(callbackUrl, body);
				if (lastResponse.status() < 500) {
					return lastResponse;
				}
				lastFailure = null;
			} catch (IOException exception) {
				lastFailure = exception;
			}
		}

		if (lastFailure != null) {
			throw lastFailure;
		}
		return lastResponse;
	}

	private CallbackResponse post(String callbackUrl, String body) throws Exception {

		String timestamp = String.valueOf(System.currentTimeMillis());

		HttpRequest request = HttpRequest.newBuilder()
			.uri(URI.create(callbackUrl))
			.timeout(TIMEOUT)
			.header("Content-Type", "application/json")
			.header(TIMESTAMP_HEADER, timestamp)
			.header(SIGNATURE_HEADER, sign(timestamp + "." + body))
			.POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
			.build();

		HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

		return new CallbackResponse(response.statusCode(), response.body());
	}

	private String sign(String data) throws Exception {

		Mac mac = Mac.getInstance(HMAC_ALGORITHM);
		mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));

		return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
	}

	private String toJson(Long draftFileId, String result, String watermarkedKey, String errorCode) {

		return new StringBuilder(160)
			.append("{\"draftFileId\":").append(draftFileId)
			.append(",\"result\":").append(quote(result))
			.append(",\"watermarkedKey\":").append(quote(watermarkedKey))
			.append(",\"errorCode\":").append(quote(errorCode))
			.append('}')
			.toString();
	}

	private String quote(String value) {

		if (value == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder(value.length() + 2).append('"');
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '"' -> sb.append("\\\"");
				case '\\' -> sb.append("\\\\");
				case '\n' -> sb.append("\\n");
				case '\r' -> sb.append("\\r");
				case '\t' -> sb.append("\\t");
				default -> {
					if (c < 0x20) {
						sb.append("\\u%04x".formatted((int)c));
					} else {
						sb.append(c);
					}
				}
			}
		}
		return sb.append('"').toString();
	}
}
