# Plano Bíblico Semanal

![Plano Bíblico Semanal](play-store/feature-graphic-1024x500.png)

Aplicação Android gratuita em Kotlin e Jetpack Compose para organizar a leitura semanal e diária da Bíblia, com abertura direta na **Bíblia de Estudo** da aplicação **JW Library** no idioma que escolheres.

> **Aviso de independência:** Este é um projeto pessoal independente e de código aberto para gestão pessoal de leitura bíblica. Não é oficial, afiliado nem patrocinado pela Watch Tower Bible and Tract Society.

---

## Funcionalidades principais

- **Ciclo semanal configurável:** Por defeito, o ciclo decorre de **quarta-feira a terça-feira** apontando para a **semana seguinte**, mas podes escolher qualquer dia de início (Segunda a Domingo) e alternar entre **Semana seguinte** e **Semana corrente**.
- **Vários planos em simultâneo:**
  - *Leitura Semanal (Manual)* (inclui programação de novembro de 2026 a dezembro de 2027);
  - *Bíblia Inteira* (ex.: em 1 ano);
  - *Escrituras Gregas Cristãs (NT)*;
  - *Plano Personalizado* por intervalo de livros, prazo e dias ativos na semana.
- **Abertura direta na Bíblia de Estudo:** Abre a passagem exata do dia diretamente na aplicação **JW Library** (ou em `jw.org` no navegador como alternativa) no código de idioma `wtlocale` configurado (`TPO`, `T`, `E`, `S`, `F`, `I`, `X`, etc.).
- **Anotações por dia:** Escreve notas e pontos espirituais para qualquer leitura e pesquisa tudo no separador **Progresso → Anotações**.
- **Recálculo inteligente de atrasos:** Redistribui leituras em atraso pelos dias restantes sem perder anotações (manualmente ou de forma automática ao abrir a app).
- **Progresso detalhado:** Sequência de dias seguidos, cobertura sem duplicação nas Escrituras Hebraicas e Gregas, e grelha dos 66 livros com abertura rápida por capítulo.
- **Novas semanas flexíveis:** Busca novas semanas diretamente em `wol.jw.org`, importa a partir de um ficheiro/URL JSON ([exemplo](play-store/sample-weeks.json)) ou adiciona semanas manualmente.
- **Lembretes e temas:** Notificação diária à hora escolhida e tema *Sistema*, *Claro* ou *Escuro*.

---

## Transferir e Instalar no Android

1. Acede à secção **Releases** deste repositório no GitHub.
2. Transfere o ficheiro **`PlanoBiblicoSemanal-v1.0.0.apk`** da versão mais recente (`v1.0.0`).
3. No telemóvel Android, abre o `.apk` transferido e permite a instalação a partir dessa fonte caso o sistema peça confirmação.

---

## Compilar a partir do código-fonte

Requisitos: JDK 17 e Android SDK (API 36).

```bash
# Executar testes unitários
./gradlew testDebugUnitTest

# Gerar APK de debug
./gradlew assembleDebug
```

O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

---

## Privacidade

Todos os dados (planos, marcações de leitura e anotações) ficam armazenados exclusivamente no dispositivo do utilizador. Consulta a [Política de Privacidade](play-store/PRIVACY_POLICY.md) para mais detalhes.
