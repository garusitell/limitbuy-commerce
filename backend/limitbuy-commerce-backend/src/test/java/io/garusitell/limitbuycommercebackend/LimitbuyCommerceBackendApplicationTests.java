package io.garusitell.limitbuycommercebackend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LimitbuyCommerceBackendApplicationTests {

  @Container
  @ServiceConnection
  static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

  @Test
  void contextLoads() {
    assertThat(MYSQL.isRunning()).isTrue();
    assertThat(MYSQL.getDockerImageName()).isEqualTo("mysql:8.4");
    assertThat(MYSQL.getMappedPort(MySQLContainer.MYSQL_PORT)).isPositive();
  }

}
