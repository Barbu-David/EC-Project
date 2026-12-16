package ECom.ec_proj.config;

import ECom.ec_proj.image.ImageStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves seed images (bundled in the jar) and uploaded images (on disk) under /images/. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ImageStorage imageStorage;

    public WebConfig(ImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/images/uploads/**")
                .addResourceLocations("file:" + imageStorage.getUploadDir() + "/");
        registry.addResourceHandler("/images/seed/**")
                .addResourceLocations("classpath:/static/images/seed/");
    }
}
