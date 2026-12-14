package com.thanksletter.app.common.configuration.external

import com.thanksletter.external.storage.s3.S3FileStorageClient
import java.net.URI
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration as AwsS3Configuration
import software.amazon.awssdk.services.s3.presigner.S3Presigner

@Configuration
class S3Configuration {

    @Bean(destroyMethod = "close")
    fun s3Client(s3Properties: S3Properties): S3Client {
        val overrideConfiguration = ClientOverrideConfiguration.builder()
            .apiCallTimeout(s3Properties.apiCallTimeout)
            .apiCallAttemptTimeout(s3Properties.apiCallAttemptTimeout)
            .build()
        val builder = S3Client.builder()
            .region(Region.of(s3Properties.region))
            .credentialsProvider(createCredentialsProvider(s3Properties = s3Properties))
            .serviceConfiguration(createServiceConfiguration(s3Properties = s3Properties))
            .overrideConfiguration(overrideConfiguration)
        s3Properties.endpoint?.let { builder.endpointOverride(URI.create(it)) }
        return builder.build()
    }

    @Bean(destroyMethod = "close")
    fun s3Presigner(s3Properties: S3Properties): S3Presigner {
        val builder = S3Presigner.builder()
            .region(Region.of(s3Properties.region))
            .credentialsProvider(createCredentialsProvider(s3Properties = s3Properties))
            .serviceConfiguration(createServiceConfiguration(s3Properties = s3Properties))
        s3Properties.endpoint?.let { builder.endpointOverride(URI.create(it)) }
        return builder.build()
    }

    @Bean
    fun s3FileStorageClient(
        s3Client: S3Client,
        s3Presigner: S3Presigner,
        s3Properties: S3Properties
    ): S3FileStorageClient {
        return S3FileStorageClient(
            s3Client = s3Client,
            s3Presigner = s3Presigner,
            bucket = s3Properties.bucket
        )
    }

    private fun createCredentialsProvider(s3Properties: S3Properties): AwsCredentialsProvider {
        val accessKey = s3Properties.accessKey
        val secretKey = s3Properties.secretKey
        if (accessKey == null || secretKey == null) {
            return DefaultCredentialsProvider.create()
        }
        val credentials = AwsBasicCredentials.create(
            accessKey,
            secretKey
        )
        return StaticCredentialsProvider.create(credentials)
    }

    private fun createServiceConfiguration(s3Properties: S3Properties): AwsS3Configuration {
        return AwsS3Configuration.builder()
            .pathStyleAccessEnabled(s3Properties.pathStyleAccess)
            .build()
    }
}
