package software.daveturner.gametime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Boots the app against a real Postgres (Testcontainers, gametime-5v2): the full changelog applies,
 * including the dbms:postgresql changesets H2 skips, and ddl-auto=validate passes. Fails without
 * Docker.
 */
@Testcontainers
@SpringBootTest(
    properties = {
      "spring.datasource.driver-class-name=org.postgresql.Driver",
      "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
    })
class PostgresSanityIT {

  @Container @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Autowired JdbcTemplate jdbc;

  @Test
  void runsOnPostgresNotH2() {
    String product = jdbc.queryForObject("select version()", String.class);
    assertTrue(product.startsWith("PostgreSQL"), product);
  }

  @Test
  void postgresOnlyAuditTriggersExist() {
    List<String> triggers =
        jdbc.queryForList(
            "select tgname from pg_trigger t join pg_proc p on p.oid = t.tgfoid"
                + " where p.proname = 'on_new_row' and not t.tgisinternal",
            String.class);
    assertEquals(9, triggers.size(), "on_new_row triggers: " + triggers);
  }

  @Test
  void seedDataLoaded() {
    Integer players = jdbc.queryForObject("select count(*) from gametime.player", Integer.class);
    assertTrue(players > 400, "seeded players: " + players);
  }

  @Test
  void auditTriggerOverwritesCreateUser() {
    jdbc.update(
        "insert into gametime.gm (id, first_name, last_name, create_user, update_user)"
            + " values ('pg-sanity', 'Test', 'Gm', 'spoofed', 'spoofed')");
    try {
      String createUser =
          jdbc.queryForObject(
              "select create_user from gametime.gm where id = 'pg-sanity'", String.class);
      assertEquals(POSTGRES.getUsername(), createUser);
    } finally {
      jdbc.update("delete from gametime.gm where id = 'pg-sanity'");
    }
  }
}
