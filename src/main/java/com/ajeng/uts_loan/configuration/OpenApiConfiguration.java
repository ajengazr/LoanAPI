package com.ajeng.uts_loan.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Menyiapkan skema Bearer di Swagger UI sehingga endpoint yang terkunci bisa
 * dicoba langsung: login dulu di /api/v1/auth/login, lalu tempelkan tokennya
 * lewat tombol Authorize.
 */
@Configuration
public class OpenApiConfiguration {

    private static final String SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI loanOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("LoanAPI")
                        .version("v1")
                        .description("""
                                API pengelolaan nasabah, pinjaman, dan pembayaran.

                                Seluruh endpoint menuntut token Bearer kecuali /api/v1/auth/login. \
                                Peran OFFICER menangani seluruh operasi tulis dan laporan; peran \
                                CUSTOMER hanya membaca datanya sendiri lewat /api/v1/me/loans."""))
                .addSecurityItem(new SecurityRequirement().addList(SCHEME_NAME))
                .components(new Components().addSecuritySchemes(SCHEME_NAME, new SecurityScheme()
                        .name(SCHEME_NAME)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
