package com.example.people.types.volunteer;

import com.example.people.person.strategy.AbstractPersonTypeStrategy;
import com.example.people.types.volunteer.VolunteerCommands.CreateVolunteerCommand;
import com.example.people.types.volunteer.VolunteerCommands.UpdateVolunteerCommand;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VolunteerStrategy extends AbstractPersonTypeStrategy<Volunteer, CreateVolunteerCommand, UpdateVolunteerCommand, VolunteerDto> {

    public VolunteerStrategy(VolunteerMapper mapper) {
        super(Volunteer.class, CreateVolunteerCommand.class, UpdateVolunteerCommand.class, mapper,
                List.of("organization", "hoursPerWeek"));
    }
}
