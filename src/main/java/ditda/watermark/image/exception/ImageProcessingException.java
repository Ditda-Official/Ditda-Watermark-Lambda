package ditda.watermark.image.exception;

public class ImageProcessingException extends RuntimeException {

	private final ImageErrorCode errorCode;

	public ImageProcessingException(ImageErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}

	public ImageErrorCode getErrorCode() {
		return errorCode;
	}
}