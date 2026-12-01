-- Verificação pós-aplicação de docs/supabase/rls-hardening.sql
-- Execute no SQL Editor como usuário administrativo. Não lê conteúdo de usuários nem altera dados.

do $$
declare
  t text;
  p text;
begin
  -- RLS precisa estar habilitado nas quatro tabelas expostas.
  foreach t in array array['jv_knowledge','jv_scores','jv_feedback','jv_skills'] loop
    if not exists (
      select 1
      from pg_class c
      join pg_namespace n on n.oid = c.relnamespace
      where n.nspname = 'public' and c.relname = t and c.relrowsecurity
    ) then
      raise exception 'RLS não está habilitado em public.%', t;
    end if;
  end loop;

  -- Nenhuma das tabelas pode ser acessada pela role anon.
  foreach t in array array['jv_knowledge','jv_scores','jv_feedback','jv_skills'] loop
    if has_table_privilege('anon', format('public.%I', t), 'SELECT')
       or has_table_privilege('anon', format('public.%I', t), 'INSERT')
       or has_table_privilege('anon', format('public.%I', t), 'UPDATE')
       or has_table_privilege('anon', format('public.%I', t), 'DELETE')
       or has_table_privilege('anon', format('public.%I', t), 'TRUNCATE') then
      raise exception 'A role anon ainda possui privilégios na tabela public.%', t;
    end if;
  end loop;

  -- authenticated precisa ter somente as operações exigidas pelo cliente.
  if not has_table_privilege('authenticated', 'public.jv_knowledge', 'SELECT')
     or not has_table_privilege('authenticated', 'public.jv_knowledge', 'INSERT')
     or not has_table_privilege('authenticated', 'public.jv_knowledge', 'UPDATE') then
    raise exception 'Privilégios necessários ausentes em public.jv_knowledge';
  end if;
  if not has_table_privilege('authenticated', 'public.jv_scores', 'SELECT')
     or not has_table_privilege('authenticated', 'public.jv_scores', 'INSERT')
     or not has_table_privilege('authenticated', 'public.jv_scores', 'UPDATE') then
    raise exception 'Privilégios necessários ausentes em public.jv_scores';
  end if;
  if not has_table_privilege('authenticated', 'public.jv_feedback', 'SELECT')
     or not has_table_privilege('authenticated', 'public.jv_feedback', 'INSERT') then
    raise exception 'Privilégios necessários ausentes em public.jv_feedback';
  end if;
  if not has_table_privilege('authenticated', 'public.jv_skills', 'SELECT') then
    raise exception 'SELECT ausente em public.jv_skills';
  end if;

  -- RLS não limita TRUNCATE. Nenhuma tabela deve expor operações não usadas pelo app.
  foreach t in array array['jv_knowledge','jv_scores','jv_feedback','jv_skills'] loop
    if has_table_privilege('authenticated', format('public.%I', t), 'DELETE')
       or has_table_privilege('authenticated', format('public.%I', t), 'TRUNCATE')
       or has_table_privilege('authenticated', format('public.%I', t), 'TRIGGER')
       or has_table_privilege('authenticated', format('public.%I', t), 'REFERENCES') then
      raise exception 'Privilégio excessivo (DELETE/TRUNCATE/TRIGGER/REFERENCES) em public.%', t;
    end if;
  end loop;
  if has_table_privilege('authenticated', 'public.jv_feedback', 'UPDATE')
     or has_table_privilege('authenticated', 'public.jv_skills', 'INSERT')
     or has_table_privilege('authenticated', 'public.jv_skills', 'UPDATE') then
    raise exception 'Privilégio de escrita desnecessário em jv_feedback ou jv_skills';
  end if;
  if not has_sequence_privilege('authenticated', 'public.jv_feedback_id_seq', 'USAGE') then
    raise exception 'USAGE ausente em public.jv_feedback_id_seq';
  end if;

  -- A barreira restritiva por proprietário precisa existir nas três tabelas de dados pessoais.
  foreach t in array array['jv_knowledge','jv_scores','jv_feedback'] loop
    p := t || '_owner_boundary';
    if not exists (
      select 1 from pg_policies
      where schemaname = 'public'
        and tablename = t
        and policyname = p
        and permissive = 'RESTRICTIVE'
        and cmd = 'ALL'
        and coalesce(qual, '') ilike '%auth.uid%'
        and coalesce(with_check, '') ilike '%auth.uid%'
    ) then
      raise exception 'Barreira RLS restritiva ausente ou incorreta: public.%.%', t, p;
    end if;
  end loop;

  if exists (
    select 1 from pg_policies
    where schemaname = 'public'
      and tablename in ('jv_knowledge','jv_scores','jv_feedback')
      and policyname in (
        'compartilhado: ler conhecimento',
        'compartilhado: ler placar',
        'compartilhado: ler avaliacoes'
      )
  ) then
    raise exception 'Política legada de compartilhamento global ainda existe';
  end if;
end
$$;

select 'OK: RLS, barreiras por proprietário e privilégios mínimos verificados.' as result;
