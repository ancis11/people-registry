package com.example.people.types.mentor;

import com.example.people.person.mapper.PersonBaseMapper;
import com.example.people.person.mapper.PersonTypeMapper;
import com.example.people.types.mentor.MentorCommands.CreateMentorCommand;
import com.example.people.types.mentor.MentorCommands.UpdateMentorCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MentorMapper implements PersonTypeMapper<Mentor, CreateMentorCommand, UpdateMentorCommand, MentorDto> {

    private final PersonBaseMapper baseMapper;

    @Override
    public Mentor toEntity(CreateMentorCommand command) {
        Mentor mentor = new Mentor();
        baseMapper.applyCommon(mentor, command);
        mentor.setOrganization(command.getOrganization());
        mentor.setMenteeCount(command.getMenteeCount());
        return mentor;
    }

    @Override
    public void updateEntity(Mentor mentor, UpdateMentorCommand command) {
        baseMapper.applyCommon(mentor, command);
        mentor.setOrganization(command.getOrganization());
        mentor.setMenteeCount(command.getMenteeCount());
    }

    @Override
    public MentorDto toDto(Mentor mentor) {
        MentorDto dto = baseMapper.fillCommon(new MentorDto(), mentor);
        dto.setOrganization(mentor.getOrganization());
        dto.setMenteeCount(mentor.getMenteeCount());
        return dto;
    }
}
