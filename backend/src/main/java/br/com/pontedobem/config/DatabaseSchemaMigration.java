package br.com.pontedobem.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class DatabaseSchemaMigration {

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public DatabaseSchemaMigration(
            JdbcTemplate jdbcTemplate,
            DataSource dataSource
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void corrigirColunaAtivoItemDoacao() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String databaseName = metaData.getDatabaseProductName();

            if (!databaseName.toLowerCase().contains("mysql")) {
                return;
            }

            boolean colunaAntigaExiste = colunaExiste(
                    metaData,
                    connection.getCatalog(),
                    "ido_item_doacao",
                    "ido _ativo"
            );
            boolean colunaNovaExiste = colunaExiste(
                    metaData,
                    connection.getCatalog(),
                    "ido_item_doacao",
                    "ido_ativo"
            );

            if (colunaAntigaExiste && colunaNovaExiste) {
                jdbcTemplate.execute(
                        "UPDATE ido_item_doacao "
                                + "SET ido_ativo = 1 "
                                + "WHERE ido_ativo IS NULL"
                );
                jdbcTemplate.execute(
                        "ALTER TABLE ido_item_doacao "
                                + "DROP COLUMN `ido _ativo`"
                );
                jdbcTemplate.execute(
                        "ALTER TABLE ido_item_doacao "
                                + "MODIFY COLUMN ido_ativo bit(1) NOT NULL DEFAULT b'1'"
                );
            } else if (colunaAntigaExiste) {
                jdbcTemplate.execute(
                        "ALTER TABLE ido_item_doacao "
                                + "CHANGE COLUMN `ido _ativo` `ido_ativo` "
                                + "bit(1) NOT NULL DEFAULT b'1'"
                );
            }
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void prepararCadastrosMinimosESenhaProvisoria() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            if (!metaData.getDatabaseProductName().toLowerCase().contains("mysql")) {
                return;
            }

            if (tabelaExiste(metaData, connection.getCatalog(), "uso_usuario")
                    && !colunaExiste(
                            metaData,
                            connection.getCatalog(),
                            "uso_usuario",
                            "uso_deve_alterar_senha"
                    )) {
                jdbcTemplate.execute(
                        "ALTER TABLE uso_usuario "
                                + "ADD COLUMN uso_deve_alterar_senha "
                                + "bit(1) NOT NULL DEFAULT b'0'"
                );
            }

            if (tabelaExiste(metaData, connection.getCatalog(), "bno_beneficiario")
                    && colunaObrigatoria(
                            metaData,
                            connection.getCatalog(),
                            "bno_beneficiario",
                            "tbo_id"
                    )) {
                jdbcTemplate.execute(
                        "ALTER TABLE bno_beneficiario "
                                + "MODIFY COLUMN tbo_id BIGINT NULL"
                );
            }
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void ajustarColunaStatusItemDoacao() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            if (!metaData.getDatabaseProductName().toLowerCase().contains("mysql")) {
                return;
            }

            if (tabelaExiste(metaData, connection.getCatalog(), "ido_item_doacao")
                    && colunaExiste(
                            metaData,
                            connection.getCatalog(),
                            "ido_item_doacao",
                            "ido_status"
                    )) {
                jdbcTemplate.execute(
                        "ALTER TABLE ido_item_doacao "
                                + "MODIFY COLUMN ido_status VARCHAR(30) NOT NULL"
                );
            }
        }
    }

    private boolean tabelaExiste(
            DatabaseMetaData metaData,
            String catalog,
            String tabela
    ) throws SQLException {
        try (ResultSet tables = metaData.getTables(catalog, null, tabela, new String[]{"TABLE"})) {
            return tables.next();
        }
    }

    private boolean colunaObrigatoria(
            DatabaseMetaData metaData,
            String catalog,
            String tabela,
            String coluna
    ) throws SQLException {
        try (ResultSet columns = metaData.getColumns(catalog, null, tabela, coluna)) {
            return columns.next() && "NO".equalsIgnoreCase(columns.getString("IS_NULLABLE"));
        }
    }

    private boolean colunaExiste(
            DatabaseMetaData metaData,
            String catalog,
            String tabela,
            String coluna
    ) throws SQLException {
        try (ResultSet columns = metaData.getColumns(
                catalog,
                null,
                tabela,
                coluna
        )) {
            return columns.next();
        }
    }
}
