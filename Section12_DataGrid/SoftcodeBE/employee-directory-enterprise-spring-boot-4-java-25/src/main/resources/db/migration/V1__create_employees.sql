create table employees (
 id bigserial primary key,
 version bigint not null default 0,
 first_name varchar(80) not null,
 last_name varchar(80) not null,
 email varchar(254) not null,
 phone varchar(40),
 department varchar(100) not null,
 designation varchar(120) not null,
 salary numeric(15,2) not null check (salary >= 0),
 join_date date not null,
 status varchar(20) not null check (status in ('ACTIVE','ON_LEAVE','TERMINATED')),
 location varchar(100) not null,
 manager_id bigint,
 avatar varchar(500),
 created_at timestamptz not null,
 updated_at timestamptz not null,
 constraint uk_employee_email unique (email),
 constraint fk_employee_manager foreign key (manager_id) references employees(id) on delete set null
);
create index idx_employee_department on employees(department);
create index idx_employee_location on employees(location);
create index idx_employee_status on employees(status);
create index idx_employee_manager on employees(manager_id);
create index idx_employee_name_search on employees(lower(last_name), lower(first_name));
