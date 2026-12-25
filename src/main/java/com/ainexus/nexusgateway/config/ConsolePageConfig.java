package com.ainexus.nexusgateway.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Opens the React console at /console/. The Dockerfile builds its files into static/console. */
@Configuration
public class ConsolePageConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry pages) {
        pages.addRedirectViewController("/", "/console/");
        pages.addRedirectViewController("/console", "/console/");
        pages.addViewController("/console/").setViewName("forward:/console/index.html");
    }
}
