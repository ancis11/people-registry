-- Table of the test-only VOLUNTEER person type (see com.example.people.types.volunteer in src/test).
create table volunteers
(
    id             bigint       not null primary key,
    organization   varchar(200) not null,
    hours_per_week integer      not null,
    constraint fk_volunteers_person foreign key (id) references persons (id)
);
