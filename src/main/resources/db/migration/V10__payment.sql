-- -----------------------------------------------------------------------------------------------------
-- payment: recibos dos participantes, valores a receber, lotes SEPA, problemas e lembretes
-- -----------------------------------------------------------------------------------------------------
create table payment_batch (
	id             uuid          primary key,
	reference      varchar(35)   not null unique, -- MsgId do pain.001 (máx. 35)
	payer_org_id   uuid          references organization (id),
	created_by     uuid          not null references "user" (id),
	status         varchar(10)   not null default 'GENERATED' check (status in ('GENERATED','EXPORTED','PAID')),
	total          numeric(14,2) not null check (total >= 0),
	execution_date date          not null,
	xml_file_id    uuid          references stored_file (id),
	xml_url        varchar(2048) check (xml_url ~ '^https://'),
	csv_file_id    uuid          references stored_file (id),
	csv_url        varchar(2048) check (csv_url ~ '^https://'),
	exported_at    timestamptz,
	paid_at        timestamptz,
	proof_file_id  uuid          references stored_file (id),
	proof_url      varchar(2048) check (proof_url ~ '^https://'),
	created_at     timestamptz   not null default now(),
	updated_at     timestamptz   not null default now(),
	version        bigint        not null default 0
);

create index ix_payment_batch_payer on payment_batch (payer_org_id, status);
create index ix_payment_batch_created on payment_batch (created_at desc);

-- Recibo de um participante (beneficiário) por campanha e prestação.
create table payout_request (
	id                  uuid          primary key,
	beneficiary_org_id  uuid          not null references organization (id),
	campaign_id         uuid          not null references campaign (id),
	installment         smallint      not null check (installment > 0),
	period_from         date          not null,
	period_to           date          not null,
	due_on              date          not null,
	amount              numeric(12,2) not null check (amount >= 0),
	vat_rate            numeric(5,4)  not null default 0 check (vat_rate between 0 and 1),
	vat_amount          numeric(12,2) not null default 0 check (vat_amount >= 0),
	withholding_amount  numeric(12,2) not null default 0 check (withholding_amount >= 0),
	status              varchar(20)   not null default 'REQUESTED' check (status in ('REQUESTED','AWAITING_INVOICE','INVOICE_UPLOADED',
	                                                                   'INVOICE_VALID','APPROVED','PAID','REJECTED','FAILED')),
	paid_by             varchar(10)   not null check (paid_by in ('VIA_MEDIA','AGENCY')),
	payer_org_id        uuid          references organization (id),
	iban                varchar(34)   check (iban ~ '^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$'),

	-- Documento fiscal entregue pelo participante (recibo verde ou fatura-recibo)
	invoice_type        varchar(20)   check (invoice_type in ('FREELANCE_RECEIPT','INVOICE_RECEIPT')),
	invoice_file_id     uuid          references stored_file (id),
	invoice_url         varchar(2048) check (invoice_url ~ '^https://'),
	invoice_number      varchar(70),
	invoice_amount      numeric(12,2) check (invoice_amount >= 0),
	invoice_uploaded_at timestamptz,

	funds_received      boolean       not null default false,
	rejection_reason    varchar(1000),
	batch_id            uuid          references payment_batch (id) on delete set null,
	exported_at         timestamptz,
	approved_at         timestamptz,
	paid_at             timestamptz,
	paid_proof_file_id  uuid          references stored_file (id),
	paid_proof_url      varchar(2048) check (paid_proof_url ~ '^https://'),
	created_at          timestamptz   not null default now(),
	updated_at          timestamptz   not null default now(),
	version             bigint        not null default 0,

	constraint uq_payout_request unique (campaign_id, beneficiary_org_id, installment),
	constraint ck_payout_request_period check (period_to >= period_from),
	constraint ck_payout_request_paid check (status <> 'PAID' or paid_at is not null),
	constraint ck_payout_request_invoice check (invoice_file_id is null or invoice_type is not null)
);

create index ix_payout_request_beneficiary on payout_request (beneficiary_org_id, status);
create index ix_payout_request_payer on payout_request (payer_org_id, status, due_on);
create index ix_payout_request_status_due on payout_request (status, due_on);
create index ix_payout_request_batch on payout_request (batch_id) where batch_id is not null;

-- Veículos (matrículas) incluídos num recibo.
create table payout_line (
	id                  uuid          primary key,
	payout_id           uuid          not null references payout_request (id) on delete cascade,
	campaign_vehicle_id uuid          not null references campaign_vehicle (id),
	plate               varchar(8)    not null,
	amount              numeric(12,2) not null check (amount >= 0),
	constraint uq_payout_line unique (payout_id, campaign_vehicle_id)
);

create index ix_payout_line_campaign_vehicle on payout_line (campaign_vehicle_id);

-- Linha do tempo do recibo.
create table payout_status_change (
	id              uuid          primary key,
	payout_id       uuid          not null references payout_request (id) on delete cascade,
	status          varchar(20)   not null check (status in ('REQUESTED','AWAITING_INVOICE','INVOICE_UPLOADED','INVOICE_VALID',
	                                                         'APPROVED','PAID','REJECTED','FAILED')),
	changed_by      uuid          references "user" (id) on delete set null,
	changed_by_name varchar(150)  not null,
	note            varchar(1000),
	created_at      timestamptz   not null default now()
);

create index ix_payout_status_change_payout on payout_status_change (payout_id, created_at);

-- Valor a receber: da marca à agência e da agência à Via Media.
create table receivable (
	id                     uuid          primary key,
	campaign_id            uuid          not null references campaign (id),
	leg                    varchar(20)   not null check (leg in ('BRAND_TO_AGENCY','AGENCY_TO_PLATFORM')),
	installment            smallint      check (installment > 0),
	from_org_id            uuid          not null references organization (id),
	to_org_id              uuid          references organization (id),
	to_iban                varchar(34)   check (to_iban ~ '^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$'),
	amount                 numeric(12,2) not null check (amount >= 0),
	due_on                 date          not null,
	status                 varchar(10)   not null default 'PENDING' check (status in ('PENDING','PAID','OVERDUE')),
	paid_at                timestamptz,
	proof_file_id          uuid          references stored_file (id),
	proof_url              varchar(2048) check (proof_url ~ '^https://'),
	declared_paid_at       timestamptz,
	declared_proof_file_id uuid          references stored_file (id),
	declared_proof_url     varchar(2048) check (declared_proof_url ~ '^https://'),
	exported_at            timestamptz,
	reminder_sent_at       timestamptz,
	due_notice_sent_at     timestamptz,
	created_at             timestamptz   not null default now(),
	updated_at             timestamptz   not null default now(),
	version                bigint        not null default 0,
	constraint ck_receivable_paid check ((status = 'PAID') = (paid_at is not null))
);

-- Uma linha por campanha, perna e prestação (prestação nula = pagamento único).
create unique index ux_receivable on receivable (campaign_id, leg, installment) nulls not distinct;
create index ix_receivable_from on receivable (from_org_id, status, due_on);
create index ix_receivable_to on receivable (to_org_id, status, due_on) where to_org_id is not null;
-- Lembretes e passagem a OVERDUE.
create index ix_receivable_open_due on receivable (due_on) where status <> 'PAID';

-- Transferência de um lote (uma por recibo ou valor a receber).
create table payment_batch_item (
	id               uuid          primary key,
	batch_id         uuid          not null references payment_batch (id) on delete cascade,
	payout_id        uuid          references payout_request (id),
	receivable_id    uuid          references receivable (id),
	end_to_end_id    varchar(35)   not null,
	beneficiary_name varchar(70)   not null,
	iban             varchar(34)   not null check (iban ~ '^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$'),
	amount           numeric(12,2) not null check (amount > 0),
	remittance_info  varchar(140)  not null,
	constraint uq_payment_batch_item_e2e unique (batch_id, end_to_end_id),
	constraint ck_payment_batch_item_target check (num_nonnulls(payout_id, receivable_id) = 1)
);

create index ix_payment_batch_item_payout on payment_batch_item (payout_id) where payout_id is not null;
create index ix_payment_batch_item_receivable on payment_batch_item (receivable_id) where receivable_id is not null;

-- Problema reportado sobre um pagamento (conversa entre quem reporta, quem paga e a Via Media).
create table payment_issue (
	id              uuid          primary key,
	kind            varchar(15)   not null check (kind in ('PAYOUT','RECEIVABLE','REPASSE')),
	target_id       uuid          not null, -- polimórfico (payout_request, receivable ou fleet_driver_payment)
	campaign_id     uuid          not null references campaign (id),
	reason          varchar(20)   not null check (reason in ('NOT_RECEIVED','WRONG_AMOUNT','OTHER','RECEIPT_REJECTED')),
	note            varchar(2000),
	status          varchar(10)   not null default 'OPEN' check (status in ('OPEN','ANSWERED','ESCALATED','RESOLVED')),
	opened_by_side  varchar(10)   not null check (opened_by_side in ('REPORTER','PAYER','PLATFORM')),
	opened_by       uuid          not null references "user" (id),
	escalated_at    timestamptz,
	escalated_by    uuid          references "user" (id),
	resolved_at     timestamptz,
	resolved_by     uuid          references "user" (id),
	resolution_note varchar(2000),
	created_at      timestamptz   not null default now(),
	updated_at      timestamptz   not null default now(),
	version         bigint        not null default 0,
	constraint ck_payment_issue_resolved check ((status = 'RESOLVED') = (resolved_at is not null))
);

-- Um problema em aberto por pagamento.
create unique index ux_payment_issue_open on payment_issue (kind, target_id) where status <> 'RESOLVED';
create index ix_payment_issue_campaign on payment_issue (campaign_id);
create index ix_payment_issue_status on payment_issue (status, created_at);

create table payment_issue_message (
	id                 uuid          primary key,
	issue_id           uuid          not null references payment_issue (id) on delete cascade,
	author_id          uuid          references "user" (id) on delete set null,
	author_name        varchar(150)  not null,
	side               varchar(10)   not null check (side in ('REPORTER','PAYER','PLATFORM')),
	text               varchar(2000) not null,
	attachment_file_id uuid          references stored_file (id),
	attachment_url     varchar(2048) check (attachment_url ~ '^https://'),
	event              varchar(10)   check (event in ('ESCALATED','RESOLVED','REJECTED','RESENT')),
	created_at         timestamptz   not null default now()
);

create index ix_payment_issue_message_issue on payment_issue_message (issue_id, created_at);

-- Lembretes enviados (impede enviar o mesmo lembrete duas vezes).
create table payment_reminder (
	id              uuid        primary key,
	campaign_id     uuid        not null references campaign (id) on delete cascade,
	organization_id uuid        not null references organization (id) on delete cascade,
	installment     smallint    not null check (installment > 0),
	type            varchar(20) not null check (type in ('DOCUMENT_48H','DOCUMENT_DUE_DAY','BRAND_BEFORE_DUE','BRAND_DUE_DAY')),
	created_at      timestamptz not null default now(),
	constraint uq_payment_reminder unique (campaign_id, organization_id, installment, type)
);

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table payment_batch add constraint ck_payment_batch_xml_link check ((xml_file_id is null) = (xml_url is null));
alter table payment_batch add constraint ck_payment_batch_csv_link check ((csv_file_id is null) = (csv_url is null));
alter table payment_batch add constraint ck_payment_batch_proof_link check ((proof_file_id is null) = (proof_url is null));
alter table payout_request add constraint ck_payout_request_invoice_link check ((invoice_file_id is null) = (invoice_url is null));
alter table payout_request add constraint ck_payout_request_paid_proof_link check ((paid_proof_file_id is null) = (paid_proof_url is null));
alter table receivable add constraint ck_receivable_proof_link check ((proof_file_id is null) = (proof_url is null));
alter table receivable add constraint ck_receivable_declared_proof_link check ((declared_proof_file_id is null) = (declared_proof_url is null));
alter table payment_issue_message add constraint ck_payment_issue_message_attachment_link check ((attachment_file_id is null) = (attachment_url is null));
