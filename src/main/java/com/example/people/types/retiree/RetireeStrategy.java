package com.example.people.types.retiree;

import com.example.people.person.strategy.AbstractPersonTypeStrategy;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RetireeStrategy extends AbstractPersonTypeStrategy<Retiree, CreateRetireeCommand, UpdateRetireeCommand, RetireeDto> {

    public RetireeStrategy(RetireeMapper mapper) {
        super(Retiree.class, CreateRetireeCommand.class, UpdateRetireeCommand.class, mapper,
                List.of("pension", "yearsWorked"));
    }
}
