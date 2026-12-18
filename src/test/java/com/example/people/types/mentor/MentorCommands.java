package com.example.people.types.mentor;

import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

public final class MentorCommands {

    private MentorCommands() {
    }

    @Getter
    @Setter
    public static class CreateMentorCommand extends CreatePersonCommand {
        @NotBlank
        private String organization;
        @NotNull
        @Min(0)
        private Integer menteeCount;
    }

    @Getter
    @Setter
    public static class UpdateMentorCommand extends UpdatePersonCommand {
        @NotBlank
        private String organization;
        @NotNull
        @Min(0)
        private Integer menteeCount;
    }
}
