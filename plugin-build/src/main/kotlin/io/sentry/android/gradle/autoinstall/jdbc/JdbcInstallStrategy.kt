package io.sentry.android.gradle.autoinstall.jdbc

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class JdbcInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_JDBC_ID

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(5, 3, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val SPRING_JDBC_GROUP = "org.springframework"
    private const val SPRING_JDBC_ID = "spring-jdbc"

    private const val HSQL_GROUP = "org.hsqldb"
    private const val HSQL_ID = "hsqldb"

    private const val MYSQL_GROUP = "mysql"
    private const val MYSQL_ID = "mysql-connector-java"

    private const val MARIADB_GROUP = "org.mariadb.jdbc"
    private const val MARIADB_ID = "mariadb-java-client"

    private const val POSTGRES_GROUP = "org.postgresql"
    private const val POSTGRES_ID = "postgresql"

    private const val ORACLE_GROUP = "com.oracle.jdbc"
    private const val ORACLE_DATABASE_GROUP = "com.oracle.database.jdbc"
    private const val ORACLE_OJDBC_ID_PREFIX = "ojdbc"

    internal const val SENTRY_JDBC_ID = "sentry-jdbc"

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<JdbcInstallStrategy>(
        "$SPRING_JDBC_GROUP:$SPRING_JDBC_ID",
        sentryVersion,
      )
      component.withInstallRule<JdbcInstallStrategy>("$HSQL_GROUP:$HSQL_ID", sentryVersion)
      component.withInstallRule<JdbcInstallStrategy>("$MYSQL_GROUP:$MYSQL_ID", sentryVersion)
      component.withInstallRule<JdbcInstallStrategy>("$MARIADB_GROUP:$MARIADB_ID", sentryVersion)
      component.withInstallRule<JdbcInstallStrategy>("$POSTGRES_GROUP:$POSTGRES_ID", sentryVersion)

      (5..14).forEach {
        component.withInstallRule<JdbcInstallStrategy>(
          "$ORACLE_GROUP:$ORACLE_OJDBC_ID_PREFIX$it",
          sentryVersion,
        )

        component.withInstallRule<JdbcInstallStrategy>(
          "$ORACLE_DATABASE_GROUP:$ORACLE_OJDBC_ID_PREFIX$it",
          sentryVersion,
        )
      }
    }
  }
}
