package com.example.people;

import com.example.people.person.model.Gender;
import com.example.people.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PersonApiIntegrationTest extends IntegrationTest {

    @Autowired
    private Clock clock;


    @Nested
    class Create {

        @Test
        void createsEveryTypeThroughTheSameEndpoint() throws Exception {
            JsonNode student = create(student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "Warsaw University"));
            JsonNode employee = create(employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000));
            JsonNode retiree = create(retiree("Maria", "Kowalczyk", LocalDate.of(1950, 7, 1), Gender.FEMALE, 158, 3000));

            assertThat(student.get("type").asText()).isEqualTo("STUDENT");
            assertThat(student.get("universityName").asText()).isEqualTo("Warsaw University");
            assertThat(student.get("gender").asText()).isEqualTo("FEMALE");
            assertThat(student.get("birthDate").asText()).isEqualTo("2002-05-10");
            assertThat(student.get("version").asLong()).isZero();

            assertThat(employee.get("type").asText()).isEqualTo("EMPLOYEE");
            assertThat(employee.get("currentSalary").decimalValue()).isEqualByComparingTo("8000");
            assertThat(employee.get("professionCount").asInt()).isZero();

            assertThat(retiree.get("type").asText()).isEqualTo("RETIREE");
            assertThat(retiree.get("yearsWorked").asInt()).isEqualTo(40);
        }

        @Test
        void rejectsInvalidData() throws Exception {
            Map<String, Object> body = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            body.put("pesel", "12345678901");
            body.put("email", "not-an-email");
            body.remove("universityName");

            postJson("/api/people", body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasSize(3)));
        }

        @Test
        void rejectsUnknownAndMissingType() throws Exception {
            Map<String, Object> body = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            body.put("type", "ALIEN");
            postJson("/api/people", body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("Supported types")));

            body.remove("type");
            postJson("/api/people", body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("Missing 'type'")));
        }

        @Test
        void rejectsDuplicatePesel() throws Exception {
            Map<String, Object> first = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            create(first);
            Map<String, Object> second = retiree("Maria", "Kowalczyk", LocalDate.of(1950, 7, 1), Gender.FEMALE, 158, 3000);
            second.put("pesel", first.get("pesel"));

            postJson("/api/people", second).andExpect(status().isConflict());
        }
    }

    @Nested
    class Search {

        private void createSampleData() throws Exception {
            create(student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "Warsaw University of Technology"));
            create(employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000));
            create(retiree("Maria", "Kowalczyk", LocalDate.of(1950, 7, 1), Gender.FEMALE, 158, 3000));
        }

        @Test
        void filtersByCommonAndTypeSpecificCriteria() throws Exception {
            createSampleData();

            expectLastNames("type=STUDENT", "Kowalska");
            expectLastNames("type=student,RETIREE", "Kowalska", "Kowalczyk");
            expectLastNames("lastName=KOWAL", "Kowalska", "Kowalczyk");
            expectLastNames("firstName=AN", "Kowalska", "Nowak");
            expectLastNames("gender=female", "Kowalska", "Kowalczyk");
            expectLastNames("email=jan@", "Nowak");
            expectLastNames("heightFrom=158&heightTo=165", "Kowalska", "Kowalczyk");
            expectLastNames("birthDateFrom=1980-01-01&birthDateTo=1990-12-31", "Nowak");
            expectLastNames("ageFrom=70", "Kowalczyk");
            expectLastNames("ageFrom=24&ageTo=41", "Kowalska", "Nowak");
            expectLastNames("currentSalaryFrom=5000&currentSalaryTo=8000", "Nowak");
            expectLastNames("universityName=warsaw", "Kowalska");
            expectLastNames("pensionFrom=2000", "Kowalczyk");
            expectLastNames("lastName=kowal&type=RETIREE", "Kowalczyk");
        }

        @Test
        void paginatesAndSorts() throws Exception {
            createSampleData();

            mockMvc.perform(get("/api/people?size=2&page=1&sort=lastName,asc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].lastName").value("Nowak"));
        }

        @Test
        void rejectsUnknownOrInvalidCriteria() throws Exception {
            mockMvc.perform(get("/api/people?shoeSize=42"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("Unknown search criterion 'shoeSize'")));
            mockMvc.perform(get("/api/people?heightFrom=tall"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(get("/api/people?type=ALIEN"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void searchesEveryKindOfTypeSpecificAttribute() throws Exception {
            createSampleData();

            expectLastNames("yearOfStudyFrom=2&yearOfStudyTo=2", "Kowalska");
            expectLastNames("scholarshipFrom=1200.00&scholarshipTo=1200", "Kowalska");
            expectLastNames("fieldOfStudy=computer", "Kowalska");
            expectLastNames("yearsWorkedFrom=40", "Kowalczyk");
            expectLastNames("employmentStartDateTo=2015-03-01", "Nowak");
            expectLastNames("currentPosition=dev", "Nowak");
            expectLastNames("weightFrom=70.5&weightTo=70.5", "Kowalska", "Nowak", "Kowalczyk");
        }

        @Test
        void ageRangeIsInclusiveInFullYears() throws Exception {
            LocalDate today = LocalDate.now(clock);
            create(student("Thirty", "Exactly", today.minusYears(30), Gender.FEMALE, 165, "UW"));
            create(student("Twentynine", "AlmostThirty", today.minusYears(30).plusDays(1), Gender.MALE, 180, "UW"));

            expectLastNames("ageFrom=30&ageTo=30", "Exactly");
            expectLastNames("ageFrom=29&ageTo=29", "AlmostThirty");
            expectLastNames("ageFrom=29&ageTo=30", "Exactly", "AlmostThirty");
            expectLastNames("ageFrom=31");
        }

        @Test
        void treatsLikeWildcardsInTextLiterally() throws Exception {
            createSampleData();

            expectLastNames("lastName=_");
            expectLastNames("lastName=%25");
            expectLastNames("lastName=%20kowal");
        }

        @Test
        void explainsWhatValueIsExpected() throws Exception {
            expectBadRequest("birthDateFrom=2020-13-01", "a date in format yyyy-MM-dd");
            expectBadRequest("gender=OTHER", "one of [MALE, FEMALE]");
            expectBadRequest("yearOfStudyFrom=2.5", "a number");
            expectBadRequest("scholarshipTo=lots", "a number");
            expectBadRequest("ageFrom=-1", "a non-negative number of years");
            expectBadRequest("ageTo=old", "a non-negative number of years");
        }

        @Test
        void sortsByCommonAndTypeSpecificFieldsWithMissingValuesLast() throws Exception {
            createSampleData();
            create(employee("Piotr", "Zielinski", LocalDate.of(1980, 3, 3), Gender.MALE, 175, 9000));

            expectLastNamesInOrder("sort=currentSalary,desc", "Zielinski", "Nowak", "Kowalska", "Kowalczyk");
            expectLastNamesInOrder("sort=currentSalary,asc", "Nowak", "Zielinski", "Kowalska", "Kowalczyk");
            expectLastNamesInOrder("sort=currentSalary,desc&size=2&page=1", "Kowalska", "Kowalczyk");
            expectLastNamesInOrder("sort=pension,desc&sort=lastName,asc", "Kowalczyk", "Kowalska", "Nowak", "Zielinski");
            expectLastNamesInOrder("sort=universityName&sort=birthDate,desc", "Kowalska", "Nowak", "Zielinski", "Kowalczyk");
            expectLastNamesInOrder("type=EMPLOYEE&sort=currentSalary,asc", "Nowak", "Zielinski");
            expectLastNamesInOrder("lastName=kowal&sort=height,desc", "Kowalska", "Kowalczyk");
        }

        @Test
        void sortsTextIgnoringCaseOnRequest() throws Exception {
            create(student("Anna", "de Ville", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW"));
            create(student("Ewa", "Bak", LocalDate.of(2001, 4, 15), Gender.FEMALE, 170, "UJ"));
            create(student("Ola", "Zych", LocalDate.of(2000, 3, 20), Gender.FEMALE, 160, "UW"));

            expectLastNamesInOrder("sort=lastName,asc,ignorecase", "Bak", "de Ville", "Zych");
        }

        @Test
        void listsSortableFieldsWhenTheSortIsUnknown() throws Exception {
            mockMvc.perform(get("/api/people?sort=salary,desc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("Cannot sort by 'salary'")))
                    .andExpect(jsonPath("$.detail", containsString("currentSalary")))
                    .andExpect(jsonPath("$.detail", containsString("pension")));
        }

        private void expectLastNamesInOrder(String query, String... expected) throws Exception {
            JsonNode page = json(mockMvc.perform(get("/api/people?" + query)).andExpect(status().isOk()).andReturn());
            assertThat(page.get("content").findValuesAsText("lastName")).as(query).containsExactly(expected);
        }

        private void expectBadRequest(String query, String expectedDetail) throws Exception {
            mockMvc.perform(get("/api/people?" + query))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString(expectedDetail)));
        }

        private void expectLastNames(String query, String... expected) throws Exception {
            JsonNode page = json(mockMvc.perform(get("/api/people?size=50&" + query)).andExpect(status().isOk()).andReturn());
            assertThat(page.get("content").findValuesAsText("lastName"))
                    .as(query)
                    .containsExactlyInAnyOrder(expected);
        }
    }

    @Nested
    class Update {

        @Test
        void updatesAndIncrementsVersion() throws Exception {
            Map<String, Object> body = employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000);
            JsonNode created = create(body);

            body.put("version", created.get("version").asLong());
            body.put("lastName", "Nowak-Kowalski");
            body.put("currentSalary", 9500);

            putJson("/api/people/" + created.get("id").asLong(), body)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lastName").value("Nowak-Kowalski"))
                    .andExpect(jsonPath("$.currentSalary").value(9500))
                    .andExpect(jsonPath("$.version").value(1));
        }

        @Test
        void updatesStudentsAndRetireesThroughTheSameEndpoint() throws Exception {
            Map<String, Object> student = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            long studentId = create(student).get("id").asLong();
            student.put("version", 0);
            student.put("yearOfStudy", 3);
            student.put("universityName", "Jagiellonian University");
            putJson("/api/people/" + studentId, student)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.type").value("STUDENT"))
                    .andExpect(jsonPath("$.yearOfStudy").value(3))
                    .andExpect(jsonPath("$.universityName").value("Jagiellonian University"))
                    .andExpect(jsonPath("$.version").value(1));

            Map<String, Object> retiree = retiree("Maria", "Kowalczyk", LocalDate.of(1950, 7, 1), Gender.FEMALE, 158, 3000);
            long retireeId = create(retiree).get("id").asLong();
            retiree.put("version", 0);
            retiree.put("pension", 3250.75);
            retiree.put("yearsWorked", 42);
            putJson("/api/people/" + retireeId, retiree)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.type").value("RETIREE"))
                    .andExpect(jsonPath("$.pension").value(3250.75))
                    .andExpect(jsonPath("$.yearsWorked").value(42));

            retiree.put("version", 1);
            retiree.put("yearsWorked", -5);
            putJson("/api/people/" + retireeId, retiree).andExpect(status().isBadRequest());

            retiree.put("yearsWorked", 42);
            retiree.remove("version");
            putJson("/api/people/" + retireeId, retiree)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasSize(1)))
                    .andExpect(jsonPath("$.errors[0].field").value("version"));
        }

        @Test
        void rejectsChangingPeselToOneThatBelongsToSomeoneElse() throws Exception {
            Map<String, Object> anna = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            create(anna);
            Map<String, Object> ewa = student("Ewa", "Zielinska", LocalDate.of(2001, 4, 15), Gender.FEMALE, 170, "UJ");
            long ewaId = create(ewa).get("id").asLong();

            ewa.put("version", 0);
            ewa.put("pesel", anna.get("pesel"));
            putJson("/api/people/" + ewaId, ewa).andExpect(status().isConflict());
        }

        @Test
        void rejectsStaleVersionInsteadOfOverwriting() throws Exception {
            Map<String, Object> body = employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000);
            long id = create(body).get("id").asLong();
            body.put("version", 0);

            body.put("currentSalary", 9000);
            putJson("/api/people/" + id, body).andExpect(status().isOk());

            // second client still holds version 0
            body.put("currentSalary", 1);
            putJson("/api/people/" + id, body)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail", containsString("modified by another transaction")));
        }

        @Test
        void rejectsTypeChangeAndUnknownPerson() throws Exception {
            Map<String, Object> body = employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000);
            long id = create(body).get("id").asLong();

            Map<String, Object> asStudent = student("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, "UW");
            asStudent.put("pesel", body.get("pesel"));
            asStudent.put("version", 0);
            putJson("/api/people/" + id, asStudent).andExpect(status().isBadRequest());

            body.put("version", 0);
            putJson("/api/people/999999", body).andExpect(status().isNotFound());
        }
    }
}
