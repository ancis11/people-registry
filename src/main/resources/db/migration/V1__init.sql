create sequence person_seq start with 1 increment by 50;
create sequence position_seq start with 1 increment by 50;

create table persons
(
    id          bigint           not null primary key,
    person_type varchar(50)      not null,
    version     bigint           not null,
    first_name  varchar(100)     not null,
    last_name   varchar(100)     not null,
    pesel       varchar(11)      not null,
    birth_date  date             not null,
    gender      varchar(10)      not null,
    height      double precision not null,
    weight      double precision not null,
    email       varchar(255)     not null,
    constraint uk_persons_pesel unique (pesel)
);

create index idx_persons_type on persons (person_type);
create index idx_persons_last_name on persons (last_name);
create index idx_persons_birth_date on persons (birth_date);

create table students
(
    id              bigint         not null primary key,
    university_name varchar(200)   not null,
    year_of_study   integer        not null,
    field_of_study  varchar(200)   not null,
    scholarship     numeric(15, 2) not null,
    constraint fk_students_person foreign key (id) references persons (id)
);

create table employees
(
    id                    bigint         not null primary key,
    employment_start_date date           not null,
    current_position      varchar(150)   not null,
    current_salary        numeric(15, 2) not null,
    profession_count      integer        not null default 0,
    constraint fk_employees_person foreign key (id) references persons (id)
);

create table retirees
(
    id           bigint         not null primary key,
    pension      numeric(15, 2) not null,
    years_worked integer        not null,
    constraint fk_retirees_person foreign key (id) references persons (id)
);

create table positions
(
    id          bigint         not null primary key,
    employee_id bigint         not null,
    name        varchar(150)   not null,
    salary      numeric(15, 2) not null,
    start_date  date           not null,
    end_date    date,
    constraint fk_positions_employee foreign key (employee_id) references employees (id),
    constraint chk_positions_dates check (end_date is null or end_date >= start_date)
);

create index idx_positions_employee_dates on positions (employee_id, start_date);

create table import_jobs
(
    id               uuid          not null primary key,
    status           varchar(20)   not null,
    file_name        varchar(255),
    created_at       timestamp(6)  not null,
    started_at       timestamp(6),
    finished_at      timestamp(6),
    processed_rows   bigint        not null,
    progress_percent integer       not null,
    error_message    varchar(2000)
);

create index idx_import_jobs_status on import_jobs (status);
