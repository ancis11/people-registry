-- Second test-only person type, see com.example.people.types.mentor.Mentor
create table mentors
(
    id           bigint       not null primary key,
    organization varchar(200) not null,
    mentee_count integer      not null,
    constraint fk_mentors_person foreign key (id) references persons (id)
);
