package com.example.people.config;

import com.example.people.person.search.PersonSortFactory;
import com.example.people.person.search.PersonSpecificationFactory;
import com.example.people.person.strategy.PersonTypeRegistry;
import com.example.people.person.strategy.PersonTypeStrategy;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * OpenAPI (Swagger UI at {@code /swagger-ui.html}).
 * <p>
 * Person types are registered at runtime, so the polymorphic request bodies and the search criteria are
 * documented from the {@link PersonTypeRegistry} and the {@link PersonSpecificationFactory}:
 * a new person type shows up in the documentation without touching this class.
 */
@Configuration
public class OpenApiConfig {

    private static final String SCHEMA_REF = "#/components/schemas/";

    @Bean
    public OpenAPI peopleRegistryOpenApi() {
        return new OpenAPI().info(new Info()
                .title("People Registry API")
                .version("1.0.0")
                .description("Registry of people with pluggable person types, a single dynamic search endpoint "
                        + "and an asynchronous, all-or-nothing CSV import."));
    }

    @Bean
    public OpenApiCustomizer personTypesOpenApiCustomizer(PersonTypeRegistry registry,
                                                          PersonSpecificationFactory specificationFactory,
                                                          PersonSortFactory sortFactory) {
        return openApi -> {
            PathItem people = openApi.getPaths().get("/api/people");
            PathItem person = openApi.getPaths().get("/api/people/{id}");
            Components components = openApi.getComponents();
            if (people == null || person == null || components == null) {
                return;
            }
            useOneOfPersonTypes(people.getPost(), components, registry, PersonTypeStrategy::createCommandClass);
            useOneOfPersonTypes(person.getPut(), components, registry, PersonTypeStrategy::updateCommandClass);
            documentSearchCriteria(people.getGet(), specificationFactory);
            documentSortableFields(people.getGet(), sortFactory);
        };
    }

    /**
     * Replaces the abstract command in the request body with "one of" the commands of every registered type.
     */
    private static void useOneOfPersonTypes(Operation operation, Components components, PersonTypeRegistry registry,
                                            Function<PersonTypeStrategy<?, ?, ?, ?>, Class<?>> commandClass) {
        if (operation == null || operation.getRequestBody() == null) {
            return;
        }
        ComposedSchema oneOf = new ComposedSchema();
        Discriminator discriminator = new Discriminator().propertyName("type");
        for (PersonTypeStrategy<?, ?, ?, ?> strategy : registry.all()) {
            Class<?> command = commandClass.apply(strategy);
            ModelConverters.getInstance()
                    .readAll(new AnnotatedType(command))
                    .forEach((name, schema) -> {
                        if (components.getSchemas() == null || !components.getSchemas().containsKey(name)) {
                            components.addSchemas(name, schema);
                        }
                    });
            withTypeProperty(components.getSchemas().get(command.getSimpleName()), strategy.type());
            String ref = SCHEMA_REF + command.getSimpleName();
            oneOf.addOneOfItem(new Schema<>().$ref(ref));
            discriminator.mapping(strategy.type(), ref);
        }
        oneOf.discriminator(discriminator);
        MediaType json = operation.getRequestBody().getContent().get(org.springframework.http.MediaType.APPLICATION_JSON_VALUE);
        if (json != null) {
            json.setSchema(oneOf);
        }
    }

    /**
     * The discriminator lives on the abstract command, so the generated subtype schema has no {@code type};
     * add it as the first, required property with its only allowed value (also used in the Swagger UI example).
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void withTypeProperty(Schema schema, String type) {
        if (schema == null) {
            return;
        }
        Map<String, Schema> properties = new LinkedHashMap<>();
        properties.put("type", new StringSchema()._enum(List.of(type)).example(type));
        if (schema.getProperties() != null) {
            properties.putAll(schema.getProperties());
        }
        schema.setProperties(properties);
        List<String> required = new ArrayList<>(List.of("type"));
        if (schema.getRequired() != null) {
            schema.getRequired().stream().filter(name -> !"type".equals(name)).forEach(name -> required.add((String) name));
        }
        schema.setRequired(required);
    }

    /**
     * The search endpoint takes any query parameter as a criterion; list the criteria that are currently supported.
     */
    private static void documentSearchCriteria(Operation search, PersonSpecificationFactory specificationFactory) {
        if (search == null) {
            return;
        }
        search.addParametersItem(new Parameter()
                .name("criteria")
                .in("query")
                .required(false)
                .style(Parameter.StyleEnum.FORM)
                .explode(true)
                .description("Search criteria, each sent as its own query parameter, e.g. "
                        + "`type=EMPLOYEE&lastName=kow&currentSalaryFrom=5000&ageTo=40`. "
                        + "Numbers and dates use `<field>From` / `<field>To` (inclusive), text matches "
                        + "\"contains, ignore case\". Supported: "
                        + String.join(", ", specificationFactory.availableCriteria()))
                .schema(new ObjectSchema().additionalProperties(new StringSchema())));
    }

    private static void documentSortableFields(Operation search, PersonSortFactory sortFactory) {
        if (search == null || search.getParameters() == null) {
            return;
        }
        search.getParameters().stream()
                .filter(parameter -> "sort".equals(parameter.getName()))
                .forEach(parameter -> parameter.description("Sorting: `field,asc` or `field,desc`, repeat for several "
                        + "fields. Type specific fields can be used too; people without the field go last. Sortable: "
                        + String.join(", ", sortFactory.sortableFields())));
    }
}
