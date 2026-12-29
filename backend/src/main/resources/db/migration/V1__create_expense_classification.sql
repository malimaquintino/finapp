create table expense_classification (
    id         bigint generated always as identity,
    name       varchar(60) not null,
    created_at timestamptz not null,
    constraint pk_expense_classification primary key (id)
);

create unique index ux_expense_classification_name on expense_classification (lower(name));
