create table if not exists approval_request (
 id uuid primary key, title varchar(140) not null, mode varchar(8) not null,
 owner varchar(200) not null, digest varchar(64) not null, pdf binary large object not null,
 status varchar(12) default 'PENDING' not null
);
create table if not exists approval_step (
 request_id uuid not null references approval_request(id), position int not null, assignee varchar(200) not null,
 method varchar(8) not null, state varchar(12) default 'PENDING' not null, decided_at timestamp with time zone,
 reason varchar(700), primary key(request_id,position), unique(request_id,assignee)
);
create table if not exists signing_preparation (
 id uuid primary key,
 request_id uuid not null, position int not null, actor varchar(200) not null,
 digest varchar(64) not null,
 created_at timestamp with time zone not null, expires_at timestamp with time zone not null,
 state varchar(12) not null,
 foreign key(request_id,position) references approval_step(request_id,position)
);
create index if not exists signing_preparation_step on signing_preparation(request_id,position,state);
create table if not exists approval_directory (
 subject_id varchar(200) primary key,
 username_norm varchar(200) not null unique,
 display_name varchar(200) not null
);
alter table approval_request add column if not exists institution_id varchar(64);
create table if not exists approval_institution_seal (
 institution_id varchar(64) primary key, label varchar(48) not null, png binary large object not null
);
create table if not exists approval_sign_frame (
 preparation_id uuid primary key references signing_preparation(id),
 frame binary large object not null
);
create table if not exists approval_signature_evidence (
 preparation_id uuid primary key references signing_preparation(id),
 request_id uuid not null references approval_request(id),
 position int not null, actor varchar(200) not null, signed_pdf binary large object not null,
 verified_at timestamp with time zone not null,
 unique(request_id,position)
);
alter table approval_request alter column pdf drop not null;
alter table approval_request add column if not exists pdf_ref varchar(2000);
alter table approval_signature_evidence alter column signed_pdf drop not null;
alter table approval_signature_evidence add column if not exists signed_ref varchar(2000);

create index if not exists approval_step_signing_queue on approval_step(assignee,method,state,request_id);
