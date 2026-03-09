package com.deepak.githubsearcher.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI configuration for API documentation.
 * Swagger UI available at: http://localhost:8080/swagger-ui/index.html
 */
@Configuration
public class SwaggerConfig {

        @Bean
        public OpenAPI githubSearcherOpenAPI() {
                return new OpenAPI()
                                .info(new Info()
                                                .title("GitHub Repository Searcher API")
                                                .description(
                                                                "RESTful API to search GitHub repositories using the GitHub REST API "
                                                                                +
                                                                                "and persist the results in PostgreSQL. Supports filtering by language, "
                                                                                +
                                                                                "minimum stars, and sort order.")
                                                .version("1.0.0")
                                                .contact(new Contact()
                                                                .name("Deepak Kumar")
                                                                .email("deepakk.lpu@gmail.com"))
                                                .license(new License()
                                                                .name("Apache 2.0")
                                                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
        }
}
