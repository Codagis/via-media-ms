-- Corre depois de cada migração: liga a auditoria automática às tabelas novas (idempotente).
select audit_attach_change_triggers();
