package com.br.backend.viamedia.storage.s3;

import com.br.backend.viamedia.storage.config.StorageProperties;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Acesso ao armazenamento compatível com S3 (Cloudflare R2): gera links assinados de envio e de leitura e lê,
 * grava e apaga objetos. Os ficheiros nunca passam pela API no envio: o cliente usa o link assinado. As falhas do
 * fornecedor, e a falta de configuração, chegam como {@link StorageUnavailableException}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Component
public class ObjectStorageClient {

	private static final int NOT_FOUND = 404;

	private static final String HOST_HEADER = "host";

	private final Optional<S3Client> client;

	private final Optional<S3Presigner> presigner;

	public ObjectStorageClient(StorageProperties properties) {
		this.client = Optional.of(properties).filter(StorageProperties::configured).map(ObjectStorageClient::buildClient);
		this.presigner = Optional.of(properties).filter(StorageProperties::configured).map(ObjectStorageClient::buildPresigner);
	}

	public PresignedRequest presignUpload(String bucket, String objectKey, String contentType, long sizeBytes, Duration lifespan) {
		PutObjectRequest object = PutObjectRequest.builder().bucket(bucket).key(objectKey).contentType(contentType).contentLength(sizeBytes).build();
		PresignedPutObjectRequest presigned = call(() -> requirePresigner()
				.presignPutObject(request -> request.signatureDuration(lifespan).putObjectRequest(object)));
		return new PresignedRequest(presigned.url().toString(), clientHeaders(presigned.signedHeaders()), presigned.expiration());
	}

	public PresignedRequest presignDownload(String bucket, String objectKey, String fileName, Duration lifespan) {
		GetObjectRequest object = GetObjectRequest.builder().bucket(bucket).key(objectKey)
				.responseContentDisposition("attachment; filename*=UTF-8''" + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20"))
				.build();
		PresignedGetObjectRequest presigned = call(() -> requirePresigner()
				.presignGetObject(request -> request.signatureDuration(lifespan).getObjectRequest(object)));
		return new PresignedRequest(presigned.url().toString(), Map.of(), presigned.expiration());
	}

	public Optional<Long> size(String bucket, String objectKey) {
		try {
			return Optional.of(requireClient().headObject(HeadObjectRequest.builder().bucket(bucket).key(objectKey).build()).contentLength());
		}
		catch (NoSuchKeyException missing) {
			return Optional.empty();
		}
		catch (S3Exception exception) {
			return absentWhenNotFound(exception);
		}
		catch (SdkException exception) {
			throw new StorageUnavailableException("Não foi possível consultar o ficheiro no armazenamento.", exception);
		}
	}

	public byte[] read(String bucket, String objectKey) {
		return call(() -> requireClient().getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(objectKey).build()).asByteArray());
	}

	public InputStream open(String bucket, String objectKey) {
		return call(() -> requireClient().getObject(GetObjectRequest.builder().bucket(bucket).key(objectKey).build()));
	}

	public void write(String bucket, String objectKey, byte[] content, String contentType) {
		PutObjectRequest object = PutObjectRequest.builder().bucket(bucket).key(objectKey).contentType(contentType).build();
		call(() -> requireClient().putObject(object, RequestBody.fromBytes(content)));
	}

	public void delete(String bucket, String objectKey) {
		call(() -> requireClient().deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(objectKey).build()));
	}

	private S3Client requireClient() {
		return client.orElseThrow(ObjectStorageClient::notConfigured);
	}

	private S3Presigner requirePresigner() {
		return presigner.orElseThrow(ObjectStorageClient::notConfigured);
	}

	private static <T> T call(Supplier<T> operation) {
		try {
			return operation.get();
		}
		catch (SdkException exception) {
			throw new StorageUnavailableException("O armazenamento de ficheiros não respondeu.", exception);
		}
	}

	private static Optional<Long> absentWhenNotFound(S3Exception exception) {
		if (exception.statusCode() == NOT_FOUND) {
			return Optional.empty();
		}
		throw new StorageUnavailableException("Não foi possível consultar o ficheiro no armazenamento.", exception);
	}

	private static Map<String, String> clientHeaders(Map<String, List<String>> signedHeaders) {
		return signedHeaders.entrySet().stream()
				.filter(header -> !HOST_HEADER.equalsIgnoreCase(header.getKey()))
				.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, header -> String.join(",", header.getValue())));
	}

	private static StorageUnavailableException notConfigured() {
		return new StorageUnavailableException("O armazenamento de ficheiros não está configurado.");
	}

	private static S3Client buildClient(StorageProperties properties) {
		return S3Client.builder()
				.endpointOverride(URI.create(properties.endpoint()))
				.region(Region.of(properties.region()))
				.credentialsProvider(credentials(properties))
				.serviceConfiguration(pathStyle())
				.requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
				.responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
				.httpClientBuilder(UrlConnectionHttpClient.builder())
				.build();
	}

	private static S3Presigner buildPresigner(StorageProperties properties) {
		return S3Presigner.builder()
				.endpointOverride(URI.create(properties.endpoint()))
				.region(Region.of(properties.region()))
				.credentialsProvider(credentials(properties))
				.serviceConfiguration(pathStyle())
				.build();
	}

	private static StaticCredentialsProvider credentials(StorageProperties properties) {
		return StaticCredentialsProvider.create(AwsBasicCredentials.create(properties.accessKeyId(), properties.secretAccessKey()));
	}

	private static S3Configuration pathStyle() {
		return S3Configuration.builder().pathStyleAccessEnabled(true).build();
	}

}
