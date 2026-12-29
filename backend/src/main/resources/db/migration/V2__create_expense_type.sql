create table expense_type (
    id                bigint generated always as identity,
    name              varchar(80) not null,
    classification_id bigint,
    created_at        timestamptz not null,
    constraint pk_expense_type primary key (id),
    constraint fk_expense_type_classification foreign key (classification_id) references expense_classification (id)
);

create unique index ux_expense_type_name on expense_type (lower(name));
