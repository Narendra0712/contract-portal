package com.example.portal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/Call_Center/**", "/api/**")
                .excludePathPatterns(
                        "/Call_Center",
                        "/Call_Center/",
                        "/Call_Center/Welcome.do",
                        "/Call_Center/authenticate.do",
                        "/Call_Center/logout.do",
                        "/api/auth/token");
    }
}
