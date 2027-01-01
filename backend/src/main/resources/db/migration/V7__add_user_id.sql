-- Each record now belongs to one user. Records created before the login have no owner, so this migration only runs
-- with these five tables empty: otherwise "add column user_id ... not null" fails and nothing is changed.

-- expense_classification
alter table expense_classification
    add column user_id bigint not null,
    add constraint fk_expense_classification_user foreign key (user_id) references app_user (id),
    -- Target of the composite foreign key of expense_type
    add constraint uq_expense_classification_id_user unique (id, user_id);

drop index ux_expense_classification_name;
create unique index ux_expense_classification_user_name on expense_classification (user_id, lower(name));

-- expense_type
alter table expense_type
    add column user_id bigint not null,
    add constraint fk_expense_type_user foreign key (user_id) references app_user (id),
    -- Target of the composite foreign key of expense
    add constraint uq_expense_type_id_user unique (id, user_id),
    drop constraint fk_expense_type_classification,
    -- The classification must belong to the same user. Not checked when classification_id is null
    add constraint fk_expense_type_classification
        foreign key (classification_id, user_id) references expense_classification (id, user_id);

drop index ux_expense_type_name;
create unique index ux_expense_type_user_name on expense_type (user_id, lower(name));

-- expense
alter table expense
    add column user_id bigint not null,
    add constraint fk_expense_user foreign key (user_id) references app_user (id),
    drop constraint fk_expense_expense_type,
    -- The type must belong to the same user
    add constraint fk_expense_expense_type
        foreign key (expense_type_id, user_id) references expense_type (id, user_id);

drop index ix_expense_entry_date;
drop index ix_expense_expense_type_entry_date;
create index ix_expense_user_entry_date on expense (user_id, entry_date);
create index ix_expense_user_expense_type_entry_date on expense (user_id, expense_type_id, entry_date);

-- income_type
alter table income_type
    add column user_id bigint not null,
    add constraint fk_income_type_user foreign key (user_id) references app_user (id),
    -- Target of the composite foreign key of income
    add constraint uq_income_type_id_user unique (id, user_id);

drop index ux_income_type_name;
create unique index ux_income_type_user_name on income_type (user_id, lower(name));

-- income
alter table income
    add column user_id bigint not null,
    add constraint fk_income_user foreign key (user_id) references app_user (id),
    drop constraint fk_income_income_type,
    -- The type must belong to the same user
    add constraint fk_income_income_type
        foreign key (income_type_id, user_id) references income_type (id, user_id);

drop index ix_income_entry_date;
drop index ix_income_income_type_entry_date;
create index ix_income_user_entry_date on income (user_id, entry_date);
create index ix_income_user_income_type_entry_date on income (user_id, income_type_id, entry_date);
