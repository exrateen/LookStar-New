package dev.lookstar.client.module.api;


import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

 
@Retention(RetentionPolicy.RUNTIME)
public @interface ModuleMetadata {
    String name();

    String description();

    ModuleCategory category();

}
