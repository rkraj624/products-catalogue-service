package com.products.config;

import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TransactionRoutingDataSource extends AbstractRoutingDataSource {

	private static final Logger LOGGER = LoggerFactory.getLogger(TransactionRoutingDataSource.class);
	private static final Pattern PASSWORD_PARAMETER = Pattern.compile("(?i)(password=)[^&;]*");
	private final Map<DatabaseRole, String> databaseUrls;

	public TransactionRoutingDataSource(Map<DatabaseRole, String> databaseUrls) {
		this.databaseUrls = databaseUrls;
	}

	@Override
	protected Object determineCurrentLookupKey() {
		DatabaseRole databaseRole = TransactionSynchronizationManager.isCurrentTransactionReadOnly()
				? DatabaseRole.READ
				: DatabaseRole.WRITE;
		LOGGER.debug(
				"Routing database access to the {} database at {}",
				databaseRole,
				maskPassword(databaseUrls.get(databaseRole)));
		return databaseRole;
	}

	private String maskPassword(String databaseUrl) {
		return PASSWORD_PARAMETER.matcher(databaseUrl).replaceAll("$1***");
	}
}
