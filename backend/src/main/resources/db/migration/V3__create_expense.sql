create table expense (
    id              bigint generated always as identity,
    expense_type_id bigint not null,
    amount          numeric(15, 2) not null,
    entry_date      date not null,
    description     varchar(255),
    created_at      timestamptz not null,
    constraint pk_expense primary key (id),
    constraint fk_expense_expense_type foreign key (expense_type_id) references expense_type (id),
    constraint ck_expense_amount_positive check (amount > 0)
);

create index ix_expense_entry_date on expense (entry_date);
create index ix_expense_expense_type_entry_date on expense (expense_type_id, entry_date);
