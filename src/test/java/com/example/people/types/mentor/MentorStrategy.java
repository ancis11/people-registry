package com.example.people.types.mentor;

import com.example.people.person.strategy.AbstractPersonTypeStrategy;
import com.example.people.types.mentor.MentorCommands.CreateMentorCommand;
import com.example.people.types.mentor.MentorCommands.UpdateMentorCommand;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MentorStrategy extends AbstractPersonTypeStrategy<Mentor, CreateMentorCommand, UpdateMentorCommand, MentorDto> {

    public MentorStrategy(MentorMapper mapper) {
        super(Mentor.class, CreateMentorCommand.class, UpdateMentorCommand.class, mapper,
                List.of("organization", "menteeCount"));
    }
}
