create table app_user (
    id            bigint generated always as identity,
    name          varchar(100) not null,
    email         varchar(254) not null,
    password_hash varchar(255) not null,
    created_at    timestamptz  not null,
    constraint pk_app_user primary key (id)
);

create unique index ux_app_user_email on app_user (lower(email));
