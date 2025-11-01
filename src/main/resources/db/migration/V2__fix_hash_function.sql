-- Ajuste de geração de hash_id para não depender de pgcrypto/digest
-- Usa md5 (nativo do PostgreSQL) sobre uma combinação com alta entropia

create or replace function sp_inicia_placar(p_time_casa jsonb, p_time_visitante jsonb)
returns varchar language plpgsql as $$
declare v_hash varchar(64);
begin
  v_hash := md5(random()::text || clock_timestamp()::text || p_time_casa::text || p_time_visitante::text);
  insert into placar (hash_id, time_da_casa, time_visitante, status)
  values (v_hash, p_time_casa, p_time_visitante, 'ATIVO');
  return v_hash;
end;$$;


