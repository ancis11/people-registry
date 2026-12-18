package com.example.people;

import com.example.people.imports.ImportJob;
import com.example.people.imports.ImportJobRepository;
import com.example.people.imports.ImportJobStatusService;
import com.example.people.imports.ImportLock;
import com.example.people.imports.ImportProperties;
import com.example.people.imports.ImportRecovery;
import com.example.people.person.model.Gender;
import com.example.people.support.IntegrationTest;
import com.example.people.support.TestPesels;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CsvImportIntegrationTest extends IntegrationTest {

    private static final String HEADER = "TYPE,firstName,lastName,pesel,height,weight,email,other parameters";

    @Autowired
    private ImportLock importLock;

    @Autowired
    private ImportProperties importProperties;

    @Autowired
    private ImportJobRepository importJobRepository;

    @Autowired
    private ImportJobStatusService statusService;

    @Autowired
    private ImportRecovery importRecovery;

    @Test
    void importsAllRowsAsynchronously() throws Exception {
        String csv = String.join("\n", List.of(
                HEADER,
                studentRow("Anna", "Kowalska"),
                "EMPLOYEE,Jan,Nowak," + pesel(1985, Gender.MALE) + ",182,85.5,jan@example.com,2015-03-01,Developer,8000.00",
                "RETIREE,Maria,Kowalczyk," + pesel(1950, Gender.FEMALE) + ",158,60,maria@example.com,3100.50,41",
                "student,Ewa,\"Zielinska, PhD\"," + pesel(2001, Gender.FEMALE) + ",170,55,ewa@example.com,UJ,3,Physics,0",
                studentRow("Piotr", "Wisniewski")));

        UUID jobId = submit(csv)
                .andExpect(status().isAccepted())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andReturn().getResponse().getContentAsString().transform(this::jobId);

        JsonNode job = awaitFinished(jobId);
        assertThat(job.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(job.get("processedRows").asLong()).isEqualTo(5);
        assertThat(job.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(job.get("startedAt").isNull()).isFalse();
        assertThat(job.get("finishedAt").isNull()).isFalse();

        assertThat(personCount()).isEqualTo(5);
        mockMvc.perform(get("/api/people?lastName=phd"))
                .andExpect(jsonPath("$.content[0].fieldOfStudy").value("Physics"));
        mockMvc.perform(get("/api/people?type=EMPLOYEE&currentSalaryFrom=8000"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void completedStatusIsCommittedTogetherWithTheRows() throws Exception {
        String csv = String.join("\n", List.of(
                studentRow("Anna", "Kowalska"),
                studentRow("Ewa", "Zielinska"),
                studentRow("Piotr", "Wisniewski")));
        UUID jobId = jobId(submit(csv).andExpect(status().isAccepted()));

        long deadline = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < deadline) {
            // rows first, status second: once any row is visible, the commit has happened,
            // so the status read afterwards must already be COMPLETED
            long persons = personCount();
            String status = json(mockMvc.perform(get("/api/imports/" + jobId)).andReturn()).get("status").asText();
            if (persons > 0) {
                assertThat(status).isEqualTo("COMPLETED");
                assertThat(persons).isEqualTo(3);
                break;
            }
            Thread.sleep(5);
        }
        assertThat(awaitFinished(jobId).get("status").asText()).isEqualTo("COMPLETED");
    }

    @Test
    void rollsBackEverythingWhenOneRowIsInvalid() throws Exception {
        String csv = String.join("\n", List.of(
                studentRow("Anna", "Kowalska"),
                studentRow("Ewa", "Zielinska"),
                studentRow("Piotr", "Wisniewski"),
                "RETIREE,Maria,Kowalczyk," + pesel(1950, Gender.FEMALE) + ",158,60,maria@example.com,a lot,41"));

        JsonNode job = awaitFinished(jobId(submit(csv).andExpect(status().isAccepted())));

        assertThat(job.get("status").asText()).isEqualTo("FAILED");
        assertThat(job.get("errorMessage").asText()).contains("Row 4").contains("pension");
        assertThat(personCount()).isZero();
    }

    @Test
    void rollsBackEverythingOnDuplicatePeselInTheFile() throws Exception {
        String duplicated = pesel(2000, Gender.MALE);
        String csv = String.join("\n", List.of(
                studentRow("Anna", "Kowalska"),
                studentRow("Ewa", "Zielinska"),
                studentRow("Piotr", "Wisniewski"),
                "STUDENT,Adam,Nowak," + duplicated + ",180,80,adam@example.com,UW,1,Law,0",
                "STUDENT,Adam,Kopia," + duplicated + ",180,80,adam2@example.com,UW,1,Law,0"));

        JsonNode job = awaitFinished(jobId(submit(csv).andExpect(status().isAccepted())));

        assertThat(job.get("status").asText()).isEqualTo("FAILED");
        assertThat(job.get("errorMessage").asText()).containsIgnoringCase("duplicate PESEL");
        assertThat(personCount()).isZero();
    }

    @Test
    void rollsBackWhenPeselAlreadyExistsInDatabase() throws Exception {
        var existing = retiree("Maria", "Kowalczyk", LocalDate.of(1950, 7, 1), Gender.FEMALE, 158, 3000);
        create(existing);
        String csv = String.join("\n", List.of(
                studentRow("Anna", "Kowalska"),
                "STUDENT,Maria,Kowalczyk," + existing.get("pesel") + ",158,60,maria@example.com,UW,1,Law,0"));

        JsonNode job = awaitFinished(jobId(submit(csv).andExpect(status().isAccepted())));

        assertThat(job.get("status").asText()).isEqualTo("FAILED");
        assertThat(personCount()).isEqualTo(1);
    }

    @Test
    void rejectsRowsWithUnknownTypeOrWrongColumnCount() throws Exception {
        JsonNode unknownType = awaitFinished(jobId(submit("ALIEN,X,Y," + pesel(1990, Gender.MALE) + ",180,80,x@example.com")));
        assertThat(unknownType.get("errorMessage").asText()).contains("Row 1").contains("Unsupported person type");

        JsonNode wrongColumns = awaitFinished(jobId(submit("RETIREE,Maria,Kowalczyk," + pesel(1950, Gender.FEMALE) + ",158,60,m@example.com,3000")));
        assertThat(wrongColumns.get("errorMessage").asText()).contains("expects 9 columns");
        assertThat(personCount()).isZero();
    }

    @Test
    void allowsOnlyOneImportAtATime() throws Exception {
        assertThat(importLock.tryAcquire()).isTrue();
        try {
            submit(studentRow("Anna", "Kowalska")).andExpect(status().isConflict());
        } finally {
            importLock.release();
        }
    }

    @Test
    void headerOnlyFileCompletesWithoutRowsAndLeavesNoFilesBehind() throws Exception {
        JsonNode job = awaitFinished(jobId(submit(HEADER).andExpect(status().isAccepted())));

        assertThat(job.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(job.get("processedRows").asLong()).isZero();
        assertThat(job.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(personCount()).isZero();
        try (Stream<Path> files = Files.list(importProperties.workDir())) {
            assertThat(files).as("uploaded files are deleted after the import").isEmpty();
        }
    }

    @Test
    void marksImportsInterruptedByARestartAsFailed() throws Exception {
        ImportJob interrupted = importJobRepository.save(ImportJob.pending("big.csv", LocalDateTime.now()));
        statusService.markRunning(interrupted.getId());
        UUID finished = UUID.fromString(awaitFinished(jobId(submit(studentRow("Anna", "Kowalska")))).get("id").asText());

        importRecovery.failInterruptedImports();

        mockMvc.perform(get("/api/imports/" + interrupted.getId()))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage", org.hamcrest.Matchers.containsString("restart")))
                .andExpect(jsonPath("$.finishedAt").exists());
        mockMvc.perform(get("/api/imports/" + finished)).andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void returnsNotFoundForUnknownImport() throws Exception {
        mockMvc.perform(get("/api/imports/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    private ResultActions submit(String csv) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "people.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        return mockMvc.perform(multipart("/api/imports").file(file));
    }

    private UUID jobId(ResultActions actions) throws Exception {
        return jobId(actions.andReturn().getResponse().getContentAsString());
    }

    private UUID jobId(String json) {
        try {
            return UUID.fromString(objectMapper.readTree(json).get("id").asText());
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private JsonNode awaitFinished(UUID jobId) throws Exception {
        long deadline = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < deadline) {
            JsonNode job = json(mockMvc.perform(get("/api/imports/" + jobId)).andExpect(status().isOk()).andReturn());
            String status = job.get("status").asText();
            if ((status.equals("COMPLETED") || status.equals("FAILED")) && !importLock.isHeld()) {
                return job;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Import " + jobId + " did not finish in time");
    }

    private long personCount() {
        return jdbcTemplate.queryForObject("select count(*) from persons", Long.class);
    }

    private static String studentRow(String firstName, String lastName) {
        return "STUDENT,%s,%s,%s,175,70,%s@example.com,Warsaw University,2,Computer Science,1500.00"
                .formatted(firstName, lastName, pesel(2000, Gender.FEMALE), firstName.toLowerCase());
    }

    private static String pesel(int year, Gender gender) {
        return TestPesels.of(LocalDate.of(year, 4, 15), gender);
    }
}
