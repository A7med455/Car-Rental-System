package com.carrental.system.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // This maps the /uploads/** URL to the physical "uploads" folder
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/");
    }

    // Each group of pages is only open to its own role
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RoleInterceptor("CUSTOMER")).addPathPatterns("/customer/**");
        registry.addInterceptor(new RoleInterceptor("EMPLOYEE")).addPathPatterns("/employee/**");
        registry.addInterceptor(new RoleInterceptor("ADMIN")).addPathPatterns("/admin/**");
    }
}
