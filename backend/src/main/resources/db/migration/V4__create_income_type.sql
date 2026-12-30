create table income_type (
    id         bigint generated always as identity,
    name       varchar(80) not null,
    nature     varchar(10),
    created_at timestamptz not null,
    constraint pk_income_type primary key (id),
    constraint ck_income_type_nature check (nature in ('FIXED', 'VARIABLE'))
);

create unique index ux_income_type_name on income_type (lower(name));
