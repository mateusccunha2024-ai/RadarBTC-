-- Atualização 20: cérebro na nuvem compartilhado entre todos os aparelhos do Mateus.
-- Rodar uma vez no Supabase (SQL Editor). Cada aparelho continua gravando só as próprias linhas;
-- a leitura passa a ser de todos os aparelhos logados (login anônimo do app).
alter table jv_feedback add column if not exists created_at timestamptz not null default now();

drop policy if exists "compartilhado: ler conhecimento" on jv_knowledge;
create policy "compartilhado: ler conhecimento" on jv_knowledge for select to authenticated using (true);

drop policy if exists "compartilhado: ler placar" on jv_scores;
create policy "compartilhado: ler placar" on jv_scores for select to authenticated using (true);

drop policy if exists "compartilhado: ler avaliacoes" on jv_feedback;
create policy "compartilhado: ler avaliacoes" on jv_feedback for select to authenticated using (true);
