create table income (
    id             bigint generated always as identity,
    income_type_id bigint not null,
    amount         numeric(15, 2) not null,
    entry_date     date not null,
    description    varchar(255),
    created_at     timestamptz not null,
    constraint pk_income primary key (id),
    constraint fk_income_income_type foreign key (income_type_id) references income_type (id),
    constraint ck_income_amount_positive check (amount > 0)
);

create index ix_income_entry_date on income (entry_date);
create index ix_income_income_type_entry_date on income (income_type_id, entry_date);
