package com.example.people;

import com.example.people.person.strategy.PersonTypeRegistry;
import com.example.people.person.strategy.PersonTypeStrategy;
import com.example.people.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The OpenAPI document is built from the registered person types. The expectations come from the registry too,
 * so adding a new type does not require changing this test.
 */
class ApiDocumentationIntegrationTest extends IntegrationTest {

    @Autowired
    private PersonTypeRegistry typeRegistry;

    @Test
    void documentsEveryRegisteredPersonTypeAndSearchCriterion() throws Exception {
        JsonNode docs = json(mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn());

        JsonNode createBody = docs.at("/paths/~1api~1people/post/requestBody/content/application~1json/schema");
        assertThat(createBody.at("/discriminator/propertyName").asText()).isEqualTo("type");
        assertThat(createBody.at("/discriminator/mapping").fieldNames())
                .toIterable().containsExactlyInAnyOrderElementsOf(typeRegistry.supportedTypes());
        assertThat(createBody.get("oneOf")).hasSize(typeRegistry.supportedTypes().size());

        JsonNode updateBody = docs.at("/paths/~1api~1people~1{id}/put/requestBody/content/application~1json/schema");
        assertThat(updateBody.at("/discriminator/mapping").fieldNames())
                .toIterable().containsExactlyInAnyOrderElementsOf(typeRegistry.supportedTypes());

        for (PersonTypeStrategy<?, ?, ?, ?> strategy : typeRegistry.all()) {
            JsonNode command = docs.at("/components/schemas/" + strategy.createCommandClass().getSimpleName());
            assertThat(command.at("/properties/type/enum/0").asText()).isEqualTo(strategy.type());
            assertThat(command.get("required")).anySatisfy(field -> assertThat(field.asText()).isEqualTo("type"));
        }

        String criteria = "";
        for (JsonNode parameter : docs.at("/paths/~1api~1people/get/parameters")) {
            if (parameter.get("name").asText().equals("criteria")) {
                criteria = parameter.get("description").asText();
            }
        }
        assertThat(criteria).contains("lastName", "ageFrom", "currentSalaryFrom", "organization", "hoursPerWeekFrom");

        String sort = "";
        for (JsonNode parameter : docs.at("/paths/~1api~1people/get/parameters")) {
            if (parameter.get("name").asText().equals("sort")) {
                sort = parameter.get("description").asText();
            }
        }
        assertThat(sort).contains("lastName", "currentSalary", "hoursPerWeek", "menteeCount");
    }

    @Test
    void exposesHealthAndSwaggerUi() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
