package com.br.backend.viamedia.storage.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Liga as propriedades do armazenamento de ficheiros ({@code via-media.storage}).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfiguration {

}
