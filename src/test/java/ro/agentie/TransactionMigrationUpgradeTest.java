package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import javax.sql.DataSource;

class TransactionMigrationUpgradeTest extends TransactionPersistenceSupport {
    @Autowired DataSource dataSource;

    @Test
    void versionTwoPreservesExistingVersionOneTransactionsAndReservations() {
        Integer id = sale(true);
        // A separate random schema reproduces a real V1 installation without resetting public.
        String schema = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure()
                    .dataSource(dataSource)
                    .schemas(schema)
                    .defaultSchema(schema)
                    .locations("classpath:db/migration")
                    .target("1")
                    .cleanDisabled(true)
                    .load()
                    .migrate();
            transaction.executeWithoutResult(
                    status -> {
                        for (String table :
                                List.of(
                                        "persoane",
                                        "agenti",
                                        "zone",
                                        "agent_zone",
                                        "proprietati",
                                        "oferte",
                                        "cereri",
                                        "cerere_zone",
                                        "interese",
                                        "vizionari",
                                        "rezultate",
                                        "agenti_rezultate",
                                        "imagini_oferte",
                                        "demo_dataset")) {
                            String columns =
                                    String.join(
                                            ",",
                                            jdbc.queryForList(
                                                    "select column_name from"
                                                            + " information_schema.columns where"
                                                            + " table_schema = ? and table_name = ?"
                                                            + " order by ordinal_position",
                                                    String.class,
                                                    schema,
                                                    table));
                            jdbc.execute(
                                    "insert into "
                                            + schema
                                            + "."
                                            + table
                                            + " ("
                                            + columns
                                            + ") select "
                                            + columns
                                            + " from public."
                                            + table);
                        }
                    });
            Flyway upgraded =
                    Flyway.configure()
                            .dataSource(dataSource)
                            .schemas(schema)
                            .defaultSchema(schema)
                            .locations("classpath:db/migration")
                            .cleanDisabled(true)
                            .load();
            assertEquals(1, upgraded.migrate().migrationsExecuted);
            assertEquals(0, upgraded.migrate().migrationsExecuted);
            assertEquals(
                    "INITIAT",
                    jdbc.queryForObject(
                            "select stare from " + schema + ".rezultate where domain_id = ?",
                            String.class,
                            id));
            assertEquals(
                    id,
                    jdbc.queryForObject(
                            "select tranzactie_rezervare from "
                                    + schema
                                    + ".oferte where domain_id = ?",
                            Integer.class,
                            sample.ofertaVanzareId()));
            assertEquals(
                    0L,
                    jdbc.queryForObject(
                            "select count(*) from " + schema + ".contracte", Long.class));
            assertEquals(
                    2L,
                    jdbc.queryForObject(
                            "select count(*) from "
                                    + schema
                                    + ".flyway_schema_history where success and version in ('1',"
                                    + " '2')",
                            Long.class));
        } finally {
            // Never clean the development schema: this name belongs only to this test invocation.
            jdbc.execute("drop schema if exists " + schema + " cascade");
        }
    }
}
