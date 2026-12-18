package com.example.people;

import com.example.people.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The OpenAPI document is built from the registered person types, so it includes the test-only VOLUNTEER type too.
 */
class ApiDocumentationIntegrationTest extends IntegrationTest {

    @Test
    void documentsEveryRegisteredPersonTypeAndSearchCriterion() throws Exception {
        JsonNode docs = json(mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn());

        JsonNode createBody = docs.at("/paths/~1api~1people/post/requestBody/content/application~1json/schema");
        assertThat(createBody.at("/discriminator/propertyName").asText()).isEqualTo("type");
        assertThat(createBody.at("/discriminator/mapping").fieldNames())
                .toIterable().containsExactlyInAnyOrder("STUDENT", "EMPLOYEE", "RETIREE", "VOLUNTEER");
        assertThat(createBody.get("oneOf")).hasSize(4);

        JsonNode updateBody = docs.at("/paths/~1api~1people~1{id}/put/requestBody/content/application~1json/schema");
        assertThat(updateBody.at("/discriminator/mapping").fieldNames())
                .toIterable().containsExactlyInAnyOrder("STUDENT", "EMPLOYEE", "RETIREE", "VOLUNTEER");

        JsonNode studentCommand = docs.at("/components/schemas/CreateStudentCommand");
        assertThat(studentCommand.at("/properties/type/enum/0").asText()).isEqualTo("STUDENT");
        assertThat(studentCommand.get("required")).anySatisfy(field -> assertThat(field.asText()).isEqualTo("type"));

        String criteria = "";
        for (JsonNode parameter : docs.at("/paths/~1api~1people/get/parameters")) {
            if (parameter.get("name").asText().equals("criteria")) {
                criteria = parameter.get("description").asText();
            }
        }
        assertThat(criteria).contains("lastName", "ageFrom", "currentSalaryFrom", "organization", "hoursPerWeekFrom");
    }

    @Test
    void exposesHealthAndSwaggerUi() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
