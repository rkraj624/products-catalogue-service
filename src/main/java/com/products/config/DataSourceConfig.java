package com.products.config;

import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

@Configuration
public class DataSourceConfig {

	@Bean
	@ConfigurationProperties("app.datasource.write")
	DataSourceProperties writeDataSourceProperties() {
		return new DataSourceProperties();
	}

	@Bean
	@ConfigurationProperties("app.datasource.read")
	DataSourceProperties readDataSourceProperties() {
		return new DataSourceProperties();
	}

	@Bean
	DataSource writeDataSource(@Qualifier("writeDataSourceProperties") DataSourceProperties properties) {
		return properties.initializeDataSourceBuilder().build();
	}

	@Bean
	DataSource readDataSource(@Qualifier("readDataSourceProperties") DataSourceProperties properties) {
		return properties.initializeDataSourceBuilder().build();
	}

	@Bean
	@Primary
	DataSource dataSource(
			@Qualifier("writeDataSource") DataSource writeDataSource,
			@Qualifier("readDataSource") DataSource readDataSource,
			@Qualifier("writeDataSourceProperties") DataSourceProperties writeProperties,
			@Qualifier("readDataSourceProperties") DataSourceProperties readProperties) {
		TransactionRoutingDataSource routingDataSource = new TransactionRoutingDataSource(Map.of(
				DatabaseRole.WRITE, writeProperties.getUrl(),
				DatabaseRole.READ, readProperties.getUrl()));
		routingDataSource.setTargetDataSources(Map.of(
				DatabaseRole.WRITE, writeDataSource,
				DatabaseRole.READ, readDataSource));
		routingDataSource.setDefaultTargetDataSource(writeDataSource);
		routingDataSource.afterPropertiesSet();

		// Delay physical connection acquisition until the transaction's read-only
		// flag has been applied, allowing READ transactions to reach the replica.
		return new LazyConnectionDataSourceProxy(routingDataSource);
	}
}
