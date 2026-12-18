package com.example.people.types.volunteer;

import com.example.people.person.mapper.PersonBaseMapper;
import com.example.people.person.mapper.PersonTypeMapper;
import com.example.people.types.volunteer.VolunteerCommands.CreateVolunteerCommand;
import com.example.people.types.volunteer.VolunteerCommands.UpdateVolunteerCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VolunteerMapper implements PersonTypeMapper<Volunteer, CreateVolunteerCommand, UpdateVolunteerCommand, VolunteerDto> {

    private final PersonBaseMapper baseMapper;

    @Override
    public Volunteer toEntity(CreateVolunteerCommand command) {
        Volunteer volunteer = new Volunteer();
        baseMapper.applyCommon(volunteer, command);
        volunteer.setOrganization(command.getOrganization());
        volunteer.setHoursPerWeek(command.getHoursPerWeek());
        return volunteer;
    }

    @Override
    public void updateEntity(Volunteer volunteer, UpdateVolunteerCommand command) {
        baseMapper.applyCommon(volunteer, command);
        volunteer.setOrganization(command.getOrganization());
        volunteer.setHoursPerWeek(command.getHoursPerWeek());
    }

    @Override
    public VolunteerDto toDto(Volunteer volunteer) {
        VolunteerDto dto = baseMapper.fillCommon(new VolunteerDto(), volunteer);
        dto.setOrganization(volunteer.getOrganization());
        dto.setHoursPerWeek(volunteer.getHoursPerWeek());
        return dto;
    }
}
