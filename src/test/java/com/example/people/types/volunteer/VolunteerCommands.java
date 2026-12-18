package com.example.people.types.volunteer;

import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

public final class VolunteerCommands {

    private VolunteerCommands() {
    }

    @Getter
    @Setter
    public static class CreateVolunteerCommand extends CreatePersonCommand {
        @NotBlank
        private String organization;
        @NotNull
        @Min(1)
        @Max(80)
        private Integer hoursPerWeek;
    }

    @Getter
    @Setter
    public static class UpdateVolunteerCommand extends UpdatePersonCommand {
        @NotBlank
        private String organization;
        @NotNull
        @Min(1)
        @Max(80)
        private Integer hoursPerWeek;
    }
}
