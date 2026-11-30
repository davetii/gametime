package software.daveturner.gametime;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

/** {@code SimConfig} is a {@code @ConfigurationProperties} bean, so it needs the scan. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class GametimeApplication {

  public static void main(String[] args) {
    SpringApplication.run(GametimeApplication.class, args);
  }

  @Bean
  Clock clock() {
    return Clock.systemDefaultZone();
  }
}
