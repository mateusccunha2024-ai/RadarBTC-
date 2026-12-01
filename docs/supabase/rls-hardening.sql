-- StomperBTC / J.A.R.V.I.S. — hardening das tabelas públicas
-- Aplicação manual após revisão do PR. NÃO foi executado em produção nesta alteração.
--
-- A autenticação atual é anônima por aparelho. No Supabase, esses usuários usam a role
-- Postgres "authenticated"; portanto TO authenticated, sozinho, NÃO representa um grupo confiável.
-- Esta política restritiva garante que até futuras políticas permissivas não possam abrir linhas
-- pertencentes a outro user_id.
--
-- Compartilhamento entre aparelhos fica desativado até existir uma identidade de proprietário
-- ou grupo confiável emitida no servidor (app_metadata/JWT). Não substitua esta barreira por USING (true).

begin;

-- Remove as políticas permissivas perigosas deixadas pelo script legado, caso tenham sido aplicadas.
drop policy if exists "compartilhado: ler conhecimento" on public.jv_knowledge;
drop policy if exists "compartilhado: ler placar" on public.jv_scores;
drop policy if exists "compartilhado: ler avaliacoes" on public.jv_feedback;

alter table public.jv_knowledge enable row level security;
alter table public.jv_scores enable row level security;
alter table public.jv_feedback enable row level security;
alter table public.jv_skills enable row level security;

-- Barreira RESTRITIVA: exige que o JWT atual seja dono da linha.
-- As políticas permissivas jv_knowledge_own / jv_scores_own / jv_feedback_read /
-- jv_feedback_insert continuam responsáveis por conceder as operações específicas.
drop policy if exists "jv_knowledge_owner_boundary" on public.jv_knowledge;
create policy "jv_knowledge_owner_boundary"
on public.jv_knowledge
as restrictive
for all
to authenticated
using ((select auth.uid()) is not null and user_id = (select auth.uid()))
with check ((select auth.uid()) is not null and user_id = (select auth.uid()));

drop policy if exists "jv_scores_owner_boundary" on public.jv_scores;
create policy "jv_scores_owner_boundary"
on public.jv_scores
as restrictive
for all
to authenticated
using ((select auth.uid()) is not null and user_id = (select auth.uid()))
with check ((select auth.uid()) is not null and user_id = (select auth.uid()));

drop policy if exists "jv_feedback_owner_boundary" on public.jv_feedback;
create policy "jv_feedback_owner_boundary"
on public.jv_feedback
as restrictive
for all
to authenticated
using ((select auth.uid()) is not null and user_id = (select auth.uid()))
with check ((select auth.uid()) is not null and user_id = (select auth.uid()));

-- O catálogo de habilidades pode ser lido por aparelhos autenticados, mas só enquanto ativo.
drop policy if exists "jv_skills_active_boundary" on public.jv_skills;
create policy "jv_skills_active_boundary"
on public.jv_skills
as restrictive
for select
to authenticated
using (active is true);

-- Remover privilégios herdados que não são necessários. TRUNCATE não é protegido por RLS.
revoke all privileges on table
  public.jv_knowledge,
  public.jv_scores,
  public.jv_feedback,
  public.jv_skills
from public, anon, authenticated;

-- Upsert da memória e do placar: INSERT + UPDATE (merge-duplicates) e SELECT (leitura própria).
grant select, insert, update on table public.jv_knowledge, public.jv_scores to authenticated;

-- Feedback: somente inserir e ler as próprias avaliações.
grant select, insert on table public.jv_feedback to authenticated;

-- Habilidades: catálogo ativo, somente leitura.
grant select on table public.jv_skills to authenticated;

-- jv_feedback.id usa nextval; USAGE basta para gerar IDs. Não conceder UPDATE/SETVAL.
revoke all privileges on sequence public.jv_feedback_id_seq from public, anon, authenticated;
grant usage on sequence public.jv_feedback_id_seq to authenticated;

commit;
