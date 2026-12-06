# Ficha da Loja & Guia de Publicação — Google Play Console

## 1. Identificação do Pacote
- **Nome da App (máx. 30 caracteres):** `Plano Bíblico Semanal`
- **Application ID (permanente):** `com.isaque.planobiblico`
- **Versão:** `1.0.0` (`versionCode = 1`)
- **Ficheiro de envio para a Play Store:** `app/build/outputs/bundle/release/app-release.aab`
- **Gráficos incluídos nesta pasta:**
  - Ícone de alta resolução (512×512 px): `play-store/icon-512x512.png`
  - Gráfico de destaque (1024×500 px): `play-store/feature-graphic-1024x500.png`

---

## 2. Descrição Curta (máx. 80 caracteres)
`Organize a sua leitura semanal da Bíblia por ciclos, notas e atalhos rápidos.`

---

## 3. Descrição Completa (Português)
Organize a sua leitura diária e semanal da Bíblia de forma simples, flexível e sem distrações.

**Principais funcionalidades:**
- **Ciclos semanais personalizáveis:** Escolha em que dia da semana começa o seu ciclo (por defeito à quarta-feira, preparado para a semana seguinte) ou altere facilmente para a semana corrente e qualquer dia da semana.
- **Vários planos em simultâneo:** Acompanhe o plano semanal do manual de leitura, a Bíblia inteira num ano, as Escrituras Gregas ou crie planos personalizados por intervalo de livros, prazo e dias da semana.
- **Abertura direta na Bíblia de Estudo:** Com um toque, abra a porção do dia diretamente na aplicação JW Library instalada no seu telemóvel (no idioma que escolher) ou no navegador web.
- **Anotações por dia:** Escreva reflexões e pontos importantes em cada leitura e consulte-os mais tarde através da pesquisa.
- **Recálculo inteligente de atrasos:** Se falhar algum dia, redistribua automaticamente as leituras pendentes pelos dias restantes sem perder as suas notas.
- **Progresso detalhado e lembretes:** Acompanhe a sequência de dias seguidos, o progresso por testamento e por cada um dos 66 livros, com notificações diárias opcionais e tema claro/escuro.
- **Atualização flexível de novas semanas:** Adicione semanas manualmente, importe por JSON/URL ou atualize semanas futuras diretamente a partir da aplicação.

*Nota de transparência:* Esta é uma aplicação independente de gestão pessoal de leitura bíblica. Não é afiliada, patrocinada nem oficial da Watch Tower Bible and Tract Society.

---

## 4. Respostas para Segurança dos Dados (Data Safety)
- **A app recolhe ou partilha dados do utilizador?** → **Não** (todos os planos, progresso e anotações ficam apenas no dispositivo).
- **Política de Privacidade:** Aloje o ficheiro `play-store/privacy-policy.html` (por exemplo, gratuitamente via GitHub Pages) e cole o URL público na Play Console.

---

## 5. Passos na Google Play Console
1. **Backups da Chave (MUITO IMPORTANTE):**
   - Guarde uma cópia segura de `keystore/upload-keystore.jks` e `keystore.properties` fora deste computador (ex.: nuvem privada / cofre de senhas). Se perder esta chave, não conseguirá publicar atualizações diretas sem pedir reposição da chave de envio à Google.
2. **Alojar a Política de Privacidade:**
   - Publique `privacy-policy.html` num URL HTTPS público (GitHub Pages, Cloudflare Pages, Netlify ou Google Sites).
3. **Criar a App na Play Console:**
   - Crie uma app nova em `play.google.com/console` (categoria: *Livros e referências* ou *Produtividade*, gratuita, sem anúncios).
   - Preencha a ficha da loja com os textos acima, `icon-512x512.png`, `feature-graphic-1024x500.png` e pelo menos 2 capturas de ecrã tiradas no seu telemóvel.
   - Complete o questionário de **Classificação etária**, **Público-alvo** e **Segurança dos dados**.
4. **Teste fechado (contas pessoais novas) e Produção:**
   - Carregue `app-release.aab` na faixa de **Teste fechado** (se a sua conta for pessoal criada recentemente, a Google exige pelo menos 12 testadores inscritos durante 14 dias contínuos antes de libertar o acesso à Produção).
   - Depois de aprovado no teste, promova a mesma versão para **Produção**.
