package ditda.watermark.s3;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

public class S3FileManager {

	private final S3Client s3Client = S3Client.builder()
		.httpClient(UrlConnectionHttpClient.create())
		.build();

	public byte[] download(String bucket, String key) {
		return s3Client.getObjectAsBytes(
			GetObjectRequest.builder().bucket(bucket).key(key).build()
		).asByteArray();
	}

	public void upload(String bucket, String key, byte[] body, String contentType) {
		s3Client.putObject(
			PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
			RequestBody.fromBytes(body)
		);
	}
}
