-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-dados-da-empresa".
-- A validação dos documentos e do IBAN pela Via Media ainda não tem endpoints (T-05.02 e T-08.02): por isso é feita aqui.
-- Troque o e-mail abaixo pelo da pessoa com que vai entrar (o responsável da agência, da marca ou da frota).
-- Precisa de um administrador da Via Media (criado no primeiro arranque da API).

-- 1. Recusar a certidão permanente mais recente da empresa, com o motivo (critério 3: vê o motivo e reenvia).
update document doc
set status      = 'REJECTED',
    review_note = 'A certidão permanente está caducada. Envie uma certidão atualizada.',
    reviewed_by = (select usr.id from "user" usr join user_role rol on rol.user_id = usr.id
                   where rol.role = 'PLATFORM_ADMIN' order by usr.created_at limit 1),
    reviewed_at = now(),
    updated_at  = now()
where doc.id = (select dcm.id
                from document dcm
                where dcm.owner_type = 'ORGANIZATION'
                  and dcm.kind = 'COMPANY_CERTIFICATE'
                  and dcm.organization_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'))
                order by dcm.created_at desc
                limit 1);

-- 2. Só frota: dar à conta um IBAN já validado (o que os pagamentos usam enquanto o pedido novo não é validado),
--    com o comprovativo no último ficheiro enviado pela pessoa (corra antes a pasta 2 ou 3 da collection).
update organization org
set iban               = 'PT50000201231234567890154',
    iban_proof_file_id = fil.id,
    iban_proof_url     = fil.url,
    updated_at         = now()
from (select stf.id, stf.url
      from stored_file stf
      where stf.uploaded_by = (select usr.id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'))
      order by stf.created_at desc
      limit 1) fil
where org.id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));
