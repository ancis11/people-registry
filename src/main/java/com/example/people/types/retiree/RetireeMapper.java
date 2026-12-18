package com.example.people.types.retiree;

import com.example.people.person.mapper.PersonBaseMapper;
import com.example.people.person.mapper.PersonTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RetireeMapper implements PersonTypeMapper<Retiree, CreateRetireeCommand, UpdateRetireeCommand, RetireeDto> {

    private final PersonBaseMapper baseMapper;

    @Override
    public Retiree toEntity(CreateRetireeCommand command) {
        Retiree retiree = new Retiree();
        baseMapper.applyCommon(retiree, command);
        applyRetireeData(retiree, command);
        return retiree;
    }

    @Override
    public void updateEntity(Retiree retiree, UpdateRetireeCommand command) {
        baseMapper.applyCommon(retiree, command);
        applyRetireeData(retiree, command);
    }

    @Override
    public RetireeDto toDto(Retiree retiree) {
        RetireeDto dto = baseMapper.fillCommon(new RetireeDto(), retiree);
        dto.setPension(retiree.getPension());
        dto.setYearsWorked(retiree.getYearsWorked());
        return dto;
    }

    private static void applyRetireeData(Retiree retiree, RetireeData data) {
        retiree.setPension(data.getPension());
        retiree.setYearsWorked(data.getYearsWorked());
    }
}
