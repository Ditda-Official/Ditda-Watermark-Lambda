package ditda.watermark.image.exception;

public enum ImageErrorCode {

	IMAGE_NOT_READABLE("이미지 파일을 읽을 수 없습니다."),
	IMAGE_RESOLUTION_EXCEEDED("이미지 해상도가 제한을 초과했습니다.");

	private final String message;

	ImageErrorCode(String message) {
		this.message = message;
	}

	public String getMessage() {
		return message;
	}
}