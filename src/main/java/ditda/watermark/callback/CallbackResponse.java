package ditda.watermark.callback;

// 콜백 응답
public record CallbackResponse(
	int status,
	String body
) {

	public boolean isSuccess() {
		return status >= 200 && status < 300;
	}
}
