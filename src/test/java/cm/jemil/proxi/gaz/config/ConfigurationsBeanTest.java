/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

class ConfigurationsBeanTest {

  @Test
  void configurations_shouldBindTheSearchRadius() {
    var configurations =
        new ProxiGazBeans()
            .configurations(
                Duration.ofMinutes(15), "secret", false, "", "", 4000, 12000, 100, 600, 10, 5);

    assertThat(configurations.searchRadiusMeters()).isEqualTo(4000);
    assertThat(configurations.searchRadiusMaxMeters()).isEqualTo(12000);
  }

  @Test
  void applicationYaml_shouldDefaultToTheSprintPlanValues() {
    var yaml = new YamlPropertiesFactoryBean();
    yaml.setResources(new ClassPathResource("application.yaml"));
    var properties = yaml.getObject();

    assertThat(properties.getProperty("proxigaz.search.radius-meters"))
        .isEqualTo("${PROXIGAZ_SEARCH_RADIUS_METERS:5000}");
    assertThat(properties.getProperty("proxigaz.search.radius-max-meters"))
        .isEqualTo("${PROXIGAZ_SEARCH_RADIUS_MAX_METERS:15000}");
  }
}
