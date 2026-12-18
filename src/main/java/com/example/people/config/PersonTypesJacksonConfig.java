package com.example.people.config;

import com.example.people.person.strategy.PersonTypeRegistry;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the command subclasses of every person type as Jackson subtypes, named after the type.
 * Spring Boot adds every {@link Module} bean to the application ObjectMapper.
 */
@Configuration
public class PersonTypesJacksonConfig {

    @Bean
    public Module personTypesModule(PersonTypeRegistry registry) {
        SimpleModule module = new SimpleModule("person-types");
        registry.all().forEach(strategy -> {
            module.registerSubtypes(new NamedType(strategy.createCommandClass(), strategy.type()));
            module.registerSubtypes(new NamedType(strategy.updateCommandClass(), strategy.type()));
        });
        return module;
    }
}
