package com.example.cocoin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.data.redis.host=127.0.0.1",
        "spring.data.redis.port=1",
        "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=create",
        "INTERNAL_AUTH_HEADER_VALUE=test-worker",
        "COCOIN_JWT_SECRET=test-only-cocoin-0000000000000000000000"
})
class CocoinApplicationTests {
    @DynamicPropertySource
    static void isolatedDataSources(DynamicPropertyRegistry properties) {
        for (String database : List.of("pub", "cocoin", "coin", "mattermost", "log")) {
            String url = "jdbc:h2:mem:service-cocoin-" + database + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
            for (String role : List.of("master", "slave1")) {
                String prefix = "database.datasource." + database + "." + role;
                properties.add(prefix + ".url", () -> url);
                properties.add(prefix + ".username", () -> "sa");
                properties.add(prefix + ".password", () -> "");
                properties.add(prefix + ".driver-class-name", () -> "org.h2.Driver");
            }
        }
    }

    @Test
    void contextLoads() {
    }
}
