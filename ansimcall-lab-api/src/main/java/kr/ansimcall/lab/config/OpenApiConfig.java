package kr.ansimcall.lab.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ansimcallOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AnsimCall Lab API")
                        .description("안심콜랩 백엔드 API 문서 (전화번호 판별/제보/회원)")
                        .version("v1"));
    }
}
