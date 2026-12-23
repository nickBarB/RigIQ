package io.github.nickbarb.rigiq;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;

import java.util.Optional;

@SpringBootApplication
public class RigIqApplication {
    public static void main(String[] args) {
        SpringApplication.run(RigIqApplication.class, args);
    }

    @Bean
    ApplicationMetadata applicationMetadata(@Value("${spring.application.name}") String name,
                                            Optional<BuildProperties> build) {
        return new ApplicationMetadata(name, build.map(BuildProperties::getVersion).orElse("dev"));
    }

    public record ApplicationMetadata(String name, String version) {}
}
