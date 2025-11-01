-- Tabelas básicas
create table if not exists app_user (
    id bigserial primary key,
    username varchar(100) not null unique,
    password_hash varchar(255) not null,
    created_at timestamptz not null default now()
);

create table if not exists time (
    id bigserial primary key,
    nome varchar(120) not null unique,
    logo text,
    created_at timestamptz not null default now()
);

-- placar usa jsonb para armazenar dados dos times
create table if not exists placar (
    id bigserial primary key,
    hash_id varchar(64) not null unique,
    time_da_casa jsonb not null,
    time_visitante jsonb not null,
    data_inicio timestamptz not null default now(),
    status varchar(20) not null check (status in ('ATIVO','FINALIZADO'))
);

-- Procedures para iniciar, atualizar e finalizar placar
-- sp_inicia_placar(time_casa jsonb, time_visitante jsonb) returns varchar (hash_id)
create or replace function sp_inicia_placar(p_time_casa jsonb, p_time_visitante jsonb)
returns varchar language plpgsql as $$
declare v_hash varchar(64);
begin
  v_hash := encode(digest((now()::text || random()::text), 'sha256'), 'hex');
  insert into placar (hash_id, time_da_casa, time_visitante, status)
  values (v_hash, p_time_casa, p_time_visitante, 'ATIVO');
  return v_hash;
end;$$;

-- sp_atualiza_placar(hash_id, lado, pontos)
create or replace procedure sp_atualiza_placar(p_hash varchar, p_lado varchar, p_delta int)
language plpgsql as $$
declare v_casa jsonb; v_visit jsonb; v_pts int; begin
  select time_da_casa, time_visitante into v_casa, v_visit from placar where hash_id = p_hash and status='ATIVO' for update;
  if not found then raise exception 'PLACAR_NAO_ENCONTRADO'; end if;
  if p_lado = 'CASA' then
    v_pts := coalesce((v_casa->>'pontos')::int, 0) + p_delta;
    v_casa := jsonb_set(v_casa, '{pontos}', to_jsonb(v_pts));
  else
    v_pts := coalesce((v_visit->>'pontos')::int, 0) + p_delta;
    v_visit := jsonb_set(v_visit, '{pontos}', to_jsonb(v_pts));
  end if;
  update placar set time_da_casa = v_casa, time_visitante = v_visit where hash_id = p_hash;
end;$$;

-- sp_finaliza_placar(hash_id)
create or replace procedure sp_finaliza_placar(p_hash varchar)
language plpgsql as $$
begin
  update placar set status = 'FINALIZADO' where hash_id = p_hash;
  delete from placar where hash_id = p_hash; -- conforme requisito: finaliza e remove
end;$$;


